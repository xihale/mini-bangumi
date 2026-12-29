package top.xihale.bangumi.mini.shared.test.fixtures

import top.xihale.bangumi.mini.shared.core.types.CollectionEpisodeType
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectProgressParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.repository.CollectionRepository
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController

/**
 * [CollectionRepository] 开放桩基类，所有未覆写方法均抛出 `error("Unused")`。
 */
open class StubCollectionRepository : CollectionRepository {
    override fun fetchMyCollectionSubjectPager(
        @SubjectType subjectType: Int,
        @CollectionType type: Int,
        fetchEpisode: Boolean,
    ): MemoryPagingController<ComposeSubject, Long> = error("Unused")

    override suspend fun submitBookmarkOrCancelMono(
        monoId: Long,
        @MonoType type: Int,
        bookmarked: Boolean,
    ): Result<Boolean> = error("Unused")

    override suspend fun submitUpdateUserEpisode(
        subjectId: Long,
        episodes: List<ComposeEpisode>,
        @CollectionEpisodeType type: Int,
    ): Result<Unit> = error("Unused")

    override suspend fun submitUpdateSubjectCollection(
        subjectId: Long,
        update: CollectionSubjectParam,
    ): Result<Unit> = error("Unused")

    override suspend fun submitUpdateSubjectProgress(
        subjectId: Long,
        update: CollectionSubjectProgressParam,
    ): Result<Unit> = error("Unused")

    override suspend fun submitRemoveSubjectCollection(subjectId: Long): Result<Unit> = error("Unused")
}
