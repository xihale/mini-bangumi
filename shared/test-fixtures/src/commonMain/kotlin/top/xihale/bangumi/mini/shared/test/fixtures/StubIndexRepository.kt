package top.xihale.bangumi.mini.shared.test.fixtures

import top.xihale.bangumi.mini.shared.data.model.request.bgm.CreateIndexParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.IndexCreateParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.UpdateIndexParam
import top.xihale.bangumi.mini.shared.data.model.request.list.index.ListIndexParam
import top.xihale.bangumi.mini.shared.data.model.request.list.index.ListIndexRelatedParam
import top.xihale.bangumi.mini.shared.data.model.response.base.ComposeId
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.index.ComposeIndex
import top.xihale.bangumi.mini.shared.data.model.response.bgm.index.ComposeIndexRelated
import top.xihale.bangumi.mini.shared.data.repository.IndexRepository
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController

/**
 * [IndexRepository] 开放桩基类，所有未覆写方法均抛出 `error("Unused")`。
 */
open class StubIndexRepository : IndexRepository {
    override fun fetchIndexPager(param: ListIndexParam): MemoryPagingController<ComposeIndex, Long> = error("Unused")

    override fun fetchIndexRelatePager(
        param: ListIndexRelatedParam,
    ): MemoryPagingController<ComposeIndexRelated, Long> = error("Unused")

    override suspend fun fetchUserCreatedIndex(username: String): Result<List<ComposeIndex>> = error("Unused")

    override suspend fun fetchIndexDetail(indexId: Long): Result<ComposeIndex> = error("Unused")

    override suspend fun fetchIndexComments(indexId: Long): Result<List<ComposeReply>> = error("Unused")

    override suspend fun submitBookmarkOrCancelIndex(indexId: Long, bookmarked: Boolean): Result<Boolean> =
        error("Unused")

    override suspend fun submitIndexAddRelated(indexId: Long, param: IndexCreateParam): Result<Unit> = error("Unused")

    override suspend fun submitCreateIndex(param: CreateIndexParam): Result<ComposeId> = error("Unused")

    override suspend fun submitUpdateIndex(indexId: Long, param: UpdateIndexParam): Result<Unit> = error("Unused")

    override suspend fun submitDeleteIndex(indexId: Long): Result<Unit> = error("Unused")

    override suspend fun submitDeleteIndexRelated(indexId: Long, relatedId: Long): Result<Unit> = error("Unused")

    override suspend fun submitIndexComment(
        indexId: Long,
        content: String,
        turnstile: String,
        replyTo: Long?,
    ): Result<ComposeId> = error("Unused")
}
