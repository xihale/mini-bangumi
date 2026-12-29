package top.xihale.bangumi.mini.features.subject.detail.page.blog

import androidx.paging.PagingConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import top.xihale.bangumi.mini.shared.core.types.list.ListBlogType
import top.xihale.bangumi.mini.shared.data.model.request.list.blog.ListBlogParam
import top.xihale.bangumi.mini.shared.data.model.response.base.ComposeId
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeBlogDisplay
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeBlogEntry
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.repository.BlogRepository
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController
import top.xihale.bangumi.mini.shared.data.repository.datasource.createMemoryOffsetLimitPagingController
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * [SubjectDetailBlogViewModel] 分页参数构造与点击目标路由解析测试。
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

    private class RecordingBlogRepository : BlogRepository {
        val recordedParams = mutableListOf<ListBlogParam>()

        override fun fetchBlogPager(param: ListBlogParam): MemoryPagingController<ComposeBlogDisplay, Long> {
            recordedParams += param
            return createMemoryOffsetLimitPagingController(
                pagingConfig = PagingConfig(pageSize = 20),
                idSelector = { it.uniqueKey },
                onLoadData = { emptyList() },
            )
        }

        override suspend fun fetchBlogDetail(blogId: Long): Result<ComposeBlogEntry> = error("unused")

        override suspend fun fetchBlogComments(blogId: Long): Result<List<ComposeReply>> = error("unused")

        override suspend fun fetchBlogRelateSubjects(blogId: Long): Result<List<ComposeSubject>> = error("unused")

        override suspend fun submitBlogReaction(commentId: Long, value: String?): Result<Unit> = error("unused")

        override suspend fun submitBlogComment(
            blogId: Long,
            content: String,
            turnstile: String,
            replyTo: Long?,
        ): Result<ComposeId> = error("unused")

        override suspend fun submitCreateBlog(
            title: String,
            content: String,
            turnstile: String,
            public: Boolean,
            tags: List<String>,
            subjectIDs: List<Long>,
        ): Result<ComposeId> = error("unused")
    }
}
