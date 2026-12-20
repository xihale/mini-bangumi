package top.xihale.bangumi.mini.shared.data.repository

import top.xihale.bangumi.mini.shared.core.types.CollectionEpisodeType
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectProgressParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController

interface CollectionRepository {

    fun fetchMyCollectionSubjectPager(
        @SubjectType subjectType: Int = SubjectType.UNKNOWN,
        @CollectionType type: Int = CollectionType.UNKNOWN,
        fetchEpisode: Boolean = false,
    ): MemoryPagingController<ComposeSubject, Long>

    /**
     * 收藏或取消收藏 人物或角色
     */
    suspend fun submitBookmarkOrCancelMono(
        monoId: Long,
        @MonoType type: Int,
        bookmarked: Boolean,
    ): Result<Boolean>


    /**
     * 批量更新，仅支持没有收藏记录的 EP 格子，如果已经有状态了会跳过
     */
    suspend fun submitUpdateUserEpisode(
        subjectId: Long,
        episodes: List<ComposeEpisode>,
        @CollectionEpisodeType type: Int,
    ): Result<Unit>

    /**
     * 添加或更新条目收藏
     */
    suspend fun submitUpdateSubjectCollection(
        subjectId: Long,
        update: CollectionSubjectParam,
    ): Result<Unit>

    /**
     * 更新条目收藏的格子进度
     */
    suspend fun submitUpdateSubjectProgress(
        subjectId: Long,
        update: CollectionSubjectProgressParam,
    ): Result<Unit>

    suspend fun submitRemoveSubjectCollection(subjectId: Long): Result<Unit>
}
