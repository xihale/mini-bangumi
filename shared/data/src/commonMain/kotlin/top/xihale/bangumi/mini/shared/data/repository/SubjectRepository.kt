package top.xihale.bangumi.mini.shared.data.repository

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

    /**
     * 获取当前登录用户的条目收藏快照（与排序无关，持久化缓存并支持 `since` 增量同步）。
     *
     * @param subjectType 条目类型，取值见 [SubjectType]。
     * @param collectionType 收藏状态，取值见 [CollectionType]。
     * @param forceRefresh 为 `true` 时忽略增量状态执行全量刷新。
     * @return 收藏快照结果 [ComposeCollectionSnapshot]。
     */
    suspend fun fetchMyCollectionSnapshot(
        @SubjectType subjectType: Int = SubjectType.UNKNOWN,
        @CollectionType collectionType: Int = CollectionType.UNKNOWN,
        forceRefresh: Boolean = false,
    ): Result<ComposeCollectionSnapshot>

    /**
     * 获取指定用户的条目收藏快照（与排序无关，持久化缓存以避免切换排序/筛选时重复拉取）。
     *
     * @param username 目标用户名。
     * @param subjectType 条目类型，取值见 [SubjectType]。
     * @param collectionType 收藏状态，取值见 [CollectionType]。
     * @param forceRefresh 为 `true` 时强制全量刷新。
     * @return 收藏快照结果 [ComposeCollectionSnapshot]。
     */
    suspend fun fetchUserCollectionSnapshot(
        username: String,
        @SubjectType subjectType: Int = SubjectType.UNKNOWN,
        @CollectionType collectionType: Int = CollectionType.UNKNOWN,
        forceRefresh: Boolean = false,
    ): Result<ComposeCollectionSnapshot>

    /**
     * 使指定用户（及可选类型/状态维度）的收藏快照缓存失效。
     *
     * @param username 目标用户名。
     * @param subjectType 条目类型；传 [SubjectType.UNKNOWN] 表示清理该用户全部类型快照。
     * @param collectionType 收藏状态；传 [CollectionType.UNKNOWN] 表示清理对应类型下全部状态快照。
     */
    suspend fun invalidateCollectionSnapshot(
        username: String,
        @SubjectType subjectType: Int = SubjectType.UNKNOWN,
        @CollectionType collectionType: Int = CollectionType.UNKNOWN,
    )

    /**
     * 从本地收藏快照缓存中乐观移除指定条目（用于取消收藏后即时生效，无需整库重拉）。
     *
     * @param username 目标用户名。
     * @param subjectId 被移除的条目 ID。
     */
    suspend fun removeItemFromCollectionSnapshots(
        username: String,
        subjectId: Long,
    )

    /**
     * 使用完整 [SubjectSearchBody] 条件执行条目搜索并返回含总数的分页结果。
     *
     * @param body 搜索请求体（支持 `keyword`、`sort`、`date`、`metaTags`、`tags`、`rank`、`rating`、`type`、`nsfw`）。
     * @param offset 起始偏移量。
     * @param limit 单页数量（最大 100）。
     * @return 分页条目结果 [ComposePage]。
     */
    suspend fun fetchSearchSubjects(
        body: SubjectSearchBody,
        offset: Int = 0,
        limit: Int = 20,
    ): Result<ComposePage<ComposeSubjectRelation>>

    suspend fun fetchMySubjectTags(subjectId: Long): Result<List<ComposeTag>>

    suspend fun fetchSearchSubjectTags(query: String, @SubjectType type: Int): Result<List<ComposeTag>>

    suspend fun fetchBrowserSubjectTags(@SubjectType type: Int, page: Int): Result<List<ComposeTag>>

    suspend fun submitEpisodeCommentReaction(commentId: Long, value: String?): Result<Unit>
}
