package top.xihale.bangumi.mini.features.subject.detail.page.topic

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
import top.xihale.bangumi.mini.shared.core.types.PublishPostType
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.core.types.list.ListTopicType
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.model.request.list.topic.ListTopicParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.topic.ComposeTopicDetail
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController
import top.xihale.bangumi.mini.shared.test.fixtures.StubTopicRepository
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * [SubjectDetailTopicViewModel] 分页参数构造、路由解析与发布成功后刷新测试。
 */
class SubjectDetailTopicViewModelTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Default)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun createsSubjectTargetTopicPagerWithSubjectId() {
        val repository = RecordingTopicRepository()
        val viewModel = SubjectDetailTopicViewModel(
            subjectId = 12345L,
            topicRepository = repository,
            personalStateStore = PersonalStateStore(),
        )
        try {
            assertEquals(1, repository.recordedParams.size)
            assertEquals(
                ListTopicParam(
                    type = ListTopicType.SUBJECT_TARGET,
                    subjectID = 12345L,
                ),
                repository.recordedParams.single(),
            )
        } finally {
            viewModel.viewModelScope.cancel()
            viewModel.container.cancel()
        }
    }

    @Test
    fun topicComposeDestinationRequiresPositiveSubjectId() {
        assertEquals(
            Screen.PublishMain(
                type = PublishPostType.TOPIC_SUBJECT,
                publishAttachId = "12345",
            ),
            subjectDetailTopicComposeDestination(12345L),
        )
        assertNull(subjectDetailTopicComposeDestination(0L))
        assertNull(subjectDetailTopicComposeDestination(-1L))
    }

    @Test
    fun refreshesTopicsOnlyOnMatchingSubjectTopicPublishSuccess() = runBlocking {
        val repository = RecordingTopicRepository()
        val personalStateStore = PersonalStateStore()
        val viewModel = SubjectDetailTopicViewModel(
            subjectId = 12345L,
            topicRepository = repository,
            personalStateStore = personalStateStore,
        )
        try {
            delay(50)

            personalStateStore.emitPublishSuccess(
                type = PublishPostType.TOPIC_GROUP,
                publishAttachId = "12345",
                publishSuccessId = "1",
            )
            personalStateStore.emitPublishSuccess(
                type = PublishPostType.TOPIC_SUBJECT,
                publishAttachId = "99999",
                publishSuccessId = "2",
            )
            personalStateStore.emitPublishSuccess(
                type = PublishPostType.BLOG,
                publishAttachId = "12345",
                publishSuccessId = "3",
            )
            delay(80)
            assertEquals(0, repository.controller.refreshCalls)

            personalStateStore.emitPublishSuccess(
                type = PublishPostType.TOPIC_SUBJECT,
                publishAttachId = "12345",
                publishSuccessId = "4",
            )
            delay(80)
            assertEquals(1, repository.controller.refreshCalls)
        } finally {
            viewModel.viewModelScope.cancel()
            viewModel.container.cancel()
        }
    }

    @Test
    fun topicDestinationReturnsSubjectTopicDetailForPositiveIdOnly() {
        assertEquals(
            Screen.TopicDetail(9876L, TopicType.TYPE_SUBJECT),
            subjectDetailTopicDestination(ComposeTopicDetail(id = 9876L)),
        )
        assertNull(subjectDetailTopicDestination(ComposeTopicDetail(id = 0L)))
        assertNull(subjectDetailTopicDestination(ComposeTopicDetail(id = -5L)))
    }

    @Test
    fun topicUserDestinationRequiresNonBlankUsername() {
        assertEquals(
            Screen.UserDetail("alice"),
            subjectDetailTopicUserDestination(ComposeUser(username = "alice")),
        )
        assertNull(subjectDetailTopicUserDestination(ComposeUser(username = "")))
        assertNull(subjectDetailTopicUserDestination(ComposeUser(username = "   ")))
    }

    private class RecordingTopicRepository : StubTopicRepository() {
        val recordedParams = mutableListOf<ListTopicParam>()
        val controller = RecordingPagingController<ComposeTopicDetail, Long>()

        override fun fetchTopicPager(param: ListTopicParam): MemoryPagingController<ComposeTopicDetail, Long> {
            recordedParams += param
            return controller
        }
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
