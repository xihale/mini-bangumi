package top.xihale.bangumi.mini.features.subject.detail.page.chart

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectStats
import top.xihale.bangumi.mini.shared.test.fixtures.StubSubjectRepository
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs

/**
 * [SubjectDetailChartViewModel] 刷新与错误重试事件测试。
 */
class SubjectDetailChartViewModelTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Default)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun onRefreshWithLoadingTrueRetriesAfterErrorAndPopulatesStats() = runBlocking {
        val expectedStats = ComposeSubjectStats(
            interestType = ComposeSubjectStats.TypeData(title = "收藏分布"),
        )
        val repository = QueuedStatsSubjectRepository(
            ArrayDeque(
                listOf(
                    Result.failure(IllegalStateException("network error")),
                    Result.success(expectedStats),
                )
            )
        )
        val viewModel = SubjectDetailChartViewModel(
            subjectRepository = repository,
            subjectId = 42L,
        )
        try {
            val errorState = withTimeout(5_000) {
                viewModel.container.stateFlow.first { it.status is PageStatus.Error }
            }
            assertIs<PageStatus.Error>(errorState.status)
            assertEquals(1, repository.fetchStatsCalls)

            viewModel.onEvent(SubjectDetailChartEvent.Action.OnRefresh(loading = true))

            val recoveredState = withTimeout(5_000) {
                viewModel.container.stateFlow.first {
                    it.status == PageStatus.Idle && it.data.stats == expectedStats
                }
            }
            assertEquals(PageStatus.Idle, recoveredState.status)
            assertEquals(expectedStats, recoveredState.data.stats)
            assertEquals(2, repository.fetchStatsCalls)
        } finally {
            viewModel.container.cancel()
        }
    }

    @Test
    fun onRefreshWithLoadingFalseIncrementsRevisionEvenWhenStatsUnchanged() = runBlocking {
        val stats = ComposeSubjectStats(
            interestType = ComposeSubjectStats.TypeData(title = "收藏分布"),
        )
        val repository = QueuedStatsSubjectRepository(
            ArrayDeque(
                listOf(
                    Result.success(stats),
                    Result.success(stats),
                )
            )
        )
        val viewModel = SubjectDetailChartViewModel(
            subjectRepository = repository,
            subjectId = 42L,
        )
        try {
            val initialState = withTimeout(5_000) {
                viewModel.container.stateFlow.first {
                    it.status == PageStatus.Idle && it.data.stats == stats
                }
            }
            val initialRevision = initialState.revision
            val observedStatuses = mutableListOf<PageStatus>()
            val collectorJob = launch(Dispatchers.Unconfined) {
                viewModel.container.stateFlow.collect { observedStatuses += it.status }
            }
            try {
                observedStatuses.clear()

                viewModel.onEvent(SubjectDetailChartEvent.Action.OnRefresh(loading = false))

                val refreshedState = withTimeout(5_000) {
                    viewModel.container.stateFlow.first { it.revision > initialRevision }
                }
                assertEquals(initialRevision + 1, refreshedState.revision)
                assertEquals(PageStatus.Idle, refreshedState.status)
                assertEquals(stats, refreshedState.data.stats)
                assertEquals(2, repository.fetchStatsCalls)
                assertFalse(observedStatuses.contains(PageStatus.Loading))
            } finally {
                collectorJob.cancel()
            }
        } finally {
            viewModel.container.cancel()
        }
    }

    @Test
    fun onRefreshWithLoadingFalseTransitionsToErrorWhenFetchFails() = runBlocking {
        val stats = ComposeSubjectStats(
            interestType = ComposeSubjectStats.TypeData(title = "收藏分布"),
        )
        val repository = QueuedStatsSubjectRepository(
            ArrayDeque(
                listOf(
                    Result.success(stats),
                    Result.failure(IllegalStateException("refresh failed")),
                )
            )
        )
        val viewModel = SubjectDetailChartViewModel(
            subjectRepository = repository,
            subjectId = 42L,
        )
        try {
            withTimeout(5_000) {
                viewModel.container.stateFlow.first {
                    it.status == PageStatus.Idle && it.data.stats == stats
                }
            }

            viewModel.onEvent(SubjectDetailChartEvent.Action.OnRefresh(loading = false))

            val errorState = withTimeout(5_000) {
                viewModel.container.stateFlow.first { it.status is PageStatus.Error }
            }
            assertIs<PageStatus.Error>(errorState.status)
            assertEquals(2, repository.fetchStatsCalls)
        } finally {
            viewModel.container.cancel()
        }
    }

    /**
     * 按预设队列返回统计接口结果的测试桩仓库。
     *
     * @param responses 每次调用 [fetchSubjectStats] 依次返回的结果队列。
     */
    private class QueuedStatsSubjectRepository(
        private val responses: ArrayDeque<Result<ComposeSubjectStats>>,
    ) : StubSubjectRepository() {
        var fetchStatsCalls: Int = 0
            private set

        override suspend fun fetchSubjectStats(id: Long): Result<ComposeSubjectStats> {
            fetchStatsCalls += 1
            return responses.removeFirst()
        }
    }
}
