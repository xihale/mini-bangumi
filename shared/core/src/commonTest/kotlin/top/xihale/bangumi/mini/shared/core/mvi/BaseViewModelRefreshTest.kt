package top.xihale.bangumi.mini.shared.core.mvi

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.orbitmvi.orbit.syntax.Syntax
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotSame
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class BaseViewModelRefreshTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Default)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun pullRefreshWithIdenticalDataStillBumpsRevision() = runBlocking {
        val viewModel = TestRefreshViewModel {
            reduceData { state }
        }

        try {
            val initialState = awaitState(viewModel) { it.status == PageStatus.Idle }

            viewModel.refresh(contentLoading = false).join()
            val refreshedState = awaitState(viewModel) { it.revision > initialState.revision }

            assertEquals(initialState.data, refreshedState.data)
            assertEquals(PageStatus.Idle, refreshedState.status)
            assertEquals(initialState.revision + 1, refreshedState.revision)
        } finally {
            viewModel.clearForTest()
        }
    }

    @Test
    fun pullRefreshFailureWithReduceErrorBumpsRevisionAndRepeatedFailuresEmitNewInstances() = runBlocking {
        val sharedError = IllegalStateException("network offline")
        val viewModel = TestRefreshViewModel {
            reduceError { sharedError }
        }

        try {
            val firstErrorState = awaitState(viewModel) { it.status is PageStatus.Error }
            val firstErrorStatus = assertIs<PageStatus.Error>(firstErrorState.status)

            viewModel.refresh(contentLoading = false).join()
            val secondErrorState = awaitState(viewModel) { it.revision > firstErrorState.revision }
            val secondErrorStatus = assertIs<PageStatus.Error>(secondErrorState.status)

            assertEquals(firstErrorState.revision + 1, secondErrorState.revision)
            assertNotSame(firstErrorStatus, secondErrorStatus)
        } finally {
            viewModel.clearForTest()
        }
    }

    @Test
    fun pullRefreshUncaughtFailureBumpsRevisionAndSetsErrorStatus() = runBlocking {
        var shouldFail = false
        val viewModel = TestRefreshViewModel {
            if (shouldFail) throw IllegalStateException("boom")
            reduceData { state.copy(value = "loaded") }
        }

        try {
            val loadedState = awaitState(viewModel) {
                it.status == PageStatus.Idle && it.data.value == "loaded"
            }

            shouldFail = true
            viewModel.refresh(contentLoading = false).join()
            val errorState = awaitState(viewModel) { it.status is PageStatus.Error }

            assertIs<PageStatus.Error>(errorState.status)
            assertEquals("loaded", errorState.data.value)
            assertTrue(errorState.revision > loadedState.revision)
        } finally {
            viewModel.clearForTest()
        }
    }

    @Test
    fun pullRefreshRetrySuccessClearsPreviousErrorAndBumpsRevision() = runBlocking {
        var shouldFail = false
        val viewModel = TestRefreshViewModel {
            if (shouldFail) {
                reduceError { IllegalStateException("temporary outage") }
            } else {
                reduceData { state.copy(value = "loaded") }
            }
        }

        try {
            awaitState(viewModel) { it.status == PageStatus.Idle && it.data.value == "loaded" }

            shouldFail = true
            viewModel.refresh(contentLoading = false).join()
            val errorState = awaitState(viewModel) { it.status is PageStatus.Error }

            shouldFail = false
            viewModel.refresh(contentLoading = false).join()
            val recoveredState = awaitState(viewModel) { it.status == PageStatus.Idle }

            assertEquals(PageStatus.Idle, recoveredState.status)
            assertEquals("loaded", recoveredState.data.value)
            assertTrue(recoveredState.revision > errorState.revision)
        } finally {
            viewModel.clearForTest()
        }
    }

    private data class TestState(val value: String = "initial")

    private class TestRefreshViewModel(
        private val onRefreshSync: suspend Syntax<UiState<TestState>, UiSideEffect<Unit>>.() -> Unit,
    ) : BaseViewModel<TestState, Unit, Unit>() {

        override fun initBaseState(): UiState<TestState> = initBaseLoadingState()

        override fun createInitialState(): TestState = TestState()

        override fun onEvent(event: Unit) = Unit

        override suspend fun Syntax<UiState<TestState>, UiSideEffect<Unit>>.refreshSync() {
            onRefreshSync()
        }

        fun clearForTest() {
            onCleared()
        }
    }

    private suspend fun awaitState(
        viewModel: TestRefreshViewModel,
        timeoutMs: Long = 2_000L,
        predicate: (UiState<TestState>) -> Boolean,
    ): UiState<TestState> = withTimeout(timeoutMs) {
        viewModel.container.stateFlow.first(predicate)
    }
}
