package top.xihale.bangumi.mini.shared.data.repository.impl

import androidx.paging.PagingConfig
import top.xihale.bangumi.mini.shared.core.exception.ApiHttpException
import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.core.types.list.ListIndexType
import top.xihale.bangumi.mini.shared.data.api.client.ApiClient
import top.xihale.bangumi.mini.shared.data.cache.CacheKey
import top.xihale.bangumi.mini.shared.data.cache.CacheOptions
import top.xihale.bangumi.mini.shared.data.cache.MultiLevelCache
import top.xihale.bangumi.mini.shared.data.cache.SingleFlight
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.PreferenceStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CreateCommentParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CreateIndexParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.IndexCreateParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.UpdateIndexParam
import top.xihale.bangumi.mini.shared.data.model.request.list.index.ListIndexParam
import top.xihale.bangumi.mini.shared.data.model.request.list.index.ListIndexRelatedParam
import top.xihale.bangumi.mini.shared.data.model.response.base.ComposeId
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.index.ComposeIndex
import top.xihale.bangumi.mini.shared.data.model.response.bgm.index.ComposeIndexRelated
import top.xihale.bangumi.mini.shared.data.model.response.bgm.loadAllData
import top.xihale.bangumi.mini.shared.data.model.response.bgm.normalizedRepliesAsync
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.parser.bgm.IndexParser
import top.xihale.bangumi.mini.shared.data.repository.IndexRepository
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController
import top.xihale.bangumi.mini.shared.data.repository.datasource.createMemoryOffsetLimitPagingController
import top.xihale.bangumi.mini.shared.data.repository.datasource.createMemoryPageLimitPagingController
import top.xihale.bangumi.mini.shared.data.repository.datasource.createPagingConfig
import top.xihale.bangumi.mini.shared.data.repository.datasource.store.PagingCacheAdapter
import top.xihale.bangumi.mini.shared.data.repository.datasource.store.createMultiLevelPagingCacheAdapter
import io.ktor.http.isSuccess
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

class IndexRepositoryImpl(
    private val client: ApiClient,
    private val pagingConfig: PagingConfig,
    private val preferenceStore: PreferenceStore,
    private val indexParser: IndexParser,
    private val personalStateStore: PersonalStateStore,
    private val userManager: UserManager,
    private val multiLevelCache: MultiLevelCache,
) : IndexRepository {

    private val singleFlight = SingleFlight()

    private fun createMyIndexCacheAdapter(param: ListIndexParam): PagingCacheAdapter<ComposeIndex>? {
        val isMyIndexType = param.type == ListIndexType.USER_CREATE ||
            param.type == ListIndexType.USER_COLLECTION
        val isMyIndex = isMyIndexType &&
            userManager.isLogin &&
            param.username.isNotBlank() &&
            userManager.userInfo.username == param.username
        if (!isMyIndex) return null

        return createMultiLevelPagingCacheAdapter(
            multiLevelCache = multiLevelCache,
            cacheKey = CacheKey.build(CacheNamespace.INDEX, "my_index", param.uniqueKey),
            options = CacheOptions(
                namespace = CacheNamespace.INDEX,
                scope = CacheScope.USER,
                tags = setOf("my_index", "index:user:${param.username}"),
            ),
            isOffsetBased = true,
            transformItems = { it.applyPersonalState() },
        )
    }

    private fun List<ComposeIndex>.applyPersonalState(): List<ComposeIndex> {
        val snapshot = personalStateStore.state.value
        if (snapshot.deletedIndexIds.isEmpty() && snapshot.indexes.isEmpty()) return this
        return mapNotNull { item ->
            if (item.id in snapshot.deletedIndexIds) null
            else snapshot.indexes[item.id] ?: item
        }
    }

    override fun fetchIndexPager(param: ListIndexParam): MemoryPagingController<ComposeIndex, Long> {
        val pageConfig = createPagingConfig(20)
        if (param.type == ListIndexType.SEARCH) {
            return createMemoryPageLimitPagingController(
                pagingConfig = pageConfig,
                idSelector = { it.id },
                onLoadData = { page ->
                    client.appApi.fetchSearchIndex(
                        keyword = param.search.keyword,
                        exact = param.search.exact,
                        page = page,
                        size = pageConfig.pageSize
                    ).data.records.map { it.toComposeIndex() }.applyPersonalState()
                }
            )
        }

        var cachedCreator: ComposeUser? = null
        return createMemoryOffsetLimitPagingController(
            pagingConfig = pageConfig,
            idSelector = { it.id },
            transformData = { it.applyPersonalState() },
            cacheAdapter = createMyIndexCacheAdapter(param),
            onLoadData = { offset ->
                when (param.type) {
                    ListIndexType.USER_CREATE -> client.requestNextUserApi {
                        val existingCreator = cachedCreator
                        if (existingCreator != null) {
                            getUserIndexes(
                                username = param.username,
                                limit = pageConfig.pageSize,
                                offset = offset
                            ).result.map {
                                if (it.creator == ComposeUser.Empty) it.copy(creator = existingCreator) else it
                            }
                        } else {
                            // 首次加载并行请求用户信息与目录列表，避免串行等待一次完整 RTT
                            coroutineScope {
                                val userDeferred = async { client.nextUserApi.getUser(param.username) }
                                val indexesDeferred = async {
                                    getUserIndexes(
                                        username = param.username,
                                        limit = pageConfig.pageSize,
                                        offset = offset
                                    ).result
                                }
                                val user = userDeferred.await().also { cachedCreator = it }
                                indexesDeferred.await().map {
                                    if (it.creator == ComposeUser.Empty) it.copy(creator = user) else it
                                }
                            }
                        }
                    }.getOrThrow()

                    ListIndexType.USER_COLLECTION -> client.requestNextUserApi {
                        getUserIndexCollections(
                            username = param.username,
                            limit = pageConfig.pageSize,
                            offset = offset
                        ).result
                    }.getOrThrow()

                    ListIndexType.SUBJECT_RELATED -> client.requestNextSubjectApi {
                        getSubjectIndexes(
                            subjectID = param.related.subjectId,
                            limit = pageConfig.pageSize,
                            offset = offset
                        ).result
                    }.getOrThrow()

                    ListIndexType.PERSON_RELATED -> client.requestNextPersonApi {
                        getPersonIndexes(
                            personID = param.related.monoId,
                            limit = pageConfig.pageSize,
                            offset = offset
                        ).result
                    }.getOrThrow()

                    ListIndexType.CHARACTER_RELATED -> client.requestNextCharacterApi {
                        getCharacterIndexes(
                            characterID = param.related.monoId,
                            limit = pageConfig.pageSize,
                            offset = offset
                        ).result
                    }.getOrThrow()

                    ListIndexType.BROWSER -> client.requestNextIndexApi {
                        getIndexes(
                            type = param.browserType,
                            order = param.browserOrder,
                            limit = pageConfig.pageSize,
                            offset = offset
                        ).result
                    }.getOrThrow()

                    else -> error("暂不支持该类型")
                }
            }
        )
    }

    override fun fetchIndexRelatePager(param: ListIndexRelatedParam): MemoryPagingController<ComposeIndexRelated, Long> {
        return createMemoryOffsetLimitPagingController(
            pagingConfig = pagingConfig,
            idSelector = { it.id },
            onLoadData = {
                client.nextIndexApi.getIndexRelated(
                    indexID = param.indexId,
                    cat = param.cat,
                    type = param.subjectType,
                    limit = pagingConfig.pageSize,
                    offset = it,
                ).result
            }
        )
    }

    override suspend fun fetchUserCreatedIndex(username: String): Result<List<ComposeIndex>> = client.requestNextUserApi {
        loadAllData(100) { offset, limit ->
            getUserIndexes(username = username, limit = limit, offset = offset)
        }.applyPersonalState()
    }

    override suspend fun fetchIndexDetail(indexId: Long): Result<ComposeIndex> =
        singleFlight.execute("index_detail:$indexId") {
            client.requestNextIndexApi {
                getIndex(indexId)
            }
        }

    override suspend fun fetchIndexComments(indexId: Long): Result<List<ComposeReply>> =
        singleFlight.execute("index_comments:$indexId") {
            client.requestNextIndexApi {
                getIndexComments(indexId).normalizedRepliesAsync()
            }
        }


    override suspend fun submitBookmarkOrCancelIndex(indexId: Long, bookmarked: Boolean): Result<Boolean> = client.requestNextCollectionApi {
        if (bookmarked) {
            addIndexCollection(indexId)
        } else {
            // TODO API有问题，暂时用WEB代替
            // deleteIndexCollection(indexId)
            client.bgmWebApiNoRedirect.submitCollectionIndexRemove(indexId, preferenceStore.userInfo.formHash)
        }
        bookmarked
    }

    override suspend fun submitIndexAddRelated(indexId: Long, param: IndexCreateParam): Result<Unit> = client.requestNextIndexApi {
        putIndexRelated(indexID = indexId, param = param)
    }

    override suspend fun submitCreateIndex(param: CreateIndexParam): Result<ComposeId> = client.requestNextIndexApi {
        createIndex(param)
    }

    override suspend fun submitUpdateIndex(indexId: Long, param: UpdateIndexParam): Result<Unit> = client.requestNextIndexApi {
        updateIndex(indexID = indexId, param = param)
    }

    override suspend fun submitDeleteIndex(indexId: Long): Result<Unit> = client.requestNextIndexApi {
        val response = deleteIndex(indexID = indexId)
        if (!response.status.isSuccess()) {
            throw ApiHttpException(response.status.value, response.status.description)
        }
    }

    override suspend fun submitDeleteIndexRelated(indexId: Long, relatedId: Long): Result<Unit> = client.requestNextIndexApi {
        val response = deleteIndexRelated(indexID = indexId, id = relatedId)
        if (!response.status.isSuccess()) {
            throw ApiHttpException(response.status.value, response.status.description)
        }
    }

    override suspend fun submitIndexComment(
        indexId: Long,
        content: String,
        turnstile: String,
        replyTo: Long?
    ): Result<ComposeId> = client.requestNextIndexApi {
        createIndexComment(
            indexID = indexId,
            param = CreateCommentParam(
                content = content,
                turnstileToken = turnstile,
                replyTo = replyTo ?: 0
            )
        )
    }
}
