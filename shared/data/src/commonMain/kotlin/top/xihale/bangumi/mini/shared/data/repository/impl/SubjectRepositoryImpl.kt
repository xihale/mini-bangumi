package top.xihale.bangumi.mini.shared.data.repository.impl

import androidx.paging.PagingConfig
import com.fleeksoft.ksoup.nodes.Document
import io.ktor.http.HttpStatusCode
import top.xihale.bangumi.mini.shared.core.exception.ApiHttpException
import top.xihale.bangumi.mini.shared.core.types.CollectionSortField
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.CollectionWebPath
import top.xihale.bangumi.mini.shared.core.types.CollectionWebSortType
import top.xihale.bangumi.mini.shared.core.types.EpisodeType
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.PersonType
import top.xihale.bangumi.mini.shared.core.types.SortDirection
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.SubjectWebPath
import top.xihale.bangumi.mini.shared.core.types.cache.CacheDefaults
import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CachePolicy
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.core.types.list.ListSubjectType
import top.xihale.bangumi.mini.shared.core.types.list.ListTagType
import top.xihale.bangumi.mini.shared.core.utils.debugLog
import top.xihale.bangumi.mini.shared.core.utils.runResult
import top.xihale.bangumi.mini.shared.core.utils.toApiPage
import top.xihale.bangumi.mini.shared.data.api.client.ApiClient
import top.xihale.bangumi.mini.shared.data.cache.CacheKey
import top.xihale.bangumi.mini.shared.data.cache.CacheOptions
import top.xihale.bangumi.mini.shared.data.cache.CacheResult
import top.xihale.bangumi.mini.shared.data.cache.MultiLevelCache
import top.xihale.bangumi.mini.shared.data.cache.SingleFlight
import top.xihale.bangumi.mini.shared.data.cache.getJson
import top.xihale.bangumi.mini.shared.data.cache.putJson
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.collection.CollectionFilterEngine
import top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionQuery
import top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionSnapshot
import top.xihale.bangumi.mini.shared.data.model.request.bgm.LikeCommentParam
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
import top.xihale.bangumi.mini.shared.data.model.response.bgm.loadAllData
import top.xihale.bangumi.mini.shared.data.model.response.bgm.normalizedRepliesAsync
import top.xihale.bangumi.mini.shared.data.model.response.bgm.transform
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRecommendation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectStats
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectWebInfo
import top.xihale.bangumi.mini.shared.data.model.response.db.ComposeDoubanPhoto
import top.xihale.bangumi.mini.shared.data.model.response.db.ComposeDoubanSuggest
import top.xihale.bangumi.mini.shared.data.model.response.db.ComposeDoubanSuggestCard
import top.xihale.bangumi.mini.shared.data.parser.bgm.SubjectParser
import top.xihale.bangumi.mini.shared.data.repository.DatabaseRepository
import top.xihale.bangumi.mini.shared.data.repository.SubjectRepository
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController
import top.xihale.bangumi.mini.shared.data.repository.datasource.createMemoryOffsetLimitPagingController
import top.xihale.bangumi.mini.shared.data.repository.datasource.createMemoryPageLimitPagingController
import top.xihale.bangumi.mini.shared.data.repository.datasource.createPagingConfig
import top.xihale.bangumi.mini.shared.data.repository.datasource.store.PagingCacheAdapter
import top.xihale.bangumi.mini.shared.data.repository.datasource.store.createMultiLevelPagingCacheAdapter
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlin.math.abs
import kotlin.time.Clock

/**
 * [SubjectRepositoryImpl]
 *
 * @author why
 * @since 2025/1/25
 */
class SubjectRepositoryImpl(
    private val client: ApiClient,
    private val pagingConfig: PagingConfig,
    private val subjectParser: SubjectParser,
    private val databaseRepository: DatabaseRepository,
    private val userManager: UserManager,
    private val multiLevelCache: MultiLevelCache,
    private val nowMillis: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    private val collectionPageFetcher: (suspend (
        isMyCollection: Boolean,
        username: String,
        subjectType: Int,
        collectionType: Int,
        since: Long?,
        offset: Int,
        limit: Int,
    ) -> Result<ComposePage<ComposeSubject>>)? = null,
    private val snapshotMerger: (
        existing: ComposeCollectionSnapshot,
        delta: List<ComposeSubject>,
        syncedAtMs: Long,
        serverTotal: Int?,
    ) -> ComposeCollectionSnapshot = CollectionFilterEngine::mergeSnapshot,
    private val collectionSorter: (
        items: List<ComposeSubject>,
        query: ComposeCollectionQuery,
    ) -> List<ComposeSubject> = CollectionFilterEngine::query,
    private val subjectRelationMapper: (ComposeSubject) -> ComposeSubjectRelation = {
        ComposeSubjectRelation(subject = it)
    },
    private val subjectWebDetailFetcher: (suspend (subjectId: Long) -> Result<Document>)? = null,
    private val mySubjectTagsCacheMaxEntries: Int = MAX_MY_SUBJECT_TAGS_CACHE_ENTRIES,
    private val subjectEpisodesPageFetcher: (suspend (
        subjectId: Long,
        type: Int?,
        offset: Int,
        limit: Int,
    ) -> ComposePage<ComposeEpisode>)? = null,
    private val subjectRecommendationsPageFetcher: (suspend (
        subjectId: Long,
        offset: Int,
        limit: Int,
    ) -> ComposePage<ComposeSubjectRecommendation>)? = null,
) : SubjectRepository {

    private val singleFlight = SingleFlight()
    private val paradeMissingMutex = Mutex()
    private val paradeMissingUntil = mutableMapOf<Long, Long>()
    private val mySubjectTagsMutex = Mutex()
    private val mySubjectTagsCache = LinkedHashMap<Long, List<ComposeTag>>()
    private var mySubjectTagsCacheEpoch: Long = 0L
    private var mySubjectTagsOwnerUsername: String = ""
    private val collectionSnapshotMutex = Mutex()
    private val collectionSnapshotCache = mutableMapOf<CollectionSnapshotCacheKey, ComposeCollectionSnapshot>()
    private val collectionSnapshotFreshness = mutableMapOf<CollectionSnapshotCacheKey, SnapshotFreshness>()
    private val sortedCollectionCache = LinkedHashMap<SortedCollectionCacheKey, List<ComposeSubject>>()
    private var sortedCollectionCacheEpoch: Long = 0L
    private var myCollectionFreshnessEpoch: Long = 0L

    private fun createMyCollectionCacheAdapter(
        param: ListSubjectParam,
        isOffsetBased: Boolean,
    ): PagingCacheAdapter<ComposeSubjectRelation>? {
        val username = param.collection.username
        val isMyCollection = param.type == ListSubjectType.USER_COLLECTION &&
            userManager.isLogin &&
            username.isNotBlank() &&
            userManager.userInfo.username == username
        if (!isMyCollection) return null

        return createMultiLevelPagingCacheAdapter(
            multiLevelCache = multiLevelCache,
            cacheKey = CacheKey.build(CacheNamespace.SUBJECT, "my_collection", param.uniqueKey),
            options = CacheOptions(
                namespace = CacheNamespace.SUBJECT,
                scope = CacheScope.USER,
                tags = setOf("my_collection", "collection:subject:$username"),
            ),
            isOffsetBased = isOffsetBased,
        )
    }

    override fun fetchSubjectPager(param: ListSubjectParam): MemoryPagingController<ComposeSubjectRelation, Long> {
        if (param.shouldUseSortedCollectionList()) {
            return createMemoryPageLimitPagingController(
                pagingConfig = createPagingConfig(WEB_COLLECTION_PAGE_SIZE),
                idSelector = { it.subject.id },
                cacheAdapter = createMyCollectionCacheAdapter(param, isOffsetBased = false),
                onLoadData = { page ->
                    fetchSortedUserCollections(param, page).getOrThrow()
                }
            )
        }
        if (param.type == ListSubjectType.SUBJECT_RECOMMENDATION) {
            val recPagingConfig = createPagingConfig(SUBJECT_RECOMMENDATION_PAGE_SIZE)
            return createMemoryOffsetLimitPagingController(
                pagingConfig = recPagingConfig,
                idSelector = { it.subject.id },
                onLoadData = { offset ->
                    fetchSubjectList(param, offset, recPagingConfig.pageSize).getOrThrow()
                }
            )
        }
        return createMemoryOffsetLimitPagingController(
            pagingConfig = pagingConfig,
            idSelector = { it.subject.id },
            cacheAdapter = createMyCollectionCacheAdapter(param, isOffsetBased = true),
            onLoadData = {
                fetchSubjectList(param, it, pagingConfig.pageSize).getOrThrow()
            }
        )
    }

    /**
     * 为条目吐槽列表创建 SWR 首屏缓存适配器，重进同一条目时立即渲染缓存并后台静默刷新。
     *
     * @param subjectId 条目 ID。
     * @param collectionType 收藏筛选类型。
     */
    private fun createSubjectCommentCacheAdapter(
        subjectId: Long,
        @CollectionType collectionType: Int,
    ): PagingCacheAdapter<ComposeReply> {
        return createMultiLevelPagingCacheAdapter(
            multiLevelCache = multiLevelCache,
            cacheKey = CacheKey.build(CacheNamespace.SUBJECT, "comments", "$subjectId:$collectionType"),
            options = CacheOptions(
                namespace = CacheNamespace.SUBJECT,
                scope = CacheScope.GLOBAL,
                ttlMs = COMMENT_CACHE_TTL_MS,
                tags = setOf("subject_comments:$subjectId"),
            ),
            maxCachedItems = pagingConfig.pageSize,
            debounceMs = COMMENT_REFRESH_DEBOUNCE_MS,
            isOffsetBased = true,
        )
    }

    override fun fetchSubjectCommentPager(subjectId: Long, collectionType: Int): MemoryPagingController<ComposeReply, Long> {
        return createMemoryOffsetLimitPagingController(
            idSelector = { it.id },
            pagingConfig = pagingConfig,
            cacheAdapter = createSubjectCommentCacheAdapter(subjectId, collectionType),
            onLoadData = {
                val rawReplies = client.requestNextBackgroundSubjectApi {
                    getSubjectComments(
                        subjectID = subjectId,
                        type = collectionType.takeIf { type -> type != CollectionType.UNKNOWN },
                        limit = pagingConfig.pageSize,
                        offset = it
                    ).result
                }.getOrThrow()
                rawReplies.normalizedRepliesAsync()
            }
        )
    }


    override fun fetchSubjectTagPager(param: ListTagParam): MemoryPagingController<ComposeTag, String> {
        return createMemoryPageLimitPagingController(
            pagingConfig = pagingConfig,
            idSelector = { it.name },
            onlyOnePage = param.type == ListTagType.SEARCH,
            onLoadData = {
                when (param.type) {
                    ListTagType.SEARCH -> fetchSearchSubjectTags(param.search.keyword, param.search.subjectType).getOrThrow()
                    ListTagType.BROWSER -> fetchBrowserSubjectTags(param.subjectType, it).getOrThrow()
                    else -> error("不支持的标签类型: ${param.type}")
                }
            }
        )
    }

    override suspend fun fetchSearchSubjectTags(
        query: String,
        type: Int,
    ): Result<List<ComposeTag>> = client.requestWebApi {
        with(subjectParser) {
            fetchSearchSubjectTags(type = SubjectWebPath.from(type), keyword = query)
                .fetchSearchSubjectTagsConverted()
        }
    }

    override suspend fun fetchBrowserSubjectTags(type: Int, page: Int): Result<List<ComposeTag>> = client.requestWebApi {
        with(subjectParser) {
            fetchBorwserSubjectTags(type = SubjectWebPath.from(type), page = page)
                .fetchSearchSubjectTagsConverted()
        }
    }


    override fun fetchSearchSuggestion(query: String): Flow<Result<ComposeDoubanSuggest>> {
        return flow {
            if (query.isBlank()) {
                emit(Result.success(ComposeDoubanSuggest.Empty))
            } else {
                emit(runResult { client.dbApi.queryDouBanSuggestion(query) })
            }
        }
    }

    override suspend fun fetchSubjectPreview(subject: ComposeSubject): Result<ComposeDoubanPhoto> =
        singleFlight.execute("subject_preview:${subject.id}") {
            runResult {
                withContext(Dispatchers.IO) {
                    val key = "DB6-${subject.id}"
                    var suggestCard = databaseRepository.get(key, ComposeDoubanSuggestCard.Empty, ComposeDoubanSuggestCard.serializer())

                    if (suggestCard == ComposeDoubanSuggestCard.Empty) {
                        val subjectYear = subject.airtime.year
                        val searchItems = coroutineScope {
                            awaitAll(
                                async { client.dbApi.queryDouBanSubjects(q = subject.nameCn) },
                                async { client.dbApi.queryDouBanSubjects(q = subject.name) },
                            ).flatMap { searchResponse ->
                                searchResponse.items.ifEmpty { searchResponse.subjects.items }
                            }.distinctBy { it.targetType to it.targetId }
                        }
                        val mediaCards = searchItems.filter { it.targetType == "tv" || it.targetType == "movie" }
                        val card = mediaCards.firstOrNull { it.target.year.toIntOrNull() == subjectYear }
                            ?: mediaCards.minByOrNull { abs((it.target.year.toIntOrNull() ?: Int.MAX_VALUE) - subjectYear) }

                        if (card != null) databaseRepository.put(key, card, ComposeDoubanSuggestCard.serializer())
                        suggestCard = card ?: ComposeDoubanSuggestCard.Empty
                    }

                    if (suggestCard == ComposeDoubanSuggestCard.Empty) {
                        ComposeDoubanPhoto.Empty
                    } else {
                        client.dbApi
                            .queryDouBanPhotoList(suggestCard.targetId, suggestCard.targetType)
                            .copy(doubanMediaId = suggestCard.targetId, doubanMediaType = suggestCard.targetType)
                    }
                }
            }
        }

    override suspend fun fetchCalendar(): Result<Map<String, List<ComposeHomeSection>>> = client.requestNextSubjectApi {
        getCalendar()
    }

    override suspend fun fetchTrends(
        type: Int,
        limit: Int,
    ): Result<List<ComposeHomeSection>> = client.requestNextBackgroundSubjectApi {
        getTrends(type = type, limit = limit).result
    }

    override suspend fun fetchSubjectEpisode(episodeId: Long): Result<ComposeEpisode> =
        singleFlight.execute("subject_episode:$episodeId") {
            client.requestNextEpisodeApi {
                getEpisode(episodeId).normalized()
            }
        }

    override suspend fun fetchSubjectAllEpisodes(subjectId: Long, @EpisodeType type: Int?): Result<List<ComposeEpisode>> =
        singleFlight.execute("subject_all_episodes:$subjectId:$type") {
            runResult {
                loadAllData(1000) { offset, limit ->
                    fetchSubjectEpisodesPage(
                        subjectId = subjectId,
                        type = type,
                        offset = offset,
                        limit = limit,
                    )
                }
            }.onFailure { debugLog { it } }
        }

    private suspend fun fetchSubjectEpisodesPage(
        subjectId: Long,
        @EpisodeType type: Int?,
        offset: Int,
        limit: Int,
    ): ComposePage<ComposeEpisode> {
        subjectEpisodesPageFetcher?.let { fetcher ->
            return fetcher(subjectId, type, offset, limit)
        }
        return client.nextSubjectApi.getSubjectEpisodes(
            subjectID = subjectId,
            type = type,
            offset = offset,
            limit = limit,
        )
    }

    override suspend fun fetchSubjectEpisodeComments(episodeId: Long): Result<List<ComposeReply>> =
        singleFlight.execute("subject_episode_comments:$episodeId") {
            client.requestNextEpisodeApi {
                getEpisodeComments(episodeId).normalizedRepliesAsync()
            }
        }


    override suspend fun fetchSubjectStats(id: Long): Result<ComposeSubjectStats> =
        singleFlight.execute("subject_stats:$id") {
            client.requestWebApi {
                with(subjectParser) {
                    fetchSubjectStats(subjectId = id)
                        .fetchSubjectStatsConverted()
                }
            }
        }

    override suspend fun fetchSubjectDetail(subjectId: Long): Result<ComposeSubject> =
        singleFlight.execute("subject_detail:$subjectId") {
            client.requestNextSubjectApi {
                getSubject(subjectId).normalized()
            }
        }

    override suspend fun fetchSubjectWebInfoAndTags(
        subjectId: Long,
    ): Result<Pair<ComposeSubjectWebInfo, List<ComposeTag>>> =
        singleFlight.execute("subject_web_info_tags:$subjectId") {
            val (ownerAtStart, epochAtStart) = mySubjectTagsMutex.withLock {
                syncMySubjectTagsOwnerLocked() to mySubjectTagsCacheEpoch
            }
            fetchSubjectWebDocument(subjectId).mapCatching { document ->
                with(subjectParser) {
                    document.fetchSubjectDetailConverted() to document.fetchMySubjectTagsCovConverted()
                }
            }.onSuccess { (_, myTags) ->
                if (ownerAtStart.isNotBlank()) {
                    mySubjectTagsMutex.withLock {
                        val currentOwner = syncMySubjectTagsOwnerLocked()
                        if (currentOwner == ownerAtStart && mySubjectTagsCacheEpoch == epochAtStart) {
                            putMySubjectTagsCacheLocked(subjectId, myTags)
                        }
                    }
                }
            }
        }

    override suspend fun fetchSubjectCharacter(subjectId: Long, type: Int?, offset: Int, limit: Int) =
        singleFlight.execute("subject_characters:$subjectId:$type:$offset:$limit") {
            client.requestNextSubjectApi {
                getSubjectCharacters(subjectID = subjectId, type = null, limit = limit).result.map {
                    ComposeMonoDisplay(type = MonoType.CHARACTER, info = it)
                }
            }
        }

    override suspend fun fetchMySubjectTags(subjectId: Long): Result<List<ComposeTag>> {
        val cached = mySubjectTagsMutex.withLock {
            val currentOwner = syncMySubjectTagsOwnerLocked()
            if (currentOwner.isBlank()) {
                null
            } else {
                mySubjectTagsCache.remove(subjectId)?.also { mySubjectTagsCache[subjectId] = it }
            }
        }
        if (cached != null) {
            return Result.success(cached)
        }

        return singleFlight.execute("my_subject_tags:$subjectId") {
            val (recheckHit, ownerAtStart, epochAtStart) = mySubjectTagsMutex.withLock {
                val currentOwner = syncMySubjectTagsOwnerLocked()
                val hit = if (currentOwner.isBlank()) {
                    null
                } else {
                    mySubjectTagsCache.remove(subjectId)?.also { mySubjectTagsCache[subjectId] = it }
                }
                Triple(hit, currentOwner, mySubjectTagsCacheEpoch)
            }
            if (recheckHit != null) {
                return@execute Result.success(recheckHit)
            }

            fetchSubjectWebDocument(subjectId).mapCatching { document ->
                with(subjectParser) {
                    document.fetchMySubjectTagsCovConverted()
                }
            }.onSuccess { tags ->
                if (ownerAtStart.isNotBlank()) {
                    mySubjectTagsMutex.withLock {
                        val currentOwner = syncMySubjectTagsOwnerLocked()
                        if (currentOwner == ownerAtStart && mySubjectTagsCacheEpoch == epochAtStart) {
                            putMySubjectTagsCacheLocked(subjectId, tags)
                        }
                    }
                }
            }
        }
    }

    override suspend fun invalidateMySubjectTags(subjectId: Long?) {
        mySubjectTagsMutex.withLock {
            mySubjectTagsCacheEpoch += 1L
            if (subjectId == null) {
                mySubjectTagsCache.clear()
            } else {
                mySubjectTagsCache.remove(subjectId)
            }
        }
    }

    /**
     * 拉取条目 Web 详情页文档，支持在单元测试中注入假抓取器。
     *
     * @param subjectId 条目 ID。
     */
    private suspend fun fetchSubjectWebDocument(subjectId: Long): Result<Document> {
        val customFetcher = subjectWebDetailFetcher
        if (customFetcher != null) {
            return customFetcher(subjectId)
        }
        return client.requestWebScrapeApi {
            fetchSubjectDetail(subjectId)
        }
    }

    /**
     * 同步当前登录用户与个人标签缓存归属，退出登录或切换账号时立即清空缓存并递增代际号（调用方需持有 [mySubjectTagsMutex]）。
     */
    private fun syncMySubjectTagsOwnerLocked(): String {
        val currentOwner = if (userManager.isLogin) userManager.userInfo.username else ""
        if (currentOwner != mySubjectTagsOwnerUsername) {
            mySubjectTagsCache.clear()
            mySubjectTagsCacheEpoch += 1L
            mySubjectTagsOwnerUsername = currentOwner
        }
        return currentOwner
    }

    /**
     * 写入有界 LRU 个人标签缓存表（调用方需持有 [mySubjectTagsMutex]）。
     *
     * @param subjectId 条目 ID。
     * @param tags 个人标签列表。
     */
    private fun putMySubjectTagsCacheLocked(subjectId: Long, tags: List<ComposeTag>) {
        mySubjectTagsCache.remove(subjectId)
        val capacity = mySubjectTagsCacheMaxEntries.coerceAtLeast(1)
        while (mySubjectTagsCache.size >= capacity) {
            val oldestKey = mySubjectTagsCache.keys.firstOrNull() ?: break
            mySubjectTagsCache.remove(oldestKey)
        }
        mySubjectTagsCache[subjectId] = tags
    }

    override suspend fun fetchSubjectRelated(subjectId: Long): Result<List<ComposeSubjectRelation>> =
        singleFlight.execute("subject_related:$subjectId") {
            client.requestNextSubjectApi {
                getSubjectRelations(subjectID = subjectId).result.map {
                    it.copy(subject = it.subject.normalized())
                }
            }
        }

    override suspend fun fetchSubjectRecommendations(
        subjectId: Long,
        offset: Int,
        limit: Int,
    ): Result<List<ComposeSubjectRecommendation>> {
        val resolvedOffset = offset.coerceAtLeast(0)
        val resolvedLimit = limit.coerceIn(1, SUBJECT_RECOMMENDATION_PAGE_SIZE)
        return singleFlight.execute("subject_recommendations:$subjectId:$resolvedOffset:$resolvedLimit") {
            val customFetcher = subjectRecommendationsPageFetcher
            if (customFetcher != null) {
                runResult {
                    customFetcher(subjectId, resolvedOffset, resolvedLimit).result.map {
                        it.copy(subject = it.subject.normalized())
                    }
                }
            } else {
                client.requestNextSubjectApi {
                    getSubjectRecs(
                        subjectID = subjectId,
                        limit = resolvedLimit,
                        offset = resolvedOffset,
                    ).result.map {
                        it.copy(subject = it.subject.normalized())
                    }
                }
            }
        }
    }

    override suspend fun fetchSubjectList(param: ListSubjectParam, offset: Int, pageSize: Int) =
        when (param.type) {
            ListSubjectType.PERSON_WORK -> client.requestNextPersonApi {
                getPersonWorks(
                    personID = param.personWork.personId,
                    subjectType = param.personWork.subjectType.takeIf { it != SubjectType.UNKNOWN },
                    position = param.personWork.position.takeIf { it != PersonType.UNKNOWN },
                    offset = offset,
                    limit = pagingConfig.pageSize
                ).result
            }

            ListSubjectType.SUBJECT_RELATED -> client.requestNextSubjectApi {
                getSubjectRelations(
                    subjectID = param.related.subjectId,
                    offset = offset,
                    limit = pagingConfig.pageSize
                ).result
            }

            ListSubjectType.SUBJECT_RECOMMENDATION -> {
                fetchSubjectRecommendations(
                    subjectId = param.related.subjectId,
                    offset = offset,
                    limit = pageSize,
                ).map { recommendations ->
                    recommendations.map { rec ->
                        ComposeSubjectRelation(
                            subject = rec.subject,
                            order = rec.count,
                        )
                    }
                }
            }

            ListSubjectType.SEARCH -> {
                fetchSearchSubjects(
                    body = param.search,
                    offset = offset,
                    limit = pagingConfig.pageSize,
                ).map { it.result }
            }

            ListSubjectType.BROWSER -> {
                // 浏览 API 在启用标签/元标签/排名/评分范围时路由至搜索接口，保留全部过滤条件
                if (param.browser.requiresSearchApi()) {
                    fetchSearchSubjects(
                        body = param.browser.toSearchBody(),
                        offset = offset,
                        limit = pagingConfig.pageSize,
                    ).map { it.result }
                } else {
                    client.requestNextSubjectApi {
                        getSubjects(
                            type = param.browser.subjectType,
                            cat = param.browser.cat,
                            series = param.browser.series,
                            sort = param.browser.sort,
                            year = param.browser.year,
                            tags = param.browser.tags,
                            tagsCat = param.browser.tagsCat,
                            month = param.browser.month,
                            page = offset.toApiPage(pageSize),
                        ).result.map {
                            ComposeSubjectRelation(subject = it.normalized())
                        }
                    }
                }
            }

            ListSubjectType.USER_COLLECTION -> {
                if (param.shouldUseSortedCollectionList()) {
                    fetchSortedUserCollections(
                        param = param,
                        page = offset.toApiPage(WEB_COLLECTION_PAGE_SIZE),
                    )
                } else if (userManager.isLogin && userManager.userInfo.username == param.collection.username) {
                    client.requestNextCollectionApi {
                        getMySubjectCollections(
                            subjectType = param.collection.subjectType,
                            type = param.collection.collectionType,
                            offset = offset,
                            limit = pagingConfig.pageSize
                        ).result.map { ComposeSubjectRelation(subject = it.normalized()) }
                    }
                } else {
                    client.requestNextUserApi {
                        getUserSubjectCollections(
                            username = param.collection.username,
                            subjectType = param.collection.subjectType,
                            type = param.collection.collectionType,
                            offset = offset,
                            limit = pagingConfig.pageSize
                        ).result.map { ComposeSubjectRelation(subject = it.normalized()) }
                    }
                }
            }

            else -> error("不支持的列表类型: ${param.type}")
        }

    override suspend fun fetchSubjectParade(subjectId: Long): Result<ComposeParade> {
        val now = Clock.System.now().toEpochMilliseconds()
        val cacheKey = "$PARADE_MISSING_CACHE_KEY_PREFIX$subjectId"
        val isMemoryNegativeCached = paradeMissingMutex.withLock {
            val memExpireAt = paradeMissingUntil[subjectId]
            if (memExpireAt != null) {
                if (now < memExpireAt) return@withLock true
                paradeMissingUntil.remove(subjectId)
            }
            false
        }
        if (isMemoryNegativeCached) {
            return Result.success(ComposeParade.Empty)
        }
        val diskExpireAt = databaseRepository.getLong(cacheKey, 0L)
        if (diskExpireAt > now) {
            paradeMissingMutex.withLock {
                putParadeMissingMemoryLocked(subjectId, diskExpireAt)
            }
            return Result.success(ComposeParade.Empty)
        }
        return singleFlight.execute("subject_parade:$subjectId") {
            client.requestChoreApi {
                try {
                    fetchSubjectParade(subjectId)
                } catch (e: ApiHttpException) {
                    if (e.code == HttpStatusCode.NotFound.value) {
                        val expireAt = Clock.System.now().toEpochMilliseconds() + PARADE_MISSING_CACHE_TTL_MS
                        paradeMissingMutex.withLock {
                            putParadeMissingMemoryLocked(subjectId, expireAt)
                        }
                        databaseRepository.put(cacheKey, expireAt)
                        ComposeParade.Empty
                    } else {
                        throw e
                    }
                }
            }
        }
    }

    /**
     * 写入巡礼 404 负缓存到有界内存表（调用方需持有 [paradeMissingMutex]）。
     *
     * @param subjectId 条目 ID。
     * @param expireAt 过期时间戳（Unix 毫秒）。
     */
    private fun putParadeMissingMemoryLocked(subjectId: Long, expireAt: Long) {
        if (paradeMissingUntil.size >= MAX_PARADE_MISSING_MEMORY_ENTRIES && subjectId !in paradeMissingUntil) {
            val oldestKey = paradeMissingUntil.keys.firstOrNull()
            if (oldestKey != null) paradeMissingUntil.remove(oldestKey)
        }
        paradeMissingUntil[subjectId] = expireAt
    }

    override suspend fun submitEpisodeCommentReaction(commentId: Long, value: String?): Result<Unit> = client.requestNextEpisodeApi {
        if (value.isNullOrBlank()) {
            unlikeEpisodeComment(commentID = commentId)
        } else {
            likeEpisodeComment(commentId, LikeCommentParam(value.toInt()))
        }
    }

    /**
     * 判断当前列表请求是否需要走排序后的用户收藏逻辑
     */
    private fun ListSubjectParam.shouldUseSortedCollectionList(): Boolean {
        return type == ListSubjectType.USER_COLLECTION &&
            collection.collectionSort != CollectionWebSortType.COLLECT_TIME
    }

    override suspend fun fetchMyCollectionSnapshot(
        @SubjectType subjectType: Int,
        @CollectionType collectionType: Int,
        forceRefresh: Boolean,
    ): Result<ComposeCollectionSnapshot> {
        val username = userManager.userInfo.username
        if (!userManager.isLogin || username.isBlank()) {
            return Result.failure(IllegalStateException("用户未登录，无法读取个人收藏快照"))
        }
        return fetchUserCollectionSnapshot(
            username = username,
            subjectType = subjectType,
            collectionType = collectionType,
            forceRefresh = forceRefresh,
        )
    }

    override suspend fun fetchUserCollectionSnapshot(
        username: String,
        @SubjectType subjectType: Int,
        @CollectionType collectionType: Int,
        forceRefresh: Boolean,
    ): Result<ComposeCollectionSnapshot> {
        val isMyCollection = isCurrentUser(username)
        val snapshotKey = CollectionSnapshotCacheKey(
            username = username,
            subjectType = subjectType,
            collectionType = collectionType,
        )
        return singleFlight.execute(
            "collection_snapshot:${snapshotKey.storageKey}:$forceRefresh"
        ) {
            val existingResult = if (forceRefresh) null else readCollectionSnapshot(snapshotKey, isMyCollection)
            val existing = existingResult?.data
            if (existing != null && !existing.isPartial) {
                if (!isMyCollection) {
                    return@execute Result.success(existing)
                }
                val now = nowMillis()
                if (isMyCollectionSnapshotFresh(snapshotKey, existingResult, now)) {
                    return@execute Result.success(existing)
                }
                val since = CollectionFilterEngine.toSinceUnixSeconds(existing.lastSyncedAtMs)
                if (since != null) {
                    val syncEpoch = captureMyCollectionFreshnessEpoch()
                    val syncedAtMs = nowMillis()
                    val deltaResult = fetchAllCollectionPages(
                        isMyCollection = true,
                        username = username,
                        subjectType = subjectType,
                        collectionType = collectionType,
                        since = since,
                    )
                    val delta = deltaResult.getOrElse {
                        // 离线或增量接口失败时优雅降级返回本地已持久化快照
                        return@execute Result.success(existing)
                    }
                    if (delta.items.isEmpty()) {
                        markMyCollectionSnapshotVerified(snapshotKey, syncedAtMs, syncEpoch)
                        return@execute Result.success(existing)
                    }
                    val merged = snapshotMerger(
                        existing,
                        delta.items,
                        syncedAtMs,
                        null,
                    )
                    writeCollectionSnapshot(snapshotKey, merged, isMyCollection, syncedAtMs, syncEpoch)
                    return@execute Result.success(merged)
                }
            }

            // 首次同步或强制全量刷新
            val syncEpoch = captureMyCollectionFreshnessEpoch()
            val syncedAtMs = nowMillis()
            val fullResult = fetchAllCollectionPages(
                isMyCollection = isMyCollection,
                username = username,
                subjectType = subjectType,
                collectionType = collectionType,
                since = null,
                abortWhenTotalExceeds = MAX_LOCAL_SORT_COUNT,
            )
            val fetched = fullResult.getOrElse { error ->
                if (!forceRefresh && existing != null) {
                    return@execute Result.success(existing)
                }
                return@execute Result.failure(error)
            }
            val snapshot = ComposeCollectionSnapshot(
                username = username,
                subjectType = subjectType,
                collectionType = collectionType,
                items = fetched.items.toImmutableList(),
                totalCount = fetched.total,
                lastSyncedAtMs = syncedAtMs,
                isPartial = fetched.isPartial,
            )
            if (!snapshot.isPartial || forceRefresh || existing == null) {
                writeCollectionSnapshot(snapshotKey, snapshot, isMyCollection, syncedAtMs, syncEpoch)
            }
            Result.success(snapshot)
        }
    }

    /**
     * 标记当前登录用户的所有收藏快照进入陈旧状态，使下次读取绕过 5 分钟新鲜窗口并触发增量同步。
     */
    internal suspend fun markMyCollectionSnapshotsStale() {
        collectionSnapshotMutex.withLock {
            myCollectionFreshnessEpoch += 1L
            collectionSnapshotFreshness.clear()
        }
        invalidateMySubjectTags()
    }

    /**
     * 清理内存中的收藏快照与新鲜度状态，用于退出登录或切换账号时的用户作用域清理。
     */
    internal suspend fun clearUserCollectionSnapshotCache() {
        collectionSnapshotMutex.withLock {
            collectionSnapshotCache.clear()
            collectionSnapshotFreshness.clear()
            sortedCollectionCache.clear()
            sortedCollectionCacheEpoch += 1L
            myCollectionFreshnessEpoch += 1L
        }
        invalidateMySubjectTags()
    }

    override suspend fun removeItemFromCollectionSnapshots(
        username: String,
        subjectId: Long,
    ) {
        if (isCurrentUser(username)) {
            invalidateMySubjectTags(subjectId)
        }
        val isMyCollection = isCurrentUser(username)
        val affected = collectionSnapshotMutex.withLock {
            collectionSnapshotCache.entries
                .filter { it.key.username == username }
                .mapNotNull { (key, snapshot) ->
                    val updated = CollectionFilterEngine.removeItem(snapshot, subjectId)
                    if (updated !== snapshot) {
                        collectionSnapshotCache[key] = updated
                        invalidateSortedCollectionCacheLocked { it.snapshotKey == key }
                        key to updated
                    } else {
                        null
                    }
                }
        }
        affected.forEach { (key, updated) ->
            multiLevelCache.putJson(
                key = collectionSnapshotCacheKey(key),
                value = updated,
                options = collectionSnapshotCacheOptions(key.username, isMyCollection),
            )
        }
        // 清理可能仅存在磁盘而尚未加载进内存的同用户快照，避免残留已取消收藏的条目
        if (affected.isEmpty()) {
            multiLevelCache.invalidateTag(collectionSnapshotTag(username))
        }
    }

    override suspend fun fetchSearchSubjects(
        body: SubjectSearchBody,
        offset: Int,
        limit: Int,
    ): Result<ComposePage<ComposeSubjectRelation>> = client.requestNextSearchApi {
        searchSubjects(
            body = body,
            offset = offset,
            limit = limit,
        ).transform { ComposeSubjectRelation(subject = it.normalized()) }
    }

    /**
     * 拉取排序后的用户条目收藏。
     *
     * 复用与排序无关的持久化收藏快照 [ComposeCollectionSnapshot]，切换排序方式或筛选条件时不再重复拉取网络；
     * 若收藏总数超过上限 [MAX_LOCAL_SORT_COUNT]，则回退到 Web 端分页接口避免请求过多。
     *
     * @param param 条目列表请求参数
     * @param page 页码（从 1 开始）
     */
    private suspend fun fetchSortedUserCollections(
        param: ListSubjectParam,
        page: Int,
    ): Result<List<ComposeSubjectRelation>> {
        val snapshot = fetchUserCollectionSnapshot(
            username = param.collection.username,
            subjectType = param.collection.subjectType,
            collectionType = param.collection.collectionType,
            forceRefresh = false,
        ).getOrElse { return Result.failure(it) }

        if (snapshot.isPartial || snapshot.totalCount > MAX_LOCAL_SORT_COUNT) {
            return fetchUserCollectionByWeb(param, page)
        }

        val sortField = CollectionSortField.fromWebSort(param.collection.collectionSort)
        val sortDirection = if (sortField == CollectionSortField.TITLE) {
            SortDirection.ASC
        } else {
            SortDirection.DESC
        }
        val snapshotKey = CollectionSnapshotCacheKey(
            username = param.collection.username,
            subjectType = param.collection.subjectType,
            collectionType = param.collection.collectionType,
        )
        val sortedCacheKey = SortedCollectionCacheKey(
            snapshotKey = snapshotKey,
            lastSyncedAtMs = snapshot.lastSyncedAtMs,
            sortField = sortField,
            sortDirection = sortDirection,
        )

        val (cachedSorted, observedEpoch) = collectionSnapshotMutex.withLock {
            val hit = sortedCollectionCache.remove(sortedCacheKey)
            if (hit != null) {
                sortedCollectionCache[sortedCacheKey] = hit
            }
            hit to sortedCollectionCacheEpoch
        }

        val sortedSubjects = cachedSorted ?: run {
            val computed = withContext(Dispatchers.Default) {
                collectionSorter(
                    snapshot.items,
                    ComposeCollectionQuery(
                        sortField = sortField,
                        sortDirection = sortDirection,
                    ),
                )
            }
            collectionSnapshotMutex.withLock {
                if (sortedCollectionCacheEpoch == observedEpoch) {
                    putSortedCollectionCacheLocked(sortedCacheKey, computed)
                }
            }
            computed
        }

        val pageSlice = sortedSubjects.slicePage(page, WEB_COLLECTION_PAGE_SIZE)
        return Result.success(pageSlice.map(subjectRelationMapper))
    }

    private suspend fun fetchAllCollectionPages(
        isMyCollection: Boolean,
        username: String,
        @SubjectType subjectType: Int,
        @CollectionType collectionType: Int,
        since: Long?,
        abortWhenTotalExceeds: Int? = null,
    ): Result<FetchedCollectionResult> {
        val firstPage = fetchUserCollectionPageByNext(
            isMyCollection = isMyCollection,
            username = username,
            subjectType = subjectType,
            collectionType = collectionType,
            since = since,
            offset = 0,
            limit = NEXT_MAX_PAGE_SIZE,
        ).getOrElse { return Result.failure(it) }

        if (abortWhenTotalExceeds != null && firstPage.total > abortWhenTotalExceeds) {
            return Result.success(
                FetchedCollectionResult(
                    items = firstPage.result.map { it.normalizedForSnapshot() },
                    total = firstPage.total,
                    isPartial = true,
                )
            )
        }

        val allSubjects = if (firstPage.result.size >= firstPage.total || firstPage.result.isEmpty()) {
            firstPage.result
        } else {
            val offsets = generateSequence(NEXT_MAX_PAGE_SIZE) { it + NEXT_MAX_PAGE_SIZE }
                .takeWhile { it < firstPage.total }
                .toList()
            val semaphore = Semaphore(MAX_CONCURRENT_COLLECTION_PAGE_PREFETCH)
            val restResult = runResult {
                coroutineScope {
                    offsets.map { nextOffset ->
                        async {
                            semaphore.withPermit {
                                fetchUserCollectionPageByNext(
                                    isMyCollection = isMyCollection,
                                    username = username,
                                    subjectType = subjectType,
                                    collectionType = collectionType,
                                    since = since,
                                    offset = nextOffset,
                                    limit = NEXT_MAX_PAGE_SIZE,
                                ).getOrThrow().result
                            }
                        }
                    }.awaitAll().flatten()
                }
            }.getOrElse { return Result.failure(it) }
            firstPage.result + restResult
        }

        return Result.success(
            FetchedCollectionResult(
                items = allSubjects.map { it.normalizedForSnapshot() },
                total = firstPage.total.coerceAtLeast(allSubjects.size),
                isPartial = false,
            )
        )
    }

    /**
     * 通过 Next API 拉取单页用户条目收藏。
     *
     * @param isMyCollection 是否为当前登录用户自身收藏。
     * @param username 目标用户名。
     * @param subjectType 条目类型，取值见 [SubjectType]。
     * @param collectionType 收藏状态，取值见 [CollectionType]。
     * @param since 增量同步起始时间戳（Unix 秒），仅对当前用户接口生效。
     * @param offset 偏移量。
     * @param limit 每页数量（最大 100）。
     */
    private suspend fun fetchUserCollectionPageByNext(
        isMyCollection: Boolean,
        username: String,
        @SubjectType subjectType: Int,
        @CollectionType collectionType: Int,
        since: Long?,
        offset: Int,
        limit: Int,
    ): Result<ComposePage<ComposeSubject>> {
        collectionPageFetcher?.let { fetcher ->
            return fetcher(
                isMyCollection,
                username,
                subjectType,
                collectionType,
                since,
                offset,
                limit,
            )
        }
        val querySubjectType = subjectType.takeIf { it != SubjectType.UNKNOWN }
        val queryCollectionType = collectionType.takeIf { it != CollectionType.UNKNOWN }
        return if (isMyCollection) {
            client.requestNextBackgroundCollectionApi {
                getMySubjectCollections(
                    subjectType = querySubjectType,
                    type = queryCollectionType,
                    since = since,
                    offset = offset,
                    limit = limit,
                )
            }
        } else {
            client.requestNextBackgroundUserApi {
                getUserSubjectCollections(
                    username = username,
                    subjectType = querySubjectType,
                    type = queryCollectionType,
                    offset = offset,
                    limit = limit,
                )
            }
        }
    }

    private suspend fun readCollectionSnapshot(
        key: CollectionSnapshotCacheKey,
        isMyCollection: Boolean,
    ): CacheResult<ComposeCollectionSnapshot>? {
        val persisted = multiLevelCache.getJson<ComposeCollectionSnapshot>(
            key = collectionSnapshotCacheKey(key),
            options = collectionSnapshotCacheOptions(key.username, isMyCollection),
        )
        if (persisted == null) {
            collectionSnapshotMutex.withLock {
                collectionSnapshotCache.remove(key)
                collectionSnapshotFreshness.remove(key)
                invalidateSortedCollectionCacheLocked { it.snapshotKey == key }
            }
            return null
        }
        collectionSnapshotMutex.withLock {
            collectionSnapshotCache[key] = persisted.data
        }
        return persisted
    }

    private suspend fun writeCollectionSnapshot(
        key: CollectionSnapshotCacheKey,
        snapshot: ComposeCollectionSnapshot,
        isMyCollection: Boolean,
        verifiedAtMs: Long,
        freshnessEpoch: Long,
    ) {
        collectionSnapshotMutex.withLock {
            collectionSnapshotCache[key] = snapshot
            invalidateSortedCollectionCacheLocked { it.snapshotKey == key }
            if (isMyCollection && !snapshot.isPartial) {
                collectionSnapshotFreshness[key] = SnapshotFreshness(
                    verifiedAtMs = verifiedAtMs,
                    epoch = freshnessEpoch,
                )
            }
        }
        multiLevelCache.putJson(
            key = collectionSnapshotCacheKey(key),
            value = snapshot,
            options = collectionSnapshotCacheOptions(key.username, isMyCollection),
        )
    }

    /**
     * 写入有界 LRU 排序结果缓存（调用方需持有 [collectionSnapshotMutex]）。
     *
     * @param key 排序缓存键（包含快照维度、同步时间戳与排序规则）。
     * @param sorted 已排序的条目列表。
     */
    private fun putSortedCollectionCacheLocked(
        key: SortedCollectionCacheKey,
        sorted: List<ComposeSubject>,
    ) {
        sortedCollectionCache.remove(key)
        while (sortedCollectionCache.size >= MAX_SORTED_COLLECTION_CACHE_ENTRIES) {
            val oldestKey = sortedCollectionCache.keys.firstOrNull() ?: break
            sortedCollectionCache.remove(oldestKey)
        }
        sortedCollectionCache[key] = sorted
    }

    /**
     * 按条件清理排序结果缓存并递增版本号，防止并发排序回写陈旧结果（调用方需持有 [collectionSnapshotMutex]）。
     *
     * @param predicate 匹配待失效缓存键的谓词。
     */
    private fun invalidateSortedCollectionCacheLocked(
        predicate: (SortedCollectionCacheKey) -> Boolean,
    ) {
        sortedCollectionCache.keys.removeAll(predicate)
        sortedCollectionCacheEpoch += 1L
    }

    private suspend fun captureMyCollectionFreshnessEpoch(): Long =
        collectionSnapshotMutex.withLock { myCollectionFreshnessEpoch }

    private suspend fun markMyCollectionSnapshotVerified(
        key: CollectionSnapshotCacheKey,
        verifiedAtMs: Long,
        freshnessEpoch: Long,
    ) {
        collectionSnapshotMutex.withLock {
            collectionSnapshotFreshness[key] = SnapshotFreshness(
                verifiedAtMs = verifiedAtMs,
                epoch = freshnessEpoch,
            )
        }
    }

    private suspend fun isMyCollectionSnapshotFresh(
        key: CollectionSnapshotCacheKey,
        cached: CacheResult<ComposeCollectionSnapshot>,
        now: Long,
    ): Boolean = collectionSnapshotMutex.withLock {
        val freshness = collectionSnapshotFreshness[key]
        if (freshness != null) {
            return@withLock freshness.epoch == myCollectionFreshnessEpoch &&
                isWithinFreshnessWindow(freshness.verifiedAtMs, now)
        }
        myCollectionFreshnessEpoch == 0L &&
            !cached.isStale &&
            isWithinFreshnessWindow(cached.data.lastSyncedAtMs, now)
    }

    private fun isWithinFreshnessWindow(verifiedAtMs: Long, now: Long): Boolean =
        verifiedAtMs > 0L && now >= verifiedAtMs && (now - verifiedAtMs) < COLLECTION_SNAPSHOT_STALE_TTL_MS

    private fun isCurrentUser(username: String): Boolean =
        userManager.isLogin && username.isNotBlank() && userManager.userInfo.username == username

    private fun collectionSnapshotCacheKey(key: CollectionSnapshotCacheKey): String =
        CacheKey.build(CacheNamespace.SUBJECT, "collection_snapshot", key.storageKey)

    private fun collectionSnapshotTag(username: String): String =
        "collection_snapshot:$username"

    private fun collectionSnapshotCacheOptions(
        username: String,
        isMyCollection: Boolean,
    ): CacheOptions = CacheOptions(
        policy = CachePolicy.CACHE_FIRST,
        scope = if (isMyCollection) CacheScope.USER else CacheScope.GLOBAL,
        namespace = CacheNamespace.SUBJECT,
        ttlMs = COLLECTION_SNAPSHOT_CACHE_TTL_MS,
        staleTtlMs = COLLECTION_SNAPSHOT_STALE_TTL_MS,
        schemaVersion = CacheDefaults.DEFAULT_SCHEMA_VERSION,
        tags = setOf("collection_snapshot", collectionSnapshotTag(username), "collection:subject:$username"),
    )

    private fun <T> List<T>.slicePage(page: Int, pageSize: Int): List<T> {
        val from = ((page - 1) * pageSize).coerceAtLeast(0)
        if (from >= size) return emptyList()
        val to = (from + pageSize).coerceAtMost(size)
        return subList(from, to)
    }

    /**
     * 通过 Web 端接口分页拉取用户条目收藏（支持按评分、发售日、名称排序）
     *
     * @param param 条目列表请求参数
     * @param page 页码（从 1 开始）
     */
    private suspend fun fetchUserCollectionByWeb(
        param: ListSubjectParam,
        page: Int,
    ): Result<List<ComposeSubjectRelation>> = client.requestWebApi {
        with(subjectParser) {
            fetchUserSubjectCollections(
                subjectType = SubjectWebPath.from(param.collection.subjectType),
                username = param.collection.username,
                collectionType = CollectionWebPath.from(param.collection.collectionType),
                orderby = param.collection.collectionSort.takeIf { it != CollectionWebSortType.COLLECT_TIME },
                page = page,
            ).fetchUserCollectionCoverted(
                subjectType = param.collection.subjectType,
                collectionType = param.collection.collectionType,
            )
        }
    }

    private data class CollectionSnapshotCacheKey(
        val username: String,
        @field:SubjectType val subjectType: Int,
        @field:CollectionType val collectionType: Int,
    ) {
        val storageKey: String get() = "$username:$subjectType:$collectionType"
    }

    private data class SortedCollectionCacheKey(
        val snapshotKey: CollectionSnapshotCacheKey,
        val lastSyncedAtMs: Long,
        @field:CollectionSortField val sortField: String,
        @field:SortDirection val sortDirection: Int,
    )

    private data class SnapshotFreshness(
        val verifiedAtMs: Long,
        val epoch: Long,
    )

    private data class FetchedCollectionResult(
        val items: List<ComposeSubject>,
        val total: Int,
        val isPartial: Boolean,
    )

    private companion object {
        const val WEB_COLLECTION_PAGE_SIZE = 24
        const val SUBJECT_RECOMMENDATION_PAGE_SIZE = 10
        const val NEXT_MAX_PAGE_SIZE = 100
        const val MAX_LOCAL_SORT_COUNT = 1000
        const val MAX_SORTED_COLLECTION_CACHE_ENTRIES = 16
        const val MAX_CONCURRENT_COLLECTION_PAGE_PREFETCH = 3
        const val COLLECTION_SNAPSHOT_CACHE_TTL_MS = 7L * 24 * 60 * 60 * 1000
        const val COLLECTION_SNAPSHOT_STALE_TTL_MS = 5L * 60 * 1000
        const val PARADE_MISSING_CACHE_TTL_MS = 24L * 60 * 60 * 1000
        const val PARADE_MISSING_CACHE_KEY_PREFIX = "PARADE_MISS_"
        const val MAX_PARADE_MISSING_MEMORY_ENTRIES = 500
        const val MAX_MY_SUBJECT_TAGS_CACHE_ENTRIES = 128
        const val COMMENT_CACHE_TTL_MS = 10L * 60 * 1000
        const val COMMENT_REFRESH_DEBOUNCE_MS = 2L * 60 * 1000
    }
}
