package top.xihale.bangumi.mini.features.user.collection

import kotlin.coroutines.cancellation.CancellationException
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.xihale.bangumi.mini.shared.core.types.CollectionEpisodeType
import top.xihale.bangumi.mini.shared.core.types.CollectionSortField
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.EpisodeType
import top.xihale.bangumi.mini.shared.core.types.SortDirection
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CachePolicy
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.core.utils.toUiError
import top.xihale.bangumi.mini.shared.data.cache.CacheKey
import top.xihale.bangumi.mini.shared.data.cache.CacheOptions
import top.xihale.bangumi.mini.shared.data.cache.MultiLevelCache
import top.xihale.bangumi.mini.shared.data.cache.getJson
import top.xihale.bangumi.mini.shared.data.cache.putJson
import top.xihale.bangumi.mini.shared.data.manager.app.AppEvent
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.model.collection.CollectionFilterEngine
import top.xihale.bangumi.mini.shared.data.model.collection.CollectionSnapshotIndex
import top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionFacets
import top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionQuery
import top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionSnapshot
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectProgressParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.repository.CollectionRepository
import top.xihale.bangumi.mini.shared.data.repository.SubjectRepository
import top.xihale.bangumi.mini.shared.ui.view.zen.canIncrementSubjectProgress

/**
 * 活跃筛选胶囊键前缀常量，用于统一生成与解析 [ZenCollectionAction.OnRemoveActiveFilter]。
 */
object ZenCollectionFilterKeys {
    const val KEYWORD = "keyword"
    const val RATING = "rating"
    const val GLOBAL_SCORE = "global_score"
    const val HAS_COMMENT = "has_comment"
    const val YEAR = "year"
    const val VISIBILITY = "visibility"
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
 * 收藏控制器在 MVI `intent` 事务上下文内读写状态的回调接口。
 */
interface ZenCollectionIntentScope {
    /**
     * 读取当前最新的收藏视图状态。
     */
    val collectionState: ComposeZenCollectionState

    /**
     * 原子更新收藏视图状态。
     *
     * @param transform 基于最新收藏状态生成新状态的纯函数。
     */
    suspend fun reduceCollection(
        transform: (ComposeZenCollectionState) -> ComposeZenCollectionState,
    )

    /**
     * 切换条目类型维度时原子更新收藏状态，允许宿主同步更新关联状态字段（如 `selectedSubjectType`）。
     *
     * @param subjectType 目标条目类型，取值见 [SubjectType]。
     * @param transform 基于最新收藏状态生成重置后状态的纯函数。
     */
    suspend fun reduceSubjectTypeChange(
        @SubjectType subjectType: Int,
        transform: (ComposeZenCollectionState) -> ComposeZenCollectionState,
    ) {
        reduceCollection(transform)
    }

    /**
     * 切换收藏状态维度时原子更新收藏状态，允许宿主同步更新关联状态字段（如 `selectedCollectType`）。
     *
     * @param collectionType 目标收藏状态，取值见 [CollectionType]。
     * @param transform 基于最新收藏状态生成重置后状态的纯函数。
     */
    suspend fun reduceCollectionTypeChange(
        @CollectionType collectionType: Int,
        transform: (ComposeZenCollectionState) -> ComposeZenCollectionState,
    ) {
        reduceCollection(transform)
    }
}

/**
 * 收藏控制器与宿主 ViewModel 之间的编排桥接配置。
 *
 * @param scope 宿主协程作用域（通常为 `viewModelScope`）。
 * @param dispatchIntent 在宿主 MVI `intent` 事务中执行状态读写与归约的调度函数。
 * @param resolveUsername 解析待加载目标用户名；返回空字符串表示跳过本次加载。
 * @param isMyCollection 判断目标用户名是否为当前登录用户本人收藏。
 * @param shouldHandleSubjectUpdate 判断当前是否应响应全局 [AppEvent.SubjectUpdated] 事件。
 * @param onDimensionChanged 切换条目类型或收藏状态后的可选附加回调（如持久化页面缓存）。
 * @param onShowToast 行内进度提交失败时展示错误提示的回调。
 * @param onPromptCompletion 行内进度推进至最终话/章/卷后打开完成确认弹窗的回调。
 */
class ZenCollectionHost(
    val scope: CoroutineScope,
    val dispatchIntent: (suspend ZenCollectionIntentScope.() -> Unit) -> Unit,
    val resolveUsername: (requestedUsername: String?) -> String,
    val isMyCollection: (username: String) -> Boolean,
    val shouldHandleSubjectUpdate: () -> Boolean = { true },
    val onDimensionChanged: (() -> Unit)? = null,
    val onShowToast: ((Throwable) -> Unit)? = null,
    val onPromptCompletion: ((ComposeSubject) -> Unit)? = null,
)

/**
 * 共享的 Zen 收藏业务控制器，集中处理偏好持久化、快照拉取、后台预计算索引检索与异步任务编排。
 *
 * 通过组合方式供 `ProfileViewModel` 与 `UserViewModel` 共同调用，避免跨模块重复实现筛选、事件监听与任务调度逻辑。
 *
 * @param subjectRepository 条目与收藏快照仓库。
 * @param multiLevelCache 用于持久化展示与排序偏好的多级缓存。
 * @param collectionRepository 收藏与剧集/书籍进度提交仓库，传入后启用本人收藏卡片的行内 `+1` 能力。
 * @param personalStateStore 全局个人数据状态总线，用于在进度提交后同步追番页与收藏列表。
 * @param computeDispatcher 执行索引构建、分面提取与检索排序的计算调度器，默认 [Dispatchers.Default]。
 * @param keywordDebounceMs 关键词输入后台检索防抖时长（毫秒）。
 * @param ioDispatcher 执行偏好读写与快照网络/磁盘加载的 IO 调度器，默认 [Dispatchers.IO]。
 * @param progressDebounceMs 行内 `+1` 连续点击防抖提交时长（毫秒）。
 */
class ZenCollectionController(
    private val subjectRepository: SubjectRepository,
    private val multiLevelCache: MultiLevelCache,
    private val collectionRepository: CollectionRepository? = null,
    private val personalStateStore: PersonalStateStore? = null,
    val computeDispatcher: CoroutineDispatcher = Dispatchers.Default,
    val keywordDebounceMs: Long = DEFAULT_KEYWORD_DEBOUNCE_MS,
    val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    val progressDebounceMs: Long = DEFAULT_PROGRESS_DEBOUNCE_MS,
) {
    private data class PendingProgressIncrement(
        val subjectId: Long,
        val baselineSubject: ComposeSubject,
        val optimisticSubject: ComposeSubject,
        val deltaSteps: Int,
        val moveToDoing: Boolean,
        val isVolumeTracked: Boolean,
        val job: Job,
    )

    private val pendingProgressIncrements = mutableMapOf<Long, PendingProgressIncrement>()
    /**
     * 当前正在执行的收藏快照拉取任务。
     */
    var collectionJob: Job? = null
        private set

    /**
     * 当前正在执行的后台筛选排序或单条增量更新任务。
     */
    var collectionQueryJob: Job? = null
        private set

    private var collectionQuerySequence: Long = 0L
    private var cachedSnapshotKey: String = ""
    private var cachedSnapshotIndex: CollectionSnapshotIndex = CollectionSnapshotIndex.Empty

    private val prefsCacheKey = CacheKey.build(CacheNamespace.USER, "collection_zen_prefs")
    private val prefsCacheOptions = CacheOptions(
        policy = CachePolicy.CACHE_FIRST,
        scope = CacheScope.GLOBAL,
        namespace = CacheNamespace.USER,
        ttlMs = 0L,
        staleTtlMs = 0L,
    )

    /**
     * 在 [ioDispatcher] 上加载持久化展示与排序偏好并回填到宿主状态；若已有快照条目则自动触发一次后台重排。
     *
     * @param host 宿主 ViewModel 提供的编排桥接配置。
     */
    fun hydratePreferences(host: ZenCollectionHost): Job = host.scope.launch(ioDispatcher) {
        val prefs = loadPreferences()
        host.dispatchIntent {
            val updated = applyPreferencesImmediate(collectionState, prefs)
            reduceCollection { updated }
            if (updated.rawSnapshotItems.isNotEmpty()) {
                scheduleQuery(
                    host = host,
                    collectionState = updated,
                    debounce = false,
                )
            }
        }
    }

    /**
     * 监听全局事件流中的 [AppEvent.SubjectUpdated]，按 [ZenCollectionHost.shouldHandleSubjectUpdate] 过滤后增量同步当前快照。
     *
     * @param host 宿主 ViewModel 提供的编排桥接配置。
     * @param events 全局个人数据事件流。
     */
    fun observeSubjectUpdates(
        host: ZenCollectionHost,
        events: Flow<AppEvent>,
    ): Job = events
        .filterIsInstance<AppEvent.SubjectUpdated>()
        .onEach { event ->
            if (host.shouldHandleSubjectUpdate()) {
                handleSubjectUpdated(host = host, updated = event.data)
            }
        }
        .launchIn(host.scope)

    /**
     * 统一分发并编排 Zen 收藏交互动作（加载、刷新、维度切换、本地筛选排序及偏好落盘）。
     *
     * @param host 宿主 ViewModel 提供的编排桥接配置。
     * @param action 用户触发的收藏交互动作。
     */
    fun handleAction(
        host: ZenCollectionHost,
        action: ZenCollectionAction,
    ) {
        when (action) {
            is ZenCollectionAction.EnsureLoaded -> loadCollection(
                host = host,
                username = action.username,
                forceRefresh = false,
                skipIfLoaded = true,
            )

            is ZenCollectionAction.OnRefresh -> loadCollection(
                host = host,
                username = action.username,
                forceRefresh = action.forceRefresh,
                skipIfLoaded = false,
            )

            is ZenCollectionAction.OnChangeSubjectType -> host.dispatchIntent {
                resetWorkers()
                reduceSubjectTypeChange(action.subjectType) { currentState ->
                    resetSnapshotForDimensionChange(
                        state = currentState,
                        subjectType = action.subjectType,
                    )
                }
                host.onDimensionChanged?.invoke()
                loadCollection(
                    host = host,
                    username = null,
                    forceRefresh = false,
                    skipIfLoaded = false,
                )
            }

            is ZenCollectionAction.OnChangeCollectionType -> host.dispatchIntent {
                resetWorkers()
                reduceCollectionTypeChange(action.collectionType) { currentState ->
                    resetSnapshotForDimensionChange(
                        state = currentState,
                        collectionType = action.collectionType,
                    )
                }
                host.onDimensionChanged?.invoke()
                loadCollection(
                    host = host,
                    username = null,
                    forceRefresh = false,
                    skipIfLoaded = false,
                )
            }

            is ZenCollectionAction.OnIncrementProgress -> handleIncrementProgress(
                host = host,
                subject = action.subject,
                moveToDoing = action.moveToDoing,
            )

            else -> host.dispatchIntent {
                val reduction = reduceLocalActionImmediate(collectionState, action)
                reduceCollection { reduction.state }
                if (reduction.shouldPersistPreferences) {
                    val prefs = reduction.state.toPreferences()
                    host.scope.launch(ioDispatcher) {
                        savePreferences(prefs)
                    }
                }
                if (reduction.needsRequery) {
                    scheduleQuery(
                        host = host,
                        collectionState = reduction.state,
                        debounce = reduction.debounceQuery,
                    )
                }
            }
        }
    }

    /**
     * 异步加载指定用户的收藏快照，负责 `skipIfLoaded` 门控、取消前序在途任务、后台预计算索引与陈旧键拒绝。
     *
     * @param host 宿主 ViewModel 提供的编排桥接配置。
     * @param username 请求加载的用户名，传 `null` 时由 [ZenCollectionHost.resolveUsername] 解析默认目标用户。
     * @param forceRefresh 是否强制跳过增量状态执行全量刷新。
     * @param skipIfLoaded 当前维度已加载成功且无错误时是否跳过重复请求。
     */
    fun loadCollection(
        host: ZenCollectionHost,
        username: String? = null,
        forceRefresh: Boolean = false,
        skipIfLoaded: Boolean = false,
    ) {
        host.dispatchIntent {
            val targetUsername = host.resolveUsername(username)
            if (targetUsername.isBlank()) return@dispatchIntent
            val current = collectionState
            val subjectType = current.subjectType
            val collectionType = current.collectionType
            val targetKey = ComposeZenCollectionState.snapshotKey(targetUsername, subjectType, collectionType)

            if (skipIfLoaded && current.loadedKey == targetKey && current.uiError == null) {
                return@dispatchIntent
            }

            val hasData = current.loadedKey == targetKey && current.rawSnapshotItems.isNotEmpty()
            reduceCollection { state ->
                state.copy(
                    isLoading = !forceRefresh && !hasData,
                    isRefreshing = forceRefresh || hasData,
                    uiError = null,
                )
            }

            collectionJob?.cancel()
            collectionQueryJob?.cancel()
            val loadSeq = ++collectionQuerySequence
            val initialQuery = collectionState.query

            collectionJob = host.scope.launch(ioDispatcher) {
                val result = fetchSnapshot(
                    username = targetUsername,
                    isMyCollection = host.isMyCollection(targetUsername),
                    subjectType = subjectType,
                    collectionType = collectionType,
                    forceRefresh = forceRefresh,
                )
                result
                    .onSuccess { snapshot ->
                        val prepared = prepareSnapshot(
                            snapshot = snapshot,
                            query = initialQuery,
                            subjectType = subjectType,
                            collectionType = collectionType,
                        )
                        host.dispatchIntent {
                            val currentState = collectionState
                            val currentKey = ComposeZenCollectionState.snapshotKey(
                                targetUsername,
                                currentState.subjectType,
                                currentState.collectionType,
                            )
                            if (currentKey != targetKey) return@dispatchIntent
                            val queryStillCurrent = loadSeq == collectionQuerySequence
                            cachedSnapshotKey = targetKey
                            cachedSnapshotIndex = prepared.index
                            val updatedState = applyPreparedSnapshot(
                                state = currentState,
                                snapshot = snapshot,
                                prepared = prepared,
                                key = targetKey,
                                applyFiltered = queryStillCurrent,
                            )
                            reduceCollection { updatedState }
                            if (!queryStillCurrent) {
                                scheduleQuery(
                                    host = host,
                                    collectionState = updatedState,
                                    debounce = false,
                                )
                            }
                        }
                    }
                    .onFailure { error ->
                        host.dispatchIntent {
                            val currentState = collectionState
                            val currentKey = ComposeZenCollectionState.snapshotKey(
                                targetUsername,
                                currentState.subjectType,
                                currentState.collectionType,
                            )
                            if (currentKey != targetKey) return@dispatchIntent
                            reduceCollection { state ->
                                state.copy(
                                    isLoading = false,
                                    isRefreshing = false,
                                    uiError = error.toUiError(),
                                )
                            }
                        }
                    }
            }
        }
    }

    /**
     * 在 [computeDispatcher] 上以单条增量更新方式同步全局条目变更，并取消在途的旧检索任务。
     *
     * @param host 宿主 ViewModel 提供的编排桥接配置。
     * @param updated 发生变更的最新条目数据。
     */
    fun handleSubjectUpdated(
        host: ZenCollectionHost,
        updated: ComposeSubject,
    ) {
        host.dispatchIntent {
            val current = collectionState
            if (current.rawSnapshotItems.isEmpty() || updated.id <= 0L) return@dispatchIntent
            if (updated.id in pendingProgressIncrements) return@dispatchIntent
            val targetKey = current.loadedKey
            val indexSnapshot = if (cachedSnapshotKey == targetKey && cachedSnapshotIndex.size == current.rawSnapshotItems.size) {
                if (updated.id !in cachedSnapshotIndex) return@dispatchIntent
                cachedSnapshotIndex
            } else {
                null
            }

            collectionQueryJob?.cancel()
            val requestSeq = ++collectionQuerySequence
            val rawItems = current.rawSnapshotItems
            val subjectType = current.subjectType
            val collectionType = current.collectionType
            val targetQuery = current.query

            collectionQueryJob = host.scope.launch(computeDispatcher) {
                val prepared = prepareSubjectUpdate(
                    existingIndex = indexSnapshot,
                    rawItems = rawItems,
                    updated = updated,
                    subjectType = subjectType,
                    collectionType = collectionType,
                    query = targetQuery,
                ) ?: return@launch

                host.dispatchIntent {
                    if (requestSeq != collectionQuerySequence || collectionState.loadedKey != targetKey) {
                        return@dispatchIntent
                    }
                    cachedSnapshotKey = targetKey
                    cachedSnapshotIndex = prepared.index
                    reduceCollection { state ->
                        applyPreparedSubjectUpdate(
                            state = state,
                            prepared = prepared,
                        )
                    }
                }
            }
        }
    }

    /**
     * 取消所有在途的快照加载与后台筛选任务，递增查询序列号并清空内存索引缓存。
     */
    fun resetWorkers() {
        collectionJob?.cancel()
        collectionQueryJob?.cancel()
        collectionQuerySequence += 1L
        cachedSnapshotKey = ""
        cachedSnapshotIndex = CollectionSnapshotIndex.Empty
    }

    /**
     * 切换条目类型或收藏状态维度时，重置 6 项快照关联字段（原始列表、过滤列表、分面、分片标记、错误文案与加载键）。
     *
     * @param state 当前收藏状态。
     * @param subjectType 目标条目类型，取值见 [SubjectType]，默认保持当前值。
     * @param collectionType 目标收藏状态，取值见 [CollectionType]，默认保持当前值。
     */
    fun resetSnapshotForDimensionChange(
        state: ComposeZenCollectionState,
        @SubjectType subjectType: Int = state.subjectType,
        @CollectionType collectionType: Int = state.collectionType,
    ): ComposeZenCollectionState = state.copy(
        subjectType = subjectType,
        collectionType = collectionType,
        rawSnapshotItems = persistentListOf(),
        filteredItems = persistentListOf(),
        facets = ComposeCollectionFacets.Empty,
        isPartial = false,
        uiError = null,
        loadedKey = "",
    )

    /**
     * 在 [computeDispatcher] 上执行收藏筛选与排序，使用单调递增序列号与快照键防止陈旧结果覆盖新状态。
     *
     * @param host 宿主 ViewModel 提供的编排桥接配置。
     * @param collectionState 发起查询时的收藏状态快照。
     * @param debounce 是否启用短防抖（关键词连续输入时为 `true`）。
     */
    private fun scheduleQuery(
        host: ZenCollectionHost,
        collectionState: ComposeZenCollectionState,
        debounce: Boolean,
    ) {
        collectionQueryJob?.cancel()
        val requestSeq = ++collectionQuerySequence
        val targetKey = collectionState.loadedKey
        val targetQuery = collectionState.query
        val rawItems = collectionState.rawSnapshotItems

        if (rawItems.isEmpty()) {
            host.dispatchIntent {
                if (requestSeq != collectionQuerySequence || this.collectionState.loadedKey != targetKey) {
                    return@dispatchIntent
                }
                reduceCollection { state ->
                    state.copy(filteredItems = persistentListOf())
                }
            }
            return
        }

        val indexSnapshot = if (cachedSnapshotKey == targetKey && cachedSnapshotIndex.size == rawItems.size) {
            cachedSnapshotIndex
        } else {
            null
        }
        collectionQueryJob = host.scope.launch(computeDispatcher) {
            if (debounce && keywordDebounceMs > 0L) {
                delay(keywordDebounceMs)
            }
            val (activeIndex, filtered) = computeQuery(
                existingIndex = indexSnapshot,
                rawItems = rawItems,
                query = targetQuery,
            )
            host.dispatchIntent {
                if (requestSeq != collectionQuerySequence || this.collectionState.loadedKey != targetKey) {
                    return@dispatchIntent
                }
                cachedSnapshotKey = targetKey
                cachedSnapshotIndex = activeIndex
                reduceCollection { state ->
                    state.copy(filteredItems = filtered)
                }
            }
        }
    }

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
        uiError = null,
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
                    action.key == ZenCollectionFilterKeys.VISIBILITY -> state.query.copy(
                        isPrivate = null,
                        includePrivate = true,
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
                    isPrivate = null,
                    includePrivate = true,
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
            is ZenCollectionAction.OnIncrementProgress,
            -> ZenLocalActionReduction(
                state = state,
                shouldPersistPreferences = false,
                needsRequery = false,
                debounceQuery = false,
            )
        }
    }

    /**
     * 在本人收藏卡片上执行乐观 `+1` 更新，并按条目 ID 合并连续点击后防抖提交至服务端。
     *
     * @param host 宿主 ViewModel 提供的编排桥接配置。
     * @param subject 用户点击 `+1` 的条目数据。
     * @param moveToDoing 提交进度前是否先将条目标记为在看/在读。
     */
    private fun handleIncrementProgress(
        host: ZenCollectionHost,
        subject: ComposeSubject,
        moveToDoing: Boolean,
    ) {
        val repo = collectionRepository ?: return
        host.dispatchIntent {
            val currentSubject = collectionState.rawSnapshotItems.firstOrNull { it.id == subject.id } ?: subject
            if (!canIncrementSubjectProgress(currentSubject)) return@dispatchIntent

            val isVolumeTracked = currentSubject.type == SubjectType.BOOK &&
                (currentSubject.volumes > 0 || currentSubject.interest.volStatus > 0)
            val currentCount = if (isVolumeTracked) {
                currentSubject.interest.volStatus
            } else {
                currentSubject.interest.epStatus
            }
            val totalCount = if (isVolumeTracked) {
                currentSubject.volumes
            } else {
                currentSubject.eps
            }
            val nextCount = if (totalCount > 0) {
                (currentCount + 1).coerceAtMost(totalCount)
            } else {
                currentCount + 1
            }
            if (nextCount <= currentCount) return@dispatchIntent

            val existing = pendingProgressIncrements[subject.id]
            existing?.job?.cancel()
            val baselineSubject = existing?.baselineSubject ?: currentSubject
            val effectiveMoveToDoing = (existing?.moveToDoing ?: false) || moveToDoing
            val nextType = if (effectiveMoveToDoing) {
                CollectionType.DOING
            } else {
                currentSubject.interest.type
            }
            val optimisticInterest = if (isVolumeTracked) {
                currentSubject.interest.copy(type = nextType, volStatus = nextCount)
            } else {
                currentSubject.interest.copy(type = nextType, epStatus = nextCount)
            }
            val optimisticSubject = currentSubject.copy(interest = optimisticInterest)
            val totalSteps = (existing?.deltaSteps ?: 0) + 1

            reduceCollection { state ->
                state.replaceSubjectInPlace(optimisticSubject)
            }

            val commitJob = host.scope.launch(ioDispatcher) {
                if (progressDebounceMs > 0L) {
                    delay(progressDebounceMs)
                }
                commitPendingProgress(
                    host = host,
                    collectionRepository = repo,
                    subjectId = subject.id,
                )
            }
            pendingProgressIncrements[subject.id] = PendingProgressIncrement(
                subjectId = subject.id,
                baselineSubject = baselineSubject,
                optimisticSubject = optimisticSubject,
                deltaSteps = totalSteps,
                moveToDoing = effectiveMoveToDoing,
                isVolumeTracked = isVolumeTracked,
                job = commitJob,
            )
        }
    }

    private suspend fun commitPendingProgress(
        host: ZenCollectionHost,
        collectionRepository: CollectionRepository,
        subjectId: Long,
    ) {
        val activeJob = currentCoroutineContext()[Job]
        val pending = pendingProgressIncrements[subjectId] ?: return
        if (pending.job !== activeJob) return

        val commitResult = runCatching {
            if (pending.baselineSubject.type == SubjectType.BOOK) {
                if (pending.moveToDoing) {
                    submitMoveToDoing(
                        collectionRepository = collectionRepository,
                        subjectId = subjectId,
                        baselineSubject = pending.baselineSubject,
                    )
                }
                val param = if (pending.isVolumeTracked) {
                    CollectionSubjectProgressParam(volStatus = pending.optimisticSubject.interest.volStatus)
                } else {
                    CollectionSubjectProgressParam(epStatus = pending.optimisticSubject.interest.epStatus)
                }
                collectionRepository.submitUpdateSubjectProgress(subjectId, param).getOrThrow()
                pending.optimisticSubject
            } else {
                val cachedMainEpisodes = reusableMainEpisodes(
                    subject = pending.baselineSubject,
                    requiredUnwatched = pending.deltaSteps,
                )
                val episodes = if (cachedMainEpisodes != null) {
                    if (pending.moveToDoing) {
                        submitMoveToDoing(
                            collectionRepository = collectionRepository,
                            subjectId = subjectId,
                            baselineSubject = pending.baselineSubject,
                        )
                    }
                    cachedMainEpisodes
                } else if (pending.moveToDoing) {
                    coroutineScope {
                        val updateCollectionDeferred = async {
                            submitMoveToDoing(
                                collectionRepository = collectionRepository,
                                subjectId = subjectId,
                                baselineSubject = pending.baselineSubject,
                            )
                        }
                        val episodesDeferred = async {
                            subjectRepository.fetchSubjectAllEpisodes(
                                subjectId = subjectId,
                                type = EpisodeType.TYPE_MAIN,
                            ).getOrThrow()
                        }
                        updateCollectionDeferred.await()
                        episodesDeferred.await()
                    }
                } else {
                    subjectRepository.fetchSubjectAllEpisodes(
                        subjectId = subjectId,
                        type = EpisodeType.TYPE_MAIN,
                    ).getOrThrow()
                }
                val unwatched = episodes
                    .filter { it.collection.status != CollectionEpisodeType.DONE }
                    .sortedBy { it.sortOrder }
                val toMark = unwatched.take(pending.deltaSteps)
                if (toMark.isEmpty()) {
                    throw IllegalStateException("No unwatched episodes available for subject $subjectId")
                }
                collectionRepository.submitUpdateUserEpisode(
                    subjectId = subjectId,
                    episodes = toMark,
                    type = CollectionEpisodeType.DONE,
                ).getOrThrow()
                val markedIds = toMark.mapTo(HashSet(toMark.size)) { it.id }
                val updatedEpisodes = episodes.map { ep ->
                    if (ep.id in markedIds) {
                        ep.copy(collection = ep.collection.copy(status = CollectionEpisodeType.DONE))
                    } else {
                        ep
                    }
                }.toImmutableList()
                val watchedCount = updatedEpisodes.count { it.collection.status == CollectionEpisodeType.DONE }
                pending.optimisticSubject.copy(
                    interest = pending.optimisticSubject.interest.copy(epStatus = watchedCount),
                    episodes = updatedEpisodes,
                )
            }
        }

        commitResult
            .onSuccess { committedSubject ->
                host.dispatchIntent {
                    if (pendingProgressIncrements[subjectId]?.job !== activeJob) return@dispatchIntent
                    pendingProgressIncrements.remove(subjectId)
                    cachedSnapshotKey = ""
                    cachedSnapshotIndex = CollectionSnapshotIndex.Empty
                    reduceCollection { state ->
                        state.replaceSubjectInPlace(committedSubject)
                    }
                    personalStateStore?.emitSubjectUpdated(
                        id = subjectId,
                        data = committedSubject,
                        isMutation = true,
                    )
                    personalStateStore?.emitUpdateTrackingSuccess(
                        id = subjectId,
                        source = COLLECTION_EVENT_SOURCE,
                    )
                    if (hasReachedFinalProgress(committedSubject, pending.baselineSubject, pending.isVolumeTracked)) {
                        host.onPromptCompletion?.invoke(committedSubject)
                    }
                }
            }
            .onFailure { error ->
                if (error is CancellationException) throw error
                host.dispatchIntent {
                    if (pendingProgressIncrements[subjectId]?.job !== activeJob) return@dispatchIntent
                    pendingProgressIncrements.remove(subjectId)
                    reduceCollection { state ->
                        state.replaceSubjectInPlace(pending.baselineSubject)
                    }
                    host.onShowToast?.invoke(error)
                }
            }
    }

    /**
     * 检查条目的基线状态中是否已缓存足够的本篇未看剧集，可直接复用以避免重复网络拉取。
     *
     * @param subject 待提交进度更新的条目基线数据。
     * @param requiredUnwatched 本次提交需要标记为已看的未看本篇剧集数量。
     */
    private fun reusableMainEpisodes(
        subject: ComposeSubject,
        requiredUnwatched: Int,
    ): List<ComposeEpisode>? {
        val mainEpisodes = subject.episodes.filter { it.episodeType == EpisodeType.TYPE_MAIN }
        if (mainEpisodes.isEmpty()) return null
        val unwatchedCount = mainEpisodes.count { it.collection.status != CollectionEpisodeType.DONE }
        return mainEpisodes.takeIf { unwatchedCount >= requiredUnwatched }
    }

    /**
     * 提交将条目收藏状态切换为在看/在读的请求，保留条目原有评分、吐槽、标签与私密设置。
     *
     * @param collectionRepository 收藏仓储接口。
     * @param subjectId 目标条目 ID。
     * @param baselineSubject 变更前的条目基线数据。
     */
    private suspend fun submitMoveToDoing(
        collectionRepository: CollectionRepository,
        subjectId: Long,
        baselineSubject: ComposeSubject,
    ) {
        val baseInterest = baselineSubject.interest
        collectionRepository.submitUpdateSubjectCollection(
            subjectId = subjectId,
            update = CollectionSubjectParam(
                type = CollectionType.DOING,
                rate = baseInterest.rate.takeIf { it > 0 },
                comment = baseInterest.comment,
                tags = baseInterest.tags,
                isPrivate = baseInterest.isPrivate,
            ),
        ).getOrThrow()
    }

    private fun hasReachedFinalProgress(
        committedSubject: ComposeSubject,
        baselineSubject: ComposeSubject,
        isVolumeTracked: Boolean,
    ): Boolean {
        if (committedSubject.interest.type == CollectionType.DONE) return false
        if (committedSubject.type == SubjectType.BOOK) {
            return if (isVolumeTracked) {
                committedSubject.volumes > 0 &&
                    committedSubject.interest.volStatus >= committedSubject.volumes &&
                    baselineSubject.interest.volStatus < committedSubject.volumes
            } else {
                committedSubject.eps > 0 &&
                    committedSubject.interest.epStatus >= committedSubject.eps &&
                    baselineSubject.interest.epStatus < committedSubject.eps
            }
        }
        val mainEps = committedSubject.episodes.filter { it.episodeType == EpisodeType.TYPE_MAIN }
        if (mainEps.isNotEmpty() && mainEps.all { it.collection.status == CollectionEpisodeType.DONE }) {
            return true
        }
        return committedSubject.eps > 0 &&
            committedSubject.interest.epStatus >= committedSubject.eps &&
            baselineSubject.interest.epStatus < committedSubject.eps
    }

    private fun ComposeZenCollectionState.replaceSubjectInPlace(
        replacement: ComposeSubject,
    ): ComposeZenCollectionState {
        val nextRaw = rawSnapshotItems.replaceById(replacement)
        val nextFiltered = filteredItems.replaceById(replacement)
        if (nextRaw === rawSnapshotItems && nextFiltered === filteredItems) return this
        return copy(
            rawSnapshotItems = nextRaw,
            filteredItems = nextFiltered,
        )
    }

    private fun ImmutableList<ComposeSubject>.replaceById(
        replacement: ComposeSubject,
    ): ImmutableList<ComposeSubject> {
        val index = indexOfFirst { it.id == replacement.id }
        if (index < 0) return this
        return toMutableList().apply { set(index, replacement) }.toImmutableList()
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

        /**
         * 行内 `+1` 进度连续点击时的默认防抖提交时长（毫秒）。
         */
        const val DEFAULT_PROGRESS_DEBOUNCE_MS = 600L

        private const val COLLECTION_EVENT_SOURCE = "zen_collection_controller"
    }
}
