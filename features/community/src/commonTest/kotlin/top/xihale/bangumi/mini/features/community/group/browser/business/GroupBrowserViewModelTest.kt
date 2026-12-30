package top.xihale.bangumi.mini.features.community.group.browser.business

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import top.xihale.bangumi.mini.shared.data.model.emnu.GroupFilterMode
import top.xihale.bangumi.mini.shared.data.model.emnu.GroupSortType
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class GroupBrowserViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialStateUsesSupportedSortOptionsAndPublicFilterMode() = runBlocking {
        val viewModel = GroupBrowserViewModel()
        try {
            val state = viewModel.container.stateFlow.first().data
            assertEquals(GroupFilterMode.All, state.selectedMode)
            assertEquals(GroupSortType.TOPICS, state.selectedSort)
            assertFalse(state.requiresLogin)
            val sortValues = state.sortTypes.map { it.type }
            assertEquals(
                listOf(GroupSortType.TOPICS, GroupSortType.MEMBERS, GroupSortType.CREATED),
                sortValues,
            )
            assertFalse(GroupSortType.POSTS in sortValues)
            assertFalse(GroupSortType.UPDATED in sortValues)
        } finally {
            viewModel.viewModelScope.cancel()
            viewModel.container.cancel()
        }
    }

    @Test
    fun selectingJoinedOrManagedModeRequiresLogin() = runBlocking {
        val viewModel = GroupBrowserViewModel()
        try {
            viewModel.onEvent(GroupBrowserEvent.Action.OnSelectMode(GroupFilterMode.Joined))
            testDispatcher.scheduler.advanceUntilIdle()
            val joinedState = viewModel.container.stateFlow.first {
                it.data.selectedMode == GroupFilterMode.Joined
            }.data
            assertTrue(joinedState.requiresLogin)

            viewModel.onEvent(GroupBrowserEvent.Action.OnSelectMode(GroupFilterMode.Managed))
            testDispatcher.scheduler.advanceUntilIdle()
            val managedState = viewModel.container.stateFlow.first {
                it.data.selectedMode == GroupFilterMode.Managed
            }.data
            assertTrue(managedState.requiresLogin)

            viewModel.onEvent(GroupBrowserEvent.Action.OnSelectMode(GroupFilterMode.All))
            testDispatcher.scheduler.advanceUntilIdle()
            val allState = viewModel.container.stateFlow.first {
                it.data.selectedMode == GroupFilterMode.All
            }.data
            assertFalse(allState.requiresLogin)
        } finally {
            viewModel.viewModelScope.cancel()
            viewModel.container.cancel()
        }
    }

    @Test
    fun selectingSortUpdatesState() = runBlocking {
        val viewModel = GroupBrowserViewModel()
        try {
            viewModel.onEvent(GroupBrowserEvent.Action.OnSelectSort(GroupSortType.MEMBERS))
            testDispatcher.scheduler.advanceUntilIdle()
            val membersState = viewModel.container.stateFlow.first {
                it.data.selectedSort == GroupSortType.MEMBERS
            }.data
            assertEquals(GroupSortType.MEMBERS, membersState.selectedSort)

            viewModel.onEvent(GroupBrowserEvent.Action.OnSelectSort(GroupSortType.CREATED))
            testDispatcher.scheduler.advanceUntilIdle()
            val createdState = viewModel.container.stateFlow.first {
                it.data.selectedSort == GroupSortType.CREATED
            }.data
            assertEquals(GroupSortType.CREATED, createdState.selectedSort)
        } finally {
            viewModel.viewModelScope.cancel()
            viewModel.container.cancel()
        }
    }
}
