package top.xihale.bangumi.mini.features.community.rakuen.business

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import top.xihale.bangumi.mini.features.community.list.blogListDestination
import top.xihale.bangumi.mini.features.community.list.groupListDestination
import top.xihale.bangumi.mini.features.community.list.topicListDestination
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.core.types.list.ListTopicType
import top.xihale.bangumi.mini.shared.data.model.request.bgm.GroupTopicFilter
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeBlogDisplay
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeBlogEntry
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeGroup
import top.xihale.bangumi.mini.shared.data.model.response.bgm.topic.ComposeTopicDetail
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class RakuenViewModelTest {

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
    fun initialStateExposesThreeTabsAndPublicDefaults() = runBlocking {
        val viewModel = RakuenViewModel()
        try {
            val state = viewModel.container.stateFlow.first().data
            assertEquals(
                listOf(RakuenTab.GROUP_TOPICS, RakuenTab.SUBJECT_TOPICS, RakuenTab.BLOGS),
                state.tabs.map { it.type },
            )
            assertEquals(GroupTopicFilter.ALL, state.selectedGroupTopicFilter)
            assertFalse(state.isGroupTopicFilterRequiresLogin)
            assertEquals(SubjectType.ANIME, state.selectedBlogSubjectType)
            assertEquals(
                listOf(
                    GroupTopicFilter.ALL,
                    GroupTopicFilter.JOINED,
                    GroupTopicFilter.CREATED,
                    GroupTopicFilter.REPLIED,
                ),
                state.groupTopicFilters.map { it.type },
            )
        } finally {
            viewModel.viewModelScope.cancel()
            viewModel.container.cancel()
        }
    }

    @Test
    fun selectingPersonalGroupTopicFiltersRequiresLogin() = runBlocking {
        val viewModel = RakuenViewModel()
        try {
            viewModel.onEvent(RakuenEvent.Action.OnSelectGroupTopicFilter(GroupTopicFilter.JOINED))
            testDispatcher.scheduler.advanceUntilIdle()
            val joinedState = viewModel.container.stateFlow.first {
                it.data.selectedGroupTopicFilter == GroupTopicFilter.JOINED
            }.data
            assertTrue(joinedState.isGroupTopicFilterRequiresLogin)

            viewModel.onEvent(RakuenEvent.Action.OnSelectGroupTopicFilter(GroupTopicFilter.CREATED))
            testDispatcher.scheduler.advanceUntilIdle()
            val createdState = viewModel.container.stateFlow.first {
                it.data.selectedGroupTopicFilter == GroupTopicFilter.CREATED
            }.data
            assertTrue(createdState.isGroupTopicFilterRequiresLogin)

            viewModel.onEvent(RakuenEvent.Action.OnSelectGroupTopicFilter(GroupTopicFilter.REPLIED))
            testDispatcher.scheduler.advanceUntilIdle()
            val repliedState = viewModel.container.stateFlow.first {
                it.data.selectedGroupTopicFilter == GroupTopicFilter.REPLIED
            }.data
            assertTrue(repliedState.isGroupTopicFilterRequiresLogin)

            viewModel.onEvent(RakuenEvent.Action.OnSelectGroupTopicFilter(GroupTopicFilter.ALL))
            testDispatcher.scheduler.advanceUntilIdle()
            val allState = viewModel.container.stateFlow.first {
                it.data.selectedGroupTopicFilter == GroupTopicFilter.ALL
            }.data
            assertFalse(allState.isGroupTopicFilterRequiresLogin)
        } finally {
            viewModel.viewModelScope.cancel()
            viewModel.container.cancel()
        }
    }

    @Test
    fun selectingBlogSubjectTypeUpdatesState() = runBlocking {
        val viewModel = RakuenViewModel()
        try {
            viewModel.onEvent(RakuenEvent.Action.OnSelectBlogSubjectType(SubjectType.GAME))
            testDispatcher.scheduler.advanceUntilIdle()
            val state = viewModel.container.stateFlow.first {
                it.data.selectedBlogSubjectType == SubjectType.GAME
            }.data
            assertEquals(SubjectType.GAME, state.selectedBlogSubjectType)
        } finally {
            viewModel.viewModelScope.cancel()
            viewModel.container.cancel()
        }
    }

    @Test
    fun destinationHelpersResolveValidDetailScreens() {
        assertEquals(
            Screen.TopicDetail(topicId = 101L, type = TopicType.TYPE_GROUP),
            topicListDestination(
                item = ComposeTopicDetail(id = 101L, topicType = ""),
                listType = ListTopicType.GROUP_ALL,
            ),
        )
        assertEquals(
            Screen.TopicDetail(topicId = 202L, type = TopicType.TYPE_SUBJECT),
            topicListDestination(
                item = ComposeTopicDetail(id = 202L, topicType = ""),
                listType = ListTopicType.SUBJECT_ALL,
            ),
        )
        assertNull(
            topicListDestination(
                item = ComposeTopicDetail(id = 0L, topicType = TopicType.TYPE_GROUP),
                listType = ListTopicType.GROUP_ALL,
            ),
        )

        assertEquals(
            Screen.BlogDetail(blogId = 303L),
            blogListDestination(ComposeBlogDisplay(id = 1L, blog = ComposeBlogEntry(id = 303L))),
        )
        assertNull(blogListDestination(ComposeBlogDisplay(id = 0L, blog = ComposeBlogEntry(id = 0L))))

        assertEquals(
            Screen.GroupDetail(groupName = "boring"),
            groupListDestination(ComposeGroup(name = "boring")),
        )
        assertNull(groupListDestination(ComposeGroup(name = "")))
    }
}
