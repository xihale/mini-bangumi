package top.xihale.bangumi.mini.features.user.collection

import kotlin.coroutines.cancellation.CancellationException
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.xihale.bangumi.mini.shared.core.types.CollectionSortField
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.SortDirection
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CachePolicy
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.data.cache.CacheKey
import top.xihale.bangumi.mini.shared.data.cache.CacheOptions
import top.xihale.bangumi.mini.shared.data.cache.MultiLevelCache
import top.xihale.bangumi.mini.shared.data.cache.getJson
import top.xihale.bangumi.mini.shared.data.cache.putJson
import top.xihale.bangumi.mini.shared.data.model.collection.CollectionFilterEngine
import top.xihale.bangumi.mini.shared.data.model.collection.CollectionSnapshotIndex
import top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionFacets
import top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionQuery
import top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionSnapshot
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.repository.SubjectRepository

/**
 * 活跃筛选胶囊键前缀常量，用于统一生成与解析 [ZenCollectionAction.OnRemoveActiveFilter]。
 */
object ZenCollectionFilterKeys {
    const val KEYWORD = "keyword"
    const val RATING = "rating"
    const val GLOBAL_SCORE = "global_score"
    const val HAS_COMMENT = "has_comment"
    const val YEAR = "year"
    const val TAG_PREFIX = "tag:"
}

/**
 * 本地交互动作在主线程的即时归约结果（零重计算），供 ViewModel 决定是否持久化偏好与是否派发后台检索。
 *
 * @param state 已更新查询参数与展示偏好的新状态。
 * @param shouldPersistPreferences 是否需要异步持久化展示与排序偏好。
 * @param needsRequery 是否需要在后台重新执行筛选与排序。
 * @param debounceQuery 是否需要对后台检索执行短防抖（用于关键词连续输入）。
 */
data class ZenLocalActionReduction(
    val state: ComposeZenCollectionState,
    val shouldPersistPreferences: Boolean,
    val needsRequery: Boolean,
    val debounceQuery: Boolean,
)

/**
 * 在后台计算调度器上预计算完成的快照索引、分面与首屏筛选结果。
 *
 * @param index 新快照对应的不可变预计算索引。
 * @param rawItems 快照原始条目不可变列表。
 * @param facets 基于 [index] 提取的分面统计数据。
 * @param filteredItems 基于 [index] 与查询条件计算得到的展示列表。
 * @param syncedQuery 与当前维度同步后的查询条件。
 */
data class ZenPreparedSnapshot(
    val index: CollectionSnapshotIndex,
    val rawItems: ImmutableList<ComposeSubject>,
    val facets: ComposeCollectionFacets,
    val filteredItems: ImmutableList<ComposeSubject>,
    val syncedQuery: ComposeCollectionQuery,
)

/**
 * 在后台计算调度器上增量更新单条条目后产生的新索引、分面与展示列表。
 *
 * @param index 增量更新后的不可变快照索引。
 * @param rawItems 更新后的原始条目不可变列表。
 * @param facets 基于 [index] 重新提取的分面统计数据。
 * @param filteredItems 基于 [index] 与查询条件重新计算的展示列表。
 * @param deltaCount 条目数量变化值（移除时为 `-1`，原地替换时为 `0`）。
 */
data class ZenPreparedSubjectUpdate(
    val index: CollectionSnapshotIndex,
    val rawItems: ImmutableList<ComposeSubject>,
    val facets: ComposeCollectionFacets,
    val filteredItems: ImmutableList<ComposeSubject>,
    val deltaCount: Int,
)

/**
 * 共享的 Zen 收藏业务控制器，集中处理偏好持久化、快照拉取及后台预计算索引检索状态推导。
 *
 * 通过组合方式供 `ProfileViewModel` 与 `UserViewModel` 共同调用，避免跨模块重复实现筛选与缓存逻辑。
 *
 * @param subjectRepository 条目与收藏快照仓库。
 * @param multiLevelCache 用于持久化展示与排序偏好的多级缓存。
 * @param computeDispatcher 执行索引构建、分面提取与检索排序的计算调度器，默认 [Dispatchers.Default]。
 * @param keywordDebounceMs 关键词输入后台检索防抖时长（毫秒）。
 */
class ZenCollectionController(
    private val subjectRepository: SubjectRepository,
    private val multiLevelCache: MultiLevelCache,
    val computeDispatcher: CoroutineDispatcher = Dispatchers.Default,
    val keywordDebounceMs: Long = DEFAULT_KEYWORD_DEBOUNCE_MS,
) {
    private val prefsCacheKey = CacheKey.build(CacheNamespace.USER, "collection_zen_prefs")
    private val prefsCacheOptions = CacheOptions(
        policy = CachePolicy.CACHE_FIRST,
        scope = CacheScope.GLOBAL,
        namespace = CacheNamespace.USER,
        ttlMs = 0L,
        staleTtlMs = 0L,
    )

    /**
     * 读取已持久化的收藏视图展示与排序偏好；若不存在则返回默认偏好。
     */
    suspend fun loadPreferences(): ComposeCollectionDisplayPreferences {
        return runCatching {
            multiLevelCache.getJson<ComposeCollectionDisplayPreferences>(
                key = prefsCacheKey,
                options = prefsCacheOptions,
            )?.data
        }.getOrNull() ?: ComposeCollectionDisplayPreferences()
    }

    /**
     * 将收藏视图展示与排序偏好写入本地多级缓存。
     *
     * @param preferences 待落盘的偏好对象。
     */
    suspend fun savePreferences(preferences: ComposeCollectionDisplayPreferences) {
        try {
            multiLevelCache.putJson(
                key = prefsCacheKey,
                value = preferences,
                options = prefsCacheOptions,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            // 偏好持久化失败不阻断交互
        }
    }

    /**
     * 拉取指定用户的收藏快照（个人收藏自动走 `since` 增量同步，他人收藏复用持久化快照）。
     *
     * @param username 目标用户名。
     * @param isMyCollection 是否为当前登录用户本人。
     * @param subjectType 条目类型，取值见 [SubjectType]。
     * @param collectionType 收藏状态，取值见 [CollectionType]。
     * @param forceRefresh 为 `true` 时忽略增量状态执行全量刷新。
     */
    suspend fun fetchSnapshot(
        username: String,
        isMyCollection: Boolean,
        @SubjectType subjectType: Int,
        @CollectionType collectionType: Int,
        forceRefresh: Boolean,
    ): Result<ComposeCollectionSnapshot> {
        return if (isMyCollection) {
            subjectRepository.fetchMyCollectionSnapshot(
                subjectType = subjectType,
                collectionType = collectionType,
                forceRefresh = forceRefresh,
            )
        } else {
            subjectRepository.fetchUserCollectionSnapshot(
                username = username,
                subjectType = subjectType,
                collectionType = collectionType,
                forceRefresh = forceRefresh,
            )
        }
    }

    /**
     * 仅更新展示偏好与排序参数，不在主线程同步执行筛选排序。
     *
     * @param state 当前收藏状态。
     * @param prefs 读取到的偏好配置。
     */
    fun applyPreferencesImmediate(
        state: ComposeZenCollectionState,
        prefs: ComposeCollectionDisplayPreferences,
    ): ComposeZenCollectionState {
        val nextQuery = state.query.copy(
            subjectType = state.subjectType,
            collectionType = state.collectionType,
            sortField = prefs.sortField,
            sortDirection = prefs.sortDirection,
        )
        return state.copy(
            query = nextQuery,
            viewMode = prefs.viewMode,
            showRank = prefs.showRank,
            showComment = prefs.showComment,
            showTags = prefs.showTags,
        )
    }

    /**
     * 将持久化偏好合并到当前状态，并同步重算筛选结果（向后兼容入口）。
     *
     * @param state 当前收藏状态。
     * @param prefs 读取到的偏好配置。
     */
    fun applyPreferences(
        state: ComposeZenCollectionState,
        prefs: ComposeCollectionDisplayPreferences,
    ): ComposeZenCollectionState {
        val nextQuery = state.query.copy(
            sortField = prefs.sortField,
            sortDirection = prefs.sortDirection,
        )
        return state.copy(
            viewMode = prefs.viewMode,
            showRank = prefs.showRank,
            showComment = prefs.showComment,
            showTags = prefs.showTags,
        ).withRecomputedQuery(nextQuery)
    }

    /**
     * 在 [computeDispatcher] 上为快照构建预计算索引、提取分面并执行一次初始检索排序。
     *
     * @param snapshot 新拉取的收藏快照。
     * @param query 当前查询条件。
     * @param subjectType 当前状态对应的条目类型，取值见 [SubjectType]。
     * @param collectionType 当前状态对应的收藏状态，取值见 [CollectionType]。
     */
    suspend fun prepareSnapshot(
        snapshot: ComposeCollectionSnapshot,
        query: ComposeCollectionQuery,
        @SubjectType subjectType: Int,
        @CollectionType collectionType: Int,
    ): ZenPreparedSnapshot = withContext(computeDispatcher) {
        val items = snapshot.items.toImmutableList()
        val index = CollectionFilterEngine.buildIndex(items)
        val facets = CollectionFilterEngine.extractFacets(index)
        val syncedQuery = query.copy(
            subjectType = subjectType,
            collectionType = collectionType,
        )
        val filtered = CollectionFilterEngine.query(index, syncedQuery).toImmutableList()
        ZenPreparedSnapshot(
            index = index,
            rawItems = items,
            facets = facets,
            filteredItems = filtered,
            syncedQuery = syncedQuery,
        )
    }

    /**
     * 将后台预计算完成的 [ZenPreparedSnapshot] 应用到 UI 状态（O(1) 无计算）。
     *
     * @param state 当前收藏状态。
     * @param snapshot 新加载的快照元信息。
     * @param prepared 后台预计算完成的索引、分面与展示列表。
     * @param key 快照复合加载键。
     * @param applyFiltered 是否同时写入 [prepared.filteredItems]（若期间查询已变更可设为 `false` 并重跑查询）。
     */
    fun applyPreparedSnapshot(
        state: ComposeZenCollectionState,
        snapshot: ComposeCollectionSnapshot,
        prepared: ZenPreparedSnapshot,
        key: String,
        applyFiltered: Boolean = true,
    ): ComposeZenCollectionState = state.copy(
        rawSnapshotItems = prepared.rawItems,
        facets = prepared.facets,
        filteredItems = if (applyFiltered) prepared.filteredItems else state.filteredItems,
        query = if (applyFiltered) prepared.syncedQuery else state.query.copy(
            subjectType = state.subjectType,
            collectionType = state.collectionType,
        ),
        totalCount = snapshot.totalCount,
        lastSyncedAtMs = snapshot.lastSyncedAtMs,
        isPartial = snapshot.isPartial,
        isLoading = false,
        isRefreshing = false,
        errorMessage = null,
        loadedKey = key,
    )

    /**
     * 在 [computeDispatcher] 上复用既有快照索引执行筛选排序；若索引尚未构建则自动在后台构建。
     *
     * @param existingIndex 既有快照索引（可为空或长度不匹配）。
     * @param rawItems 当前快照原始条目列表。
     * @param query 目标查询条件。
     * @return 复用或新建的快照索引与过滤排序后的不可变展示列表。
     */
    suspend fun computeQuery(
        existingIndex: CollectionSnapshotIndex?,
        rawItems: List<ComposeSubject>,
        query: ComposeCollectionQuery,
    ): Pair<CollectionSnapshotIndex, ImmutableList<ComposeSubject>> = withContext(computeDispatcher) {
        if (rawItems.isEmpty()) {
            return@withContext CollectionSnapshotIndex.Empty to persistentListOf()
        }
        val activeIndex = if (existingIndex != null && existingIndex.size == rawItems.size) {
            existingIndex
        } else {
            CollectionFilterEngine.buildIndex(rawItems)
        }
        val filtered = CollectionFilterEngine.query(activeIndex, query).toImmutableList()
        activeIndex to filtered
    }

    /**
     * 在 [computeDispatcher] 上对单条条目更新执行增量索引更新、分面重算与列表检索。
     *
     * @param existingIndex 既有快照索引（若为空则在后台构建）。
     * @param rawItems 当前快照原始条目列表。
     * @param updated 最新条目数据。
     * @param subjectType 当前快照条目类型，取值见 [SubjectType]。
     * @param collectionType 当前快照收藏状态，取值见 [CollectionType]。
     * @param query 当前查询条件。
     * @return 若受影响条目存在则返回 [ZenPreparedSubjectUpdate]，否则返回 `null`。
     */
    suspend fun prepareSubjectUpdate(
        existingIndex: CollectionSnapshotIndex?,
        rawItems: List<ComposeSubject>,
        updated: ComposeSubject,
        @SubjectType subjectType: Int,
        @CollectionType collectionType: Int,
        query: ComposeCollectionQuery,
    ): ZenPreparedSubjectUpdate? = withContext(computeDispatcher) {
        if (rawItems.isEmpty() || updated.id <= 0L) return@withContext null
        val activeIndex = if (existingIndex != null && existingIndex.size == rawItems.size) {
            existingIndex
        } else {
            CollectionFilterEngine.buildIndex(rawItems)
        }
        val nextIndex = CollectionFilterEngine.updateIndexItem(
            index = activeIndex,
            updated = updated,
            subjectType = subjectType,
            collectionType = collectionType,
        )
        if (nextIndex === activeIndex) return@withContext null

        val nextRaw = nextIndex.items.toImmutableList()
        val nextFacets = CollectionFilterEngine.extractFacets(nextIndex)
        val syncedQuery = query.copy(
            subjectType = subjectType,
            collectionType = collectionType,
        )
        val nextFiltered = CollectionFilterEngine.query(nextIndex, syncedQuery).toImmutableList()
        ZenPreparedSubjectUpdate(
            index = nextIndex,
            rawItems = nextRaw,
            facets = nextFacets,
            filteredItems = nextFiltered,
            deltaCount = nextRaw.size - rawItems.size,
        )
    }

    /**
     * 将后台计算完成的单条增量更新结果应用到 UI 状态（O(1) 无计算）。
     *
     * @param state 当前收藏状态。
     * @param prepared 后台计算完成的增量更新结果。
     */
    fun applyPreparedSubjectUpdate(
        state: ComposeZenCollectionState,
        prepared: ZenPreparedSubjectUpdate,
    ): ComposeZenCollectionState = state.copy(
        rawSnapshotItems = prepared.rawItems,
        facets = prepared.facets,
        filteredItems = prepared.filteredItems,
        totalCount = (state.totalCount + prepared.deltaCount).coerceAtLeast(0),
    )

    /**
     * 将服务端返回的收藏快照写入状态，同时重算分面统计与本地筛选列表（同步向后兼容入口）。
     *
     * @param state 当前收藏状态。
     * @param snapshot 新加载的快照。
     * @param key 快照复合加载键。
     */
    fun applySnapshot(
        state: ComposeZenCollectionState,
        snapshot: ComposeCollectionSnapshot,
        key: String,
    ): ComposeZenCollectionState {
        val items = snapshot.items.toImmutableList()
        val index = CollectionFilterEngine.buildIndex(items)
        val facets = CollectionFilterEngine.extractFacets(index)
        val syncedQuery = state.query.copy(
            subjectType = state.subjectType,
            collectionType = state.collectionType,
        )
        val filtered = CollectionFilterEngine.query(index, syncedQuery).toImmutableList()
        return state.copy(
            rawSnapshotItems = items,
            facets = facets,
            filteredItems = filtered,
            query = syncedQuery,
            totalCount = snapshot.totalCount,
            lastSyncedAtMs = snapshot.lastSyncedAtMs,
            isPartial = snapshot.isPartial,
            isLoading = false,
            isRefreshing = false,
            errorMessage = null,
            loadedKey = key,
        )
    }

    /**
     * 响应全局条目更新事件，原地同步或移出受影响的收藏条目并重算分面与列表（同步向后兼容入口）。
     *
     * @param state 当前收藏状态。
     * @param updated 更新后的条目数据。
     */
    fun applySubjectUpdate(
        state: ComposeZenCollectionState,
        updated: ComposeSubject,
    ): ComposeZenCollectionState {
        if (state.rawSnapshotItems.isEmpty() || updated.id <= 0L) return state
        val index = CollectionFilterEngine.buildIndex(state.rawSnapshotItems)
        val nextIndex = CollectionFilterEngine.updateIndexItem(
            index = index,
            updated = updated,
            subjectType = state.subjectType,
            collectionType = state.collectionType,
        )
        if (nextIndex === index) return state

        val nextRaw = nextIndex.items.toImmutableList()
        val nextFacets = CollectionFilterEngine.extractFacets(nextIndex)
        val nextFiltered = CollectionFilterEngine.query(nextIndex, state.query).toImmutableList()
        val deltaCount = nextRaw.size - state.rawSnapshotItems.size
        return state.copy(
            rawSnapshotItems = nextRaw,
            facets = nextFacets,
            filteredItems = nextFiltered,
            totalCount = (state.totalCount + deltaCount).coerceAtLeast(0),
        )
    }

    /**
     * 在主线程即时归约纯本地交互动作（仅更新 `query` 与展示开关，不执行筛选排序），
     * 返回 [ZenLocalActionReduction] 供 ViewModel 在后台调度防抖或即时检索。
     *
     * @param state 当前收藏状态。
     * @param action 用户交互动作。
     */
    fun reduceLocalActionImmediate(
        state: ComposeZenCollectionState,
        action: ZenCollectionAction,
    ): ZenLocalActionReduction {
        return when (action) {
            is ZenCollectionAction.OnChangeKeyword -> {
                val nextSort = if (action.keyword.isBlank() && state.query.sortField == CollectionSortField.MATCH) {
                    CollectionSortField.UPDATED
                } else {
                    state.query.sortField
                }
                ZenLocalActionReduction(
                    state = state.withUpdatedQueryOnly(
                        state.query.copy(
                            keyword = action.keyword,
                            sortField = nextSort,
                        )
                    ),
                    shouldPersistPreferences = false,
                    needsRequery = true,
                    debounceQuery = true,
                )
            }

            is ZenCollectionAction.OnChangeSortField -> {
                val defaultDirection = defaultDirectionFor(action.sortField)
                ZenLocalActionReduction(
                    state = state.withUpdatedQueryOnly(
                        state.query.copy(
                            sortField = action.sortField,
                            sortDirection = defaultDirection,
                        )
                    ),
                    shouldPersistPreferences = true,
                    needsRequery = true,
                    debounceQuery = false,
                )
            }

            ZenCollectionAction.OnToggleSortDirection -> {
                val toggled = if (state.query.sortDirection == SortDirection.ASC) {
                    SortDirection.DESC
                } else {
                    SortDirection.ASC
                }
                ZenLocalActionReduction(
                    state = state.withUpdatedQueryOnly(state.query.copy(sortDirection = toggled)),
                    shouldPersistPreferences = true,
                    needsRequery = true,
                    debounceQuery = false,
                )
            }

            is ZenCollectionAction.OnChangeSortDirection -> {
                ZenLocalActionReduction(
                    state = state.withUpdatedQueryOnly(state.query.copy(sortDirection = action.sortDirection)),
                    shouldPersistPreferences = true,
                    needsRequery = true,
                    debounceQuery = false,
                )
            }

            is ZenCollectionAction.OnToggleTag -> {
                val current = state.query.selectedTags
                val nextTags = if (action.tag in current) {
                    current.filterNot { it == action.tag }.toImmutableList()
                } else {
                    (current + action.tag).toImmutableList()
                }
                ZenLocalActionReduction(
                    state = state.withUpdatedQueryOnly(state.query.copy(selectedTags = nextTags)),
                    shouldPersistPreferences = false,
                    needsRequery = true,
                    debounceQuery = false,
                )
            }

            is ZenCollectionAction.OnChangeMinRating -> {
                val safeMin = action.minRating?.takeIf { it > 0 }
                ZenLocalActionReduction(
                    state = state.withUpdatedQueryOnly(
                        state.query.copy(
                            minRating = safeMin,
                            unratedOnly = false,
                        )
                    ),
                    shouldPersistPreferences = false,
                    needsRequery = true,
                    debounceQuery = false,
                )
            }

            is ZenCollectionAction.OnChangeRatingRange -> {
                ZenLocalActionReduction(
                    state = state.withUpdatedQueryOnly(
                        state.query.copy(
                            minRating = action.minRating?.takeIf { it > 0 },
                            maxRating = action.maxRating?.takeIf { it > 0 },
                            unratedOnly = false,
                        )
                    ),
                    shouldPersistPreferences = false,
                    needsRequery = true,
                    debounceQuery = false,
                )
            }

            is ZenCollectionAction.OnChangeGlobalScoreRange -> {
                ZenLocalActionReduction(
                    state = state.withUpdatedQueryOnly(
                        state.query.copy(
                            minGlobalScore = action.minScore,
                            maxGlobalScore = action.maxScore,
                        )
                    ),
                    shouldPersistPreferences = false,
                    needsRequery = true,
                    debounceQuery = false,
                )
            }

            ZenCollectionAction.OnToggleUnratedOnly -> {
                val nextUnrated = !state.query.unratedOnly
                ZenLocalActionReduction(
                    state = state.withUpdatedQueryOnly(
                        state.query.copy(
                            unratedOnly = nextUnrated,
                            minRating = if (nextUnrated) null else state.query.minRating,
                            maxRating = if (nextUnrated) null else state.query.maxRating,
                        )
                    ),
                    shouldPersistPreferences = false,
                    needsRequery = true,
                    debounceQuery = false,
                )
            }

            ZenCollectionAction.OnToggleHasComment -> {
                val nextHasComment = if (state.query.hasComment == true) null else true
                ZenLocalActionReduction(
                    state = state.withUpdatedQueryOnly(state.query.copy(hasComment = nextHasComment)),
                    shouldPersistPreferences = false,
                    needsRequery = true,
                    debounceQuery = false,
                )
            }

            is ZenCollectionAction.OnChangeYear -> {
                ZenLocalActionReduction(
                    state = state.withUpdatedQueryOnly(
                        state.query.copy(
                            year = action.year,
                            yearStart = null,
                            yearEnd = null,
                        )
                    ),
                    shouldPersistPreferences = false,
                    needsRequery = true,
                    debounceQuery = false,
                )
            }

            is ZenCollectionAction.OnChangeYearRange -> {
                ZenLocalActionReduction(
                    state = state.withUpdatedQueryOnly(
                        state.query.copy(
                            year = null,
                            yearStart = action.startYear,
                            yearEnd = action.endYear,
                        )
                    ),
                    shouldPersistPreferences = false,
                    needsRequery = true,
                    debounceQuery = false,
                )
            }

            is ZenCollectionAction.OnChangeViewMode -> ZenLocalActionReduction(
                state = state.copy(viewMode = action.viewMode),
                shouldPersistPreferences = true,
                needsRequery = false,
                debounceQuery = false,
            )

            is ZenCollectionAction.OnChangeShowRank -> ZenLocalActionReduction(
                state = state.copy(showRank = action.show),
                shouldPersistPreferences = true,
                needsRequery = false,
                debounceQuery = false,
            )

            is ZenCollectionAction.OnChangeShowComment -> ZenLocalActionReduction(
                state = state.copy(showComment = action.show),
                shouldPersistPreferences = true,
                needsRequery = false,
                debounceQuery = false,
            )

            is ZenCollectionAction.OnChangeShowTags -> ZenLocalActionReduction(
                state = state.copy(showTags = action.show),
                shouldPersistPreferences = true,
                needsRequery = false,
                debounceQuery = false,
            )

            is ZenCollectionAction.OnRemoveActiveFilter -> {
                val nextQuery = when {
                    action.key == ZenCollectionFilterKeys.KEYWORD -> state.query.copy(
                        keyword = "",
                        sortField = if (state.query.sortField == CollectionSortField.MATCH) {
                            CollectionSortField.UPDATED
                        } else {
                            state.query.sortField
                        },
                    )
                    action.key == ZenCollectionFilterKeys.RATING -> state.query.copy(
                        minRating = null,
                        maxRating = null,
                        unratedOnly = false,
                    )
                    action.key == ZenCollectionFilterKeys.GLOBAL_SCORE -> state.query.copy(
                        minGlobalScore = null,
                        maxGlobalScore = null,
                    )
                    action.key == ZenCollectionFilterKeys.HAS_COMMENT -> state.query.copy(
                        hasComment = null,
                    )
                    action.key == ZenCollectionFilterKeys.YEAR -> state.query.copy(
                        year = null,
                        yearStart = null,
                        yearEnd = null,
                        decade = null,
                    )
                    action.key.startsWith(ZenCollectionFilterKeys.TAG_PREFIX) -> {
                        val tag = action.key.removePrefix(ZenCollectionFilterKeys.TAG_PREFIX)
                        state.query.copy(
                            selectedTags = state.query.selectedTags.filterNot { it == tag }.toImmutableList()
                        )
                    }
                    else -> state.query
                }
                ZenLocalActionReduction(
                    state = state.withUpdatedQueryOnly(nextQuery),
                    shouldPersistPreferences = false,
                    needsRequery = true,
                    debounceQuery = false,
                )
            }

            ZenCollectionAction.OnClearAllFilters -> {
                val cleared = state.query.copy(
                    keyword = "",
                    selectedTags = persistentListOf(),
                    selectedMetaTags = persistentListOf(),
                    minRating = null,
                    maxRating = null,
                    unratedOnly = false,
                    minGlobalScore = null,
                    maxGlobalScore = null,
                    hasComment = null,
                    year = null,
                    yearStart = null,
                    yearEnd = null,
                    decade = null,
                    sortField = if (state.query.sortField == CollectionSortField.MATCH) {
                        CollectionSortField.UPDATED
                    } else {
                        state.query.sortField
                    },
                )
                ZenLocalActionReduction(
                    state = state.withUpdatedQueryOnly(cleared),
                    shouldPersistPreferences = false,
                    needsRequery = true,
                    debounceQuery = false,
                )
            }

            is ZenCollectionAction.OnApplySheetFilters -> {
                val mergedQuery = action.query.copy(
                    subjectType = state.subjectType,
                    collectionType = state.collectionType,
                    keyword = state.query.keyword,
                    sortField = state.query.sortField,
                    sortDirection = state.query.sortDirection,
                )
                ZenLocalActionReduction(
                    state = state.copy(
                        viewMode = action.viewMode,
                        showRank = action.showRank,
                        showComment = action.showComment,
                        showTags = action.showTags,
                    ).withUpdatedQueryOnly(mergedQuery),
                    shouldPersistPreferences = true,
                    needsRequery = true,
                    debounceQuery = false,
                )
            }

            ZenCollectionAction.OnResetSheetFilters -> {
                val reset = ComposeCollectionQuery(
                    subjectType = state.subjectType,
                    collectionType = state.collectionType,
                )
                ZenLocalActionReduction(
                    state = state.withUpdatedQueryOnly(reset),
                    shouldPersistPreferences = true,
                    needsRequery = true,
                    debounceQuery = false,
                )
            }

            is ZenCollectionAction.EnsureLoaded,
            is ZenCollectionAction.OnRefresh,
            is ZenCollectionAction.OnChangeSubjectType,
            is ZenCollectionAction.OnChangeCollectionType,
            -> ZenLocalActionReduction(
                state = state,
                shouldPersistPreferences = false,
                needsRequery = false,
                debounceQuery = false,
            )
        }
    }

    /**
     * 执行纯本地动作归约并同步重算列表（同步向后兼容入口）。
     *
     * @param state 当前收藏状态。
     * @param action 用户交互动作。
     * @return 更新后的状态与 `shouldPersistPreferences` 标记。
     */
    fun reduceLocalAction(
        state: ComposeZenCollectionState,
        action: ZenCollectionAction,
    ): Pair<ComposeZenCollectionState, Boolean> {
        val reduction = reduceLocalActionImmediate(state, action)
        val nextState = if (reduction.needsRequery) {
            reduction.state.withRecomputedQuery(reduction.state.query)
        } else {
            reduction.state
        }
        return nextState to reduction.shouldPersistPreferences
    }

    private fun ComposeZenCollectionState.withUpdatedQueryOnly(
        newQuery: ComposeCollectionQuery,
    ): ComposeZenCollectionState {
        val normalized = newQuery.copy(
            subjectType = subjectType,
            collectionType = collectionType,
        )
        return copy(query = normalized)
    }

    private fun ComposeZenCollectionState.withRecomputedQuery(
        newQuery: ComposeCollectionQuery,
    ): ComposeZenCollectionState {
        val normalized = newQuery.copy(
            subjectType = subjectType,
            collectionType = collectionType,
        )
        val filtered = CollectionFilterEngine.query(rawSnapshotItems, normalized).toImmutableList()
        return copy(
            query = normalized,
            filteredItems = filtered,
        )
    }

    @SortDirection
    private fun defaultDirectionFor(@CollectionSortField sortField: String): Int = when (sortField) {
        CollectionSortField.TITLE,
        CollectionSortField.RANK,
        -> SortDirection.ASC
        else -> SortDirection.DESC
    }

    companion object {
        /**
         * 关键词连续输入时的默认后台检索防抖时长（毫秒）。
         */
        const val DEFAULT_KEYWORD_DEBOUNCE_MS = 120L
    }
}
