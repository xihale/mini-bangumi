package top.xihale.bangumi.mini.shared.data.repository

import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.EpisodeType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.ListSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.list.tag.ListTagParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeHomeSection
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoDisplay
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeParade
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeTag
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectStats
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectWebInfo
import top.xihale.bangumi.mini.shared.data.model.response.db.ComposeDoubanPhoto
import top.xihale.bangumi.mini.shared.data.model.response.db.ComposeDoubanSuggest
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController
import kotlinx.coroutines.flow.Flow

/**
 * [SubjectRepository]
 *
 * @author why
 * @since 2025/1/25
 */
interface SubjectRepository {

    fun fetchSubjectPager(param: ListSubjectParam): MemoryPagingController<ComposeSubjectRelation, Long>

    fun fetchSubjectCommentPager(subjectId: Long, @CollectionType collectionType: Int): MemoryPagingController<ComposeReply, Long>

    fun fetchSearchSuggestion(query: String): Flow<Result<ComposeDoubanSuggest>>

    fun fetchSubjectTagPager(param: ListTagParam): MemoryPagingController<ComposeTag, String>

    suspend fun fetchSubjectPreview(subject: ComposeSubject): Result<ComposeDoubanPhoto>

    suspend fun fetchCalendar(): Result<Map<String, List<ComposeHomeSection>>>

    suspend fun fetchTrends(@SubjectType type: Int, limit: Int): Result<List<ComposeHomeSection>>

    suspend fun fetchSubjectDetail(subjectId: Long): Result<ComposeSubject>

    suspend fun fetchSubjectDetailByWeb(subjectId: Long): Result<ComposeSubjectWebInfo>

    /**
     * 单次拉取条目 Web 详情页并同时解析详情信息与当前用户标签，避免重复抓取 HTML。
     *
     * @param subjectId 条目 ID。
     */
    suspend fun fetchSubjectWebInfoAndTags(subjectId: Long): Result<Pair<ComposeSubjectWebInfo, List<ComposeTag>>>

    suspend fun fetchSubjectParade(subjectId: Long): Result<ComposeParade>

    suspend fun fetchSubjectEpisode(episodeId: Long): Result<ComposeEpisode>

    suspend fun fetchSubjectEpisodes(
        subjectId: Long,
        @EpisodeType type: Int? = null,
        offset: Int = 0,
        limit: Int
    ): Result<List<ComposeEpisode>>

    suspend fun fetchSubjectAllEpisodes(
        subjectId: Long,
        @EpisodeType type: Int? = null,
    ): Result<List<ComposeEpisode>>

    suspend fun fetchSubjectEpisodeComments(episodeId: Long): Result<List<ComposeReply>>

    suspend fun fetchSubjectStats(id: Long): Result<ComposeSubjectStats>

    suspend fun fetchSubjectCharacter(
        subjectId: Long,
        type: Int? = null,
        offset: Int = 0,
        limit: Int = 20,
    ): Result<List<ComposeMonoDisplay>>


    suspend fun fetchSubjectPerson(
        subjectId: Long,
        position: Int? = null,
        offset: Int = 0,
        limit: Int = 20,
    ): Result<List<ComposeMonoDisplay>>

    suspend fun fetchSubjectRelated(subjectId: Long): Result<List<ComposeSubjectRelation>>

    suspend fun fetchSubjectList(param: ListSubjectParam, offset: Int, pageSize: Int): Result<List<ComposeSubjectRelation>>

    suspend fun fetchMySubjectTags(subjectId: Long): Result<List<ComposeTag>>

    suspend fun fetchSearchSubjectTags(query: String, @SubjectType type: Int): Result<List<ComposeTag>>

    suspend fun fetchBrowserSubjectTags(@SubjectType type: Int, page: Int): Result<List<ComposeTag>>

    suspend fun submitEpisodeCommentReaction(commentId: Long, value: String?): Result<Unit>
}
