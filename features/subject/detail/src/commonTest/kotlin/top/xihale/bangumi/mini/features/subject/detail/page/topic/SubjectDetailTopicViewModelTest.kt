package top.xihale.bangumi.mini.features.subject.detail.page.topic

import androidx.paging.PagingConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.core.types.list.ListTopicType
import top.xihale.bangumi.mini.shared.data.model.request.list.topic.ListTopicParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.topic.ComposeTopicDetail
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController
import top.xihale.bangumi.mini.shared.data.repository.datasource.createMemoryOffsetLimitPagingController
import top.xihale.bangumi.mini.shared.test.fixtures.StubTopicRepository
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * [SubjectDetailTopicViewModel] 分页参数构造与点击目标路由解析测试。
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

        override fun fetchTopicPager(param: ListTopicParam): MemoryPagingController<ComposeTopicDetail, Long> {
            recordedParams += param
            return createMemoryOffsetLimitPagingController(
                pagingConfig = PagingConfig(pageSize = 20),
                idSelector = { it.id },
                onLoadData = { emptyList() },
            )
        }
    }
}
