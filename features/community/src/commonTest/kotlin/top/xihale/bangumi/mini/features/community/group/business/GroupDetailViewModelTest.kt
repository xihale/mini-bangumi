package top.xihale.bangumi.mini.features.community.group.business

import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import top.xihale.bangumi.mini.features.community.group.groupDetailTopicComposeDestination
import top.xihale.bangumi.mini.shared.core.types.PublishPostType
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.model.request.list.group.ListGroupParam
import top.xihale.bangumi.mini.shared.data.model.request.list.topic.ListTopicParam
import top.xihale.bangumi.mini.shared.data.model.response.base.ComposeId
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeGroup
import top.xihale.bangumi.mini.shared.data.model.response.bgm.topic.ComposeTopicDetail
import top.xihale.bangumi.mini.shared.data.repository.GroupRepository
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController
import top.xihale.bangumi.mini.shared.test.fixtures.StubTopicRepository
import top.xihale.bangumi.mini.shared.test.fixtures.TestUserManagerFactory
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * [GroupDetailViewModel] 发布讨论路由解析与发布成功后话题分页刷新单元测试。
 */
class GroupDetailViewModelTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Default)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun groupTopicComposeDestinationRequiresNonBlankGroupName() {
        assertEquals(
            Screen.PublishMain(
                type = PublishPostType.TOPIC_GROUP,
                publishAttachId = "bangumi",
            ),
            groupDetailTopicComposeDestination("bangumi"),
        )
        assertNull(groupDetailTopicComposeDestination(""))
        assertNull(groupDetailTopicComposeDestination("   "))
    }

    @Test
    fun refreshesTopicsOnlyOnMatchingGroupTopicPublishSuccess() = runBlocking {
        val controller = RecordingPagingController<ComposeTopicDetail, Long>()
        val topicRepo = RecordingTopicRepository(controller)
        val groupRepo = StubGroupRepository()
        val userManager = TestUserManagerFactory.create()
        val personalStateStore = PersonalStateStore()
        val viewModel = GroupDetailViewModel(
            args = Screen.GroupDetail(groupName = "bangumi"),
            groupRepository = groupRepo,
            topicRepository = topicRepo,
            userManager = userManager,
            personalStateStore = personalStateStore,
        )
        try {
            // 等待 viewModelScope 订阅就绪
            delay(50)

            // 类型不匹配与小组不匹配均不触发刷新
            personalStateStore.emitPublishSuccess(
                type = PublishPostType.TOPIC_SUBJECT,
                publishAttachId = "bangumi",
                publishSuccessId = "1",
            )
            personalStateStore.emitPublishSuccess(
                type = PublishPostType.TOPIC_GROUP,
                publishAttachId = "other-group",
                publishSuccessId = "2",
            )
            personalStateStore.emitPublishSuccess(
                type = PublishPostType.BLOG,
                publishAttachId = "bangumi",
                publishSuccessId = "3",
            )
            delay(80)
            assertEquals(0, controller.refreshCalls)

            // 匹配当前小组的 TOPIC_GROUP 事件触发刷新
            personalStateStore.emitPublishSuccess(
                type = PublishPostType.TOPIC_GROUP,
                publishAttachId = "bangumi",
                publishSuccessId = "4",
            )
            delay(80)
            assertEquals(1, controller.refreshCalls)
        } finally {
            viewModel.viewModelScope.cancel()
            viewModel.container.cancel()
            userManager.cancel()
        }
    }

    private class RecordingTopicRepository(
        private val controller: MemoryPagingController<ComposeTopicDetail, Long>,
    ) : StubTopicRepository() {
        override fun fetchTopicPager(param: ListTopicParam): MemoryPagingController<ComposeTopicDetail, Long> =
            controller
    }

    private class StubGroupRepository : GroupRepository {
        override fun fetchGroupPager(param: ListGroupParam): MemoryPagingController<ComposeGroup, String> =
            RecordingPagingController()

        override suspend fun fetchGroupDetail(name: String): Result<ComposeGroup> =
            Result.success(ComposeGroup(name = name))

        override suspend fun submitJoinOrExitGroup(name: String, isJoin: Boolean): Result<ComposeGroup> =
            Result.success(ComposeGroup(name = name))

        override suspend fun submitCreateGroupTopic(
            groupName: String,
            title: String,
            content: String,
            turnstile: String,
        ): Result<ComposeId> = Result.success(ComposeId())
    }

    private class RecordingPagingController<T : Any, Id : Any> : MemoryPagingController<T, Id> {
        var refreshCalls = 0
        override val flow: Flow<PagingData<T>> = emptyFlow()
        override suspend fun updateById(id: Id, transform: (T) -> T): Boolean = false
        override suspend fun updateWhere(predicate: (T) -> Boolean, transform: (T) -> T): Boolean = false
        override suspend fun replaceById(id: Id, item: T): Boolean = false
        override suspend fun removeById(id: Id): Boolean = false
        override suspend fun insert(item: T, index: Int): Boolean = false
        override suspend fun filter(predicate: (T) -> Boolean): Boolean = false
        override suspend fun sortWith(comparator: Comparator<in T>): Boolean = false
        override suspend fun replaceAll(transform: (List<T>) -> List<T>): Boolean = false
        override fun refresh() {
            refreshCalls++
        }
    }
}
