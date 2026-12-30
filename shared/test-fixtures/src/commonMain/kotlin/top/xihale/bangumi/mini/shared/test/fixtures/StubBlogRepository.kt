package top.xihale.bangumi.mini.shared.test.fixtures

import top.xihale.bangumi.mini.shared.data.model.request.list.blog.ListBlogParam
import top.xihale.bangumi.mini.shared.data.model.response.base.ComposeId
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeBlogDisplay
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeBlogEntry
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.repository.BlogRepository
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController

/**
 * [BlogRepository] 开放桩基类，所有未覆写方法均抛出 `error("Unused")`。
 */
open class StubBlogRepository : BlogRepository {
    override fun fetchBlogPager(param: ListBlogParam): MemoryPagingController<ComposeBlogDisplay, Long> =
        error("Unused")

    override suspend fun fetchBlogDetail(blogId: Long): Result<ComposeBlogEntry> = error("Unused")

    override suspend fun fetchBlogComments(blogId: Long): Result<List<ComposeReply>> = error("Unused")

    override suspend fun fetchBlogRelateSubjects(blogId: Long): Result<List<ComposeSubject>> = error("Unused")

    override suspend fun submitBlogReaction(commentId: Long, value: String?): Result<Unit> = error("Unused")

    override suspend fun submitBlogComment(
        blogId: Long,
        content: String,
        turnstile: String,
        replyTo: Long?,
    ): Result<ComposeId> = error("Unused")

    override suspend fun submitCreateBlog(
        title: String,
        content: String,
        turnstile: String,
        public: Boolean,
        tags: List<String>,
        subjectIDs: List<Long>,
    ): Result<ComposeId> = error("Unused")
}
