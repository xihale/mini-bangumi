package top.xihale.bangumi.mini.shared.test.fixtures

import kotlinx.coroutines.flow.Flow
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.EpisodeType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionSnapshot
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.ListSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectSearchBody
import top.xihale.bangumi.mini.shared.data.model.request.list.tag.ListTagParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeHomeSection
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoDisplay
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposePage
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeParade
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeTag
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectStats
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectWebInfo
import top.xihale.bangumi.mini.shared.data.model.response.db.ComposeDoubanPhoto
import top.xihale.bangumi.mini.shared.data.model.response.db.ComposeDoubanSuggest
import top.xihale.bangumi.mini.shared.data.repository.SubjectRepository
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController

/**
 * [SubjectRepository] 开放桩基类，所有未覆写方法均抛出 `error("Unused")`。
 */
open class StubSubjectRepository : SubjectRepository {
    override fun fetchSubjectPager(param: ListSubjectParam): MemoryPagingController<ComposeSubjectRelation, Long> = error("Unused")

    override fun fetchSubjectCommentPager(
        subjectId: Long,
        @CollectionType collectionType: Int,
    ): MemoryPagingController<ComposeReply, Long> = error("Unused")

    override fun fetchSearchSuggestion(query: String): Flow<Result<ComposeDoubanSuggest>> = error("Unused")

    override fun fetchSubjectTagPager(param: ListTagParam): MemoryPagingController<ComposeTag, String> = error("Unused")

    override suspend fun fetchSubjectPreview(subject: ComposeSubject): Result<ComposeDoubanPhoto> = error("Unused")

    override suspend fun fetchCalendar(): Result<Map<String, List<ComposeHomeSection>>> = error("Unused")

    override suspend fun fetchTrends(@SubjectType type: Int, limit: Int): Result<List<ComposeHomeSection>> = error("Unused")

    override suspend fun fetchSubjectDetail(subjectId: Long): Result<ComposeSubject> = error("Unused")

    override suspend fun fetchSubjectDetailByWeb(subjectId: Long): Result<ComposeSubjectWebInfo> = error("Unused")

    override suspend fun fetchSubjectWebInfoAndTags(
        subjectId: Long,
    ): Result<Pair<ComposeSubjectWebInfo, List<ComposeTag>>> = error("Unused")

    override suspend fun fetchSubjectParade(subjectId: Long): Result<ComposeParade> = error("Unused")

    override suspend fun fetchSubjectEpisode(episodeId: Long): Result<ComposeEpisode> = error("Unused")

    override suspend fun fetchSubjectEpisodes(
        subjectId: Long,
        @EpisodeType type: Int?,
        offset: Int,
        limit: Int,
    ): Result<List<ComposeEpisode>> = error("Unused")

    override suspend fun fetchSubjectAllEpisodes(
        subjectId: Long,
        @EpisodeType type: Int?,
    ): Result<List<ComposeEpisode>> = error("Unused")

    override suspend fun fetchSubjectEpisodeComments(episodeId: Long): Result<List<ComposeReply>> = error("Unused")

    override suspend fun fetchSubjectStats(id: Long): Result<ComposeSubjectStats> = error("Unused")

    override suspend fun fetchSubjectCharacter(
        subjectId: Long,
        type: Int?,
        offset: Int,
        limit: Int,
    ): Result<List<ComposeMonoDisplay>> = error("Unused")

    override suspend fun fetchSubjectPerson(
        subjectId: Long,
        position: Int?,
        offset: Int,
        limit: Int,
    ): Result<List<ComposeMonoDisplay>> = error("Unused")

    override suspend fun fetchSubjectRelated(subjectId: Long): Result<List<ComposeSubjectRelation>> = error("Unused")

    override suspend fun fetchSubjectList(
        param: ListSubjectParam,
        offset: Int,
        pageSize: Int,
    ): Result<List<ComposeSubjectRelation>> = error("Unused")

    override suspend fun fetchMyCollectionSnapshot(
        @SubjectType subjectType: Int,
        @CollectionType collectionType: Int,
        forceRefresh: Boolean,
    ): Result<ComposeCollectionSnapshot> = error("Unused")

    override suspend fun fetchUserCollectionSnapshot(
        username: String,
        @SubjectType subjectType: Int,
        @CollectionType collectionType: Int,
        forceRefresh: Boolean,
    ): Result<ComposeCollectionSnapshot> = error("Unused")

    override suspend fun invalidateCollectionSnapshot(
        username: String,
        @SubjectType subjectType: Int,
        @CollectionType collectionType: Int,
    ): Unit = error("Unused")

    override suspend fun removeItemFromCollectionSnapshots(
        username: String,
        subjectId: Long,
    ): Unit = error("Unused")

    override suspend fun fetchSearchSubjects(
        body: SubjectSearchBody,
        offset: Int,
        limit: Int,
    ): Result<ComposePage<ComposeSubjectRelation>> = error("Unused")

    override suspend fun fetchMySubjectTags(subjectId: Long): Result<List<ComposeTag>> = error("Unused")

    override suspend fun fetchSearchSubjectTags(query: String, @SubjectType type: Int): Result<List<ComposeTag>> = error("Unused")

    override suspend fun fetchBrowserSubjectTags(@SubjectType type: Int, page: Int): Result<List<ComposeTag>> = error("Unused")

    override suspend fun submitEpisodeCommentReaction(commentId: Long, value: String?): Result<Unit> = error("Unused")
}
