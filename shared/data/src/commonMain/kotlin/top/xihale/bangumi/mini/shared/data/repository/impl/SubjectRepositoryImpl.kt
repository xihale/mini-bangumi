package top.xihale.bangumi.mini.shared.data.repository.impl

import androidx.paging.PagingConfig
import io.ktor.http.HttpStatusCode
import top.xihale.bangumi.mini.shared.core.exception.ApiHttpException
import top.xihale.bangumi.mini.shared.libnative.System
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.CollectionWebPath
import top.xihale.bangumi.mini.shared.core.types.CollectionWebSortType
import top.xihale.bangumi.mini.shared.core.types.EpisodeType
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.PersonType
import top.xihale.bangumi.mini.shared.core.types.SubjectSortBrowserType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.SubjectWebPath
import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.core.types.list.ListSubjectType
import top.xihale.bangumi.mini.shared.core.types.list.ListTagType
import top.xihale.bangumi.mini.shared.core.utils.fetchAllPages
import top.xihale.bangumi.mini.shared.core.utils.runResult
import top.xihale.bangumi.mini.shared.core.utils.toApiPage
import top.xihale.bangumi.mini.shared.data.api.client.ApiClient
import top.xihale.bangumi.mini.shared.data.cache.CacheKey
import top.xihale.bangumi.mini.shared.data.cache.CacheOptions
import top.xihale.bangumi.mini.shared.data.cache.MultiLevelCache
import top.xihale.bangumi.mini.shared.data.cache.SingleFlight
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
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
import top.xihale.bangumi.mini.shared.data.model.response.bgm.normalizedRepliesAsync
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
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
import kotlinx.collections.immutable.persistentListOf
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
) : SubjectRepository {

    private val singleFlight = SingleFlight()
    private val paradeMissingMutex = Mutex()
    private val paradeMissingUntil = mutableMapOf<Long, Long>()
    private val sortedCollectionCacheMutex = Mutex()
    private val sortedCollectionCache = mutableMapOf<SortedCollectionCacheKey, List<ComposeSubjectRelation>>()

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

    override suspend fun fetchSubjectEpisodes(
        subjectId: Long,
        @EpisodeType type: Int?,
        offset: Int,
        limit: Int
    ): Result<List<ComposeEpisode>> = client.requestNextSubjectApi {
        getSubjectEpisodes(
            subjectID = subjectId,
            type = type,
            offset = offset,
            limit = limit
        ).result
    }

    override suspend fun fetchSubjectAllEpisodes(subjectId: Long, @EpisodeType type: Int?): Result<List<ComposeEpisode>> =
        singleFlight.execute("subject_all_episodes:$subjectId:$type") {
            client.requestNextSubjectApi {
                fetchAllPages(1000) { offset, limit ->
                    getSubjectEpisodes(
                        subjectID = subjectId,
                        type = type,
                        offset = offset,
                        limit = limit
                    ).result
                }
            }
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

    override suspend fun fetchSubjectDetailByWeb(subjectId: Long): Result<ComposeSubjectWebInfo> = client.requestWebScrapeApi {
        with(subjectParser) {
            fetchSubjectDetail(subjectId)
                .fetchSubjectDetailConverted()
        }
    }

    override suspend fun fetchSubjectWebInfoAndTags(
        subjectId: Long,
    ): Result<Pair<ComposeSubjectWebInfo, List<ComposeTag>>> =
        singleFlight.execute("subject_web_info_tags:$subjectId") {
            client.requestWebScrapeApi {
                val document = fetchSubjectDetail(subjectId)
                with(subjectParser) {
                    document.fetchSubjectDetailConverted() to document.fetchMySubjectTagsCovConverted()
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

    override suspend fun fetchSubjectPerson(subjectId: Long, position: Int?, offset: Int, limit: Int) =
        singleFlight.execute("subject_persons:$subjectId:$position:$offset:$limit") {
            client.requestNextSubjectApi {
                getSubjectStaffPersons(subjectID = subjectId, position = position, limit = limit).result.map {
                    ComposeMonoDisplay(type = MonoType.PERSON, info = it)
                }
            }
        }


    override suspend fun fetchMySubjectTags(subjectId: Long): Result<List<ComposeTag>> = client.requestWebScrapeApi {
        with(subjectParser) {
            fetchSubjectDetail(subjectId)
                .fetchMySubjectTagsCovConverted()
        }
    }

    override suspend fun fetchSubjectRelated(subjectId: Long): Result<List<ComposeSubjectRelation>> =
        singleFlight.execute("subject_related:$subjectId") {
            client.requestNextSubjectApi {
                getSubjectRelations(subjectID = subjectId).result.map {
                    it.copy(subject = it.subject.normalized())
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

            ListSubjectType.SEARCH -> {
                client.requestNextSearchApi {
                    searchSubjects(
                        body = param.search,
                        offset = offset,
                        limit = pagingConfig.pageSize
                    ).result.map { ComposeSubjectRelation(subject = it) }
                }
            }

            ListSubjectType.BROWSER -> {
                // TODO 浏览API有TAG时有BUG，暂时用搜索接口替代
                if (param.browser.tags.isNotEmpty()) {
                    client.requestNextSearchApi {
                        searchSubjects(
                            body = SubjectSearchBody(
                                keyword = "",
                                filter = SubjectSearchBody.SubjectSearchFilter(
                                    nsfw = false,
                                    type = if (param.browser.subjectType != SubjectType.UNKNOWN) persistentListOf(param.browser.subjectType) else null,
                                    tags = param.browser.tags,
                                    date = param.browser.searchData()
                                ),
                                sort = SubjectSortBrowserType.toSearchType(param.browser.sort),
                            ),
                            offset = offset,
                            limit = pagingConfig.pageSize
                        ).result.map { ComposeSubjectRelation(subject = it.normalized()) }
                    }
                } else {
                    client.requestNextSubjectApi {
                        getSubjects(
                            type = param.browser.subjectType,
                            cat = param.browser.cat,
                            series = param.browser.series,
                            sort = param.browser.sort,
                            year = param.browser.year,
                            tags = param.browser.tags,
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
        val now = System.currentTimeMillis()
        val cacheKey = "$PARADE_MISSING_CACHE_KEY_PREFIX$subjectId"
        val isNegativeCached = paradeMissingMutex.withLock {
            val memExpireAt = paradeMissingUntil[subjectId]
            if (memExpireAt != null) {
                if (now < memExpireAt) return@withLock true
                paradeMissingUntil.remove(subjectId)
            }
            val diskExpireAt = databaseRepository.getLong(cacheKey, 0L)
            if (diskExpireAt > now) {
                putParadeMissingMemoryLocked(subjectId, diskExpireAt)
                true
            } else {
                false
            }
        }
        if (isNegativeCached) {
            return Result.success(ComposeParade.Empty)
        }
        return singleFlight.execute("subject_parade:$subjectId") {
            client.requestChoreApi {
                try {
                    fetchSubjectParade(subjectId)
                } catch (e: ApiHttpException) {
                    if (e.code == HttpStatusCode.NotFound.value) {
                        val expireAt = System.currentTimeMillis() + PARADE_MISSING_CACHE_TTL_MS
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

    /**
     * 拉取排序后的用户条目收藏。
     *
     * 优先使用 Next API 批量拉取后本地排序，保留完整字段（包括全站排名、精确收藏时间等）；
     * 若收藏总数超过上限 [MAX_LOCAL_SORT_COUNT]，则回退到 Web 端分页接口避免请求过多。
     *
     * @param param 条目列表请求参数
     * @param page 页码（从 1 开始）
     */
    private suspend fun fetchSortedUserCollections(
        param: ListSubjectParam,
        page: Int,
    ): Result<List<ComposeSubjectRelation>> {
        val cacheKey = SortedCollectionCacheKey(
            username = param.collection.username,
            subjectType = param.collection.subjectType,
            collectionType = param.collection.collectionType,
            collectionSort = param.collection.collectionSort,
        )
        val cached = sortedCollectionCacheMutex.withLock {
            if (page == 1) {
                sortedCollectionCache.remove(cacheKey)
                null
            } else {
                sortedCollectionCache[cacheKey]
            }
        }
        if (cached != null) {
            return Result.success(cached.slicePage(page, WEB_COLLECTION_PAGE_SIZE))
        }

        val firstPage = fetchUserCollectionPageByNext(param, offset = 0, limit = NEXT_MAX_PAGE_SIZE)
            .getOrElse { return Result.failure(it) }

        if (firstPage.total > MAX_LOCAL_SORT_COUNT) {
            return fetchUserCollectionByWeb(param, page)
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
                                fetchUserCollectionPageByNext(param, offset = nextOffset, limit = NEXT_MAX_PAGE_SIZE)
                                    .getOrThrow()
                                    .result
                            }
                        }
                    }.awaitAll().flatten()
                }
            }.getOrElse { return Result.failure(it) }
            firstPage.result + restResult
        }

        val sorted = allSubjects
            .map { it.normalized() }
            .sortedWith(collectionComparator(param.collection.collectionSort))
            .map { ComposeSubjectRelation(subject = it) }

        sortedCollectionCacheMutex.withLock {
            sortedCollectionCache[cacheKey] = sorted
        }
        return Result.success(sorted.slicePage(page, WEB_COLLECTION_PAGE_SIZE))
    }

    /**
     * 通过 Next API 拉取单页用户条目收藏
     *
     * @param param 条目列表请求参数
     * @param offset 偏移量
     * @param limit 每页数量（最大 100）
     */
    private suspend fun fetchUserCollectionPageByNext(
        param: ListSubjectParam,
        offset: Int,
        limit: Int,
    ): Result<ComposePage<ComposeSubject>> {
        return if (userManager.isLogin && userManager.userInfo.username == param.collection.username) {
            client.requestNextBackgroundCollectionApi {
                getMySubjectCollections(
                    subjectType = param.collection.subjectType,
                    type = param.collection.collectionType,
                    offset = offset,
                    limit = limit,
                )
            }
        } else {
            client.requestNextBackgroundUserApi {
                getUserSubjectCollections(
                    username = param.collection.username,
                    subjectType = param.collection.subjectType,
                    type = param.collection.collectionType,
                    offset = offset,
                    limit = limit,
                )
            }
        }
    }

    /**
     * 根据排序类型构建收藏条目比较器
     *
     * @param sort 收藏排序类型
     */
    private fun collectionComparator(@CollectionWebSortType sort: String): Comparator<ComposeSubject> {
        return when (sort) {
            CollectionWebSortType.RATE -> compareByDescending<ComposeSubject> { it.interest.rate }
                .thenByDescending { it.interest.updatedAt }

            CollectionWebSortType.DATE -> compareByDescending<ComposeSubject> { it.sortableAirDate() }
                .thenByDescending { it.interest.updatedAt }

            CollectionWebSortType.TITLE -> compareBy<ComposeSubject> { it.displayName.lowercase() }
            else -> compareByDescending<ComposeSubject> { it.interest.updatedAt }
        }
    }

    private fun ComposeSubject.sortableAirDate(): String {
        if (airtime.date.isNotBlank()) return airtime.date
        if (airtime.year <= 0) return ""
        return "${airtime.year.toString().padStart(4, '0')}-${airtime.month.toString().padStart(2, '0')}-00"
    }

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

    private data class SortedCollectionCacheKey(
        val username: String,
        @field:SubjectType val subjectType: Int,
        @field:CollectionType val collectionType: Int,
        @field:CollectionWebSortType val collectionSort: String,
    )

    private companion object {
        const val WEB_COLLECTION_PAGE_SIZE = 24
        const val NEXT_MAX_PAGE_SIZE = 100
        const val MAX_LOCAL_SORT_COUNT = 1000
        const val MAX_CONCURRENT_COLLECTION_PAGE_PREFETCH = 3
        const val PARADE_MISSING_CACHE_TTL_MS = 24L * 60 * 60 * 1000
        const val PARADE_MISSING_CACHE_KEY_PREFIX = "PARADE_MISS_"
        const val MAX_PARADE_MISSING_MEMORY_ENTRIES = 500
        const val COMMENT_CACHE_TTL_MS = 10L * 60 * 1000
        const val COMMENT_REFRESH_DEBOUNCE_MS = 2L * 60 * 1000
    }
}
