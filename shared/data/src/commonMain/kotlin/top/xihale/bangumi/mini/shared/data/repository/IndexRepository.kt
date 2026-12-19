package top.xihale.bangumi.mini.shared.data.repository

import top.xihale.bangumi.mini.shared.data.model.request.bgm.CreateIndexParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.IndexCreateParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.UpdateIndexParam
import top.xihale.bangumi.mini.shared.data.model.request.list.index.ListIndexParam
import top.xihale.bangumi.mini.shared.data.model.request.list.index.ListIndexRelatedParam
import top.xihale.bangumi.mini.shared.data.model.response.base.ComposeId
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.index.ComposeIndex
import top.xihale.bangumi.mini.shared.data.model.response.bgm.index.ComposeIndexRelated
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController

interface IndexRepository {
    fun fetchIndexPager(param: ListIndexParam): MemoryPagingController<ComposeIndex, Long>

    fun fetchIndexRelatePager(param: ListIndexRelatedParam): MemoryPagingController<ComposeIndexRelated, Long>

    suspend fun fetchUserCreatedIndex(username: String): Result<List<ComposeIndex>>

    suspend fun fetchIndexDetail(indexId: Long): Result<ComposeIndex>

    suspend fun fetchIndexComments(indexId: Long): Result<List<ComposeReply>>

    suspend fun submitBookmarkOrCancelIndex(indexId: Long, bookmarked: Boolean): Result<Boolean>

    suspend fun submitIndexAddRelated(indexId: Long, param: IndexCreateParam): Result<Unit>

    /**
     * 创建新目录。
     *
     * @param param 目录标题、简介与可见性参数
     */
    suspend fun submitCreateIndex(param: CreateIndexParam): Result<ComposeId>

    /**
     * 更新目录信息。
     *
     * @param indexId 目录 ID
     * @param param 需要更新的目录字段
     */
    suspend fun submitUpdateIndex(indexId: Long, param: UpdateIndexParam): Result<Unit>

    /**
     * 删除目录。
     *
     * @param indexId 目录 ID
     */
    suspend fun submitDeleteIndex(indexId: Long): Result<Unit>

    /**
     * 移除目录中的关联内容。
     *
     * @param indexId 目录 ID
     * @param relatedId 关联记录 ID
     */
    suspend fun submitDeleteIndexRelated(indexId: Long, relatedId: Long): Result<Unit>

    suspend fun submitIndexComment(
        indexId: Long,
        content: String,
        turnstile: String,
        replyTo: Long? = null
    ): Result<ComposeId>

}