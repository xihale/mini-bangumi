package top.xihale.bangumi.mini.features.subject.detail.page.blog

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
import top.xihale.bangumi.mini.shared.core.types.list.ListBlogType
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.model.request.list.blog.ListBlogParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeBlogDisplay
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeBlogEntry
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController
import top.xihale.bangumi.mini.shared.test.fixtures.StubBlogRepository
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * [SubjectDetailBlogViewModel] 分页参数构造、路由解析与发布成功后刷新测试。
 */
class SubjectDetailBlogViewModelTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Default)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun createsSubjectRelatedBlogPagerWithSubjectId() {
        val repository = RecordingBlogRepository()
        val viewModel = SubjectDetailBlogViewModel(
            subjectId = 67890L,
            blogRepository = repository,
            personalStateStore = PersonalStateStore(),
        )
        try {
            assertEquals(1, repository.recordedParams.size)
            assertEquals(
                ListBlogParam(
                    type = ListBlogType.SUBJECT_RELATED,
                    subjectId = 67890L,
                ),
                repository.recordedParams.single(),
            )
        } finally {
            viewModel.viewModelScope.cancel()
            viewModel.container.cancel()
        }
    }

    @Test
    fun blogComposeDestinationGuardsAgainstEmptySubject() {
        val subject = ComposeSubject(id = 67890L, name = "Steins;Gate")
        assertEquals(
            Screen.PublishMain(
                type = PublishPostType.BLOG,
                publishAttachId = "67890",
                attachSubjects = listOf(subject),
            ),
            subjectDetailBlogComposeDestination(subject),
        )
        assertNull(subjectDetailBlogComposeDestination(ComposeSubject.Empty))
        assertNull(subjectDetailBlogComposeDestination(ComposeSubject(id = -1L)))
    }

    @Test
    fun refreshesBlogsOnlyOnMatchingSubjectBlogPublishSuccess() = runBlocking {
        val repository = RecordingBlogRepository()
        val personalStateStore = PersonalStateStore()
        val viewModel = SubjectDetailBlogViewModel(
            subjectId = 67890L,
            blogRepository = repository,
            personalStateStore = personalStateStore,
        )
        try {
            delay(50)

            // 独立日志（无 attachId）、其他条目日志、非日志类型均不触发刷新
            personalStateStore.emitPublishSuccess(
                type = PublishPostType.BLOG,
                publishAttachId = "",
                publishSuccessId = "1",
            )
            personalStateStore.emitPublishSuccess(
                type = PublishPostType.BLOG,
                publishAttachId = "99999",
                publishSuccessId = "2",
            )
            personalStateStore.emitPublishSuccess(
                type = PublishPostType.TOPIC_SUBJECT,
                publishAttachId = "67890",
                publishSuccessId = "3",
            )
            delay(80)
            assertEquals(0, repository.controller.refreshCalls)

            personalStateStore.emitPublishSuccess(
                type = PublishPostType.BLOG,
                publishAttachId = "67890",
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
    fun blogDestinationPrefersPositiveBlogIdAndFallsBackToUniqueKey() {
        assertEquals(
            Screen.BlogDetail(555L),
            subjectDetailBlogDestination(
                ComposeBlogDisplay(
                    id = 111L,
                    blog = ComposeBlogEntry(id = 555L),
                ),
            ),
        )
        assertEquals(
            Screen.BlogDetail(222L),
            subjectDetailBlogDestination(
                ComposeBlogDisplay(
                    id = 222L,
                    blog = ComposeBlogEntry.Empty,
                ),
            ),
        )
        assertNull(
            subjectDetailBlogDestination(
                ComposeBlogDisplay(
                    id = 0L,
                    blog = ComposeBlogEntry(id = 0L),
                ),
            ),
        )
    }

    @Test
    fun blogUserDestinationRequiresNonBlankUsername() {
        assertEquals(
            Screen.UserDetail("bob"),
            subjectDetailBlogUserDestination(ComposeUser(username = "bob")),
        )
        assertNull(subjectDetailBlogUserDestination(ComposeUser(username = "")))
        assertNull(subjectDetailBlogUserDestination(ComposeUser(username = "  ")))
    }

    private class RecordingBlogRepository : StubBlogRepository() {
        val recordedParams = mutableListOf<ListBlogParam>()
        val controller = RecordingPagingController<ComposeBlogDisplay, Long>()

        override fun fetchBlogPager(param: ListBlogParam): MemoryPagingController<ComposeBlogDisplay, Long> {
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
