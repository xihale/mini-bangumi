package top.xihale.bangumi.mini.features.user.collection

import kotlin.coroutines.cancellation.CancellationException
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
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
 * 共享的 Zen 收藏业务控制器，集中处理偏好持久化、快照拉取及即时本地检索状态推导。
 *
 * 通过组合方式供 `ProfileViewModel` 与 `UserViewModel` 共同调用，避免跨模块重复实现筛选与缓存逻辑。
 *
 * @param subjectRepository 条目与收藏快照仓库。
 * @param multiLevelCache 用于持久化展示与排序偏好的多级缓存。
 */
class ZenCollectionController(
    private val subjectRepository: SubjectRepository,
    private val multiLevelCache: MultiLevelCache,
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
     * 将持久化偏好合并到当前状态，并同步重算筛选结果。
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
     * 将服务端返回的收藏快照写入状态，同时重算分面统计与本地筛选列表。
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
        val facets = CollectionFilterEngine.extractFacets(items)
        val syncedQuery = state.query.copy(
            subjectType = state.subjectType,
            collectionType = state.collectionType,
        )
        val filtered = CollectionFilterEngine.query(items, syncedQuery).toImmutableList()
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
     * 响应全局条目更新事件，原地同步或移出受影响的收藏条目并重算分面与列表。
     *
     * @param state 当前收藏状态。
     * @param updated 更新后的条目数据。
     */
    fun applySubjectUpdate(
        state: ComposeZenCollectionState,
        updated: ComposeSubject,
    ): ComposeZenCollectionState {
        if (state.rawSnapshotItems.isEmpty() || updated.id <= 0L) return state
        val index = state.rawSnapshotItems.indexOfFirst { it.id == updated.id }
        if (index < 0) return state

        val matchesStatus = state.collectionType == CollectionType.UNKNOWN ||
            updated.interest.type == state.collectionType
        val matchesType = state.subjectType == SubjectType.UNKNOWN ||
            updated.type == state.subjectType

        val nextRaw = if (!matchesStatus || !matchesType) {
            state.rawSnapshotItems.filterNot { it.id == updated.id }.toImmutableList()
        } else {
            state.rawSnapshotItems.toMutableList().apply { this[index] = updated }.toImmutableList()
        }

        val nextFacets = CollectionFilterEngine.extractFacets(nextRaw)
        val nextFiltered = CollectionFilterEngine.query(nextRaw, state.query).toImmutableList()
        val deltaCount = nextRaw.size - state.rawSnapshotItems.size
        return state.copy(
            rawSnapshotItems = nextRaw,
            facets = nextFacets,
            filteredItems = nextFiltered,
            totalCount = (state.totalCount + deltaCount).coerceAtLeast(0),
        )
    }

    /**
     * 执行纯本地动作归约，并返回更新后的状态及是否需要持久化偏好的标记。
     *
     * 涉及网络加载的 [ZenCollectionAction.EnsureLoaded]、[ZenCollectionAction.OnRefresh]、
     * [ZenCollectionAction.OnChangeSubjectType] 与 [ZenCollectionAction.OnChangeCollectionType]
     * 由调用方 ViewModel 协调协程任务后调用 [applySnapshot]。
     *
     * @param state 当前收藏状态。
     * @param action 用户交互动作。
     * @return 更新后的状态与 `shouldPersistPreferences` 标记。
     */
    fun reduceLocalAction(
        state: ComposeZenCollectionState,
        action: ZenCollectionAction,
    ): Pair<ComposeZenCollectionState, Boolean> {
        return when (action) {
            is ZenCollectionAction.OnChangeKeyword -> {
                val nextSort = if (action.keyword.isBlank() && state.query.sortField == CollectionSortField.MATCH) {
                    CollectionSortField.UPDATED
                } else {
                    state.query.sortField
                }
                state.withRecomputedQuery(
                    state.query.copy(
                        keyword = action.keyword,
                        sortField = nextSort,
                    )
                ) to false
            }

            is ZenCollectionAction.OnChangeSortField -> {
                val defaultDirection = defaultDirectionFor(action.sortField)
                state.withRecomputedQuery(
                    state.query.copy(
                        sortField = action.sortField,
                        sortDirection = defaultDirection,
                    )
                ) to true
            }

            ZenCollectionAction.OnToggleSortDirection -> {
                val toggled = if (state.query.sortDirection == SortDirection.ASC) {
                    SortDirection.DESC
                } else {
                    SortDirection.ASC
                }
                state.withRecomputedQuery(state.query.copy(sortDirection = toggled)) to true
            }

            is ZenCollectionAction.OnChangeSortDirection -> {
                state.withRecomputedQuery(state.query.copy(sortDirection = action.sortDirection)) to true
            }

            is ZenCollectionAction.OnToggleTag -> {
                val current = state.query.selectedTags
                val nextTags = if (action.tag in current) {
                    current.filterNot { it == action.tag }.toImmutableList()
                } else {
                    (current + action.tag).toImmutableList()
                }
                state.withRecomputedQuery(state.query.copy(selectedTags = nextTags)) to false
            }

            is ZenCollectionAction.OnChangeMinRating -> {
                val safeMin = action.minRating?.takeIf { it > 0 }
                state.withRecomputedQuery(
                    state.query.copy(
                        minRating = safeMin,
                        unratedOnly = false,
                    )
                ) to false
            }

            is ZenCollectionAction.OnChangeRatingRange -> {
                state.withRecomputedQuery(
                    state.query.copy(
                        minRating = action.minRating?.takeIf { it > 0 },
                        maxRating = action.maxRating?.takeIf { it > 0 },
                        unratedOnly = false,
                    )
                ) to false
            }

            is ZenCollectionAction.OnChangeGlobalScoreRange -> {
                state.withRecomputedQuery(
                    state.query.copy(
                        minGlobalScore = action.minScore,
                        maxGlobalScore = action.maxScore,
                    )
                ) to false
            }

            ZenCollectionAction.OnToggleUnratedOnly -> {
                val nextUnrated = !state.query.unratedOnly
                state.withRecomputedQuery(
                    state.query.copy(
                        unratedOnly = nextUnrated,
                        minRating = if (nextUnrated) null else state.query.minRating,
                        maxRating = if (nextUnrated) null else state.query.maxRating,
                    )
                ) to false
            }

            ZenCollectionAction.OnToggleHasComment -> {
                val nextHasComment = if (state.query.hasComment == true) null else true
                state.withRecomputedQuery(state.query.copy(hasComment = nextHasComment)) to false
            }

            is ZenCollectionAction.OnChangeYear -> {
                state.withRecomputedQuery(
                    state.query.copy(
                        year = action.year,
                        yearStart = null,
                        yearEnd = null,
                    )
                ) to false
            }

            is ZenCollectionAction.OnChangeYearRange -> {
                state.withRecomputedQuery(
                    state.query.copy(
                        year = null,
                        yearStart = action.startYear,
                        yearEnd = action.endYear,
                    )
                ) to false
            }

            is ZenCollectionAction.OnChangeViewMode -> {
                state.copy(viewMode = action.viewMode) to true
            }

            is ZenCollectionAction.OnChangeShowRank -> {
                state.copy(showRank = action.show) to true
            }

            is ZenCollectionAction.OnChangeShowComment -> {
                state.copy(showComment = action.show) to true
            }

            is ZenCollectionAction.OnChangeShowTags -> {
                state.copy(showTags = action.show) to true
            }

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
                state.withRecomputedQuery(nextQuery) to false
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
                state.withRecomputedQuery(cleared) to false
            }

            is ZenCollectionAction.OnApplySheetFilters -> {
                val mergedQuery = action.query.copy(
                    subjectType = state.subjectType,
                    collectionType = state.collectionType,
                    keyword = state.query.keyword,
                    sortField = state.query.sortField,
                    sortDirection = state.query.sortDirection,
                )
                state.copy(
                    viewMode = action.viewMode,
                    showRank = action.showRank,
                    showComment = action.showComment,
                    showTags = action.showTags,
                ).withRecomputedQuery(mergedQuery) to true
            }

            ZenCollectionAction.OnResetSheetFilters -> {
                val reset = ComposeCollectionQuery(
                    subjectType = state.subjectType,
                    collectionType = state.collectionType,
                )
                state.withRecomputedQuery(reset) to true
            }

            is ZenCollectionAction.EnsureLoaded,
            is ZenCollectionAction.OnRefresh,
            is ZenCollectionAction.OnChangeSubjectType,
            is ZenCollectionAction.OnChangeCollectionType,
            -> state to false
        }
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
}
