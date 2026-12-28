package top.xihale.bangumi.mini.features.main.tab.profile.business

import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_collection
import top.xihale.bangumi.mini.core_resource.resources.global_friend
import top.xihale.bangumi.mini.core_resource.resources.global_index
import top.xihale.bangumi.mini.core_resource.resources.global_mono
import top.xihale.bangumi.mini.core_resource.resources.global_timeline
import top.xihale.bangumi.mini.core_resource.resources.index_my_collection
import top.xihale.bangumi.mini.core_resource.resources.index_my_create
import top.xihale.bangumi.mini.core_resource.resources.profile_bio
import top.xihale.bangumi.mini.core_resource.resources.profile_state
import top.xihale.bangumi.mini.core_resource.resources.profile_time_machine
import top.xihale.bangumi.mini.core_resource.resources.type_topic_crt
import top.xihale.bangumi.mini.core_resource.resources.type_topic_person
import top.xihale.bangumi.mini.features.user.collection.ComposeZenCollectionState
import top.xihale.bangumi.mini.features.user.collection.ZenCollectionAction
import top.xihale.bangumi.mini.features.user.collection.ZenCollectionController
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.ProfileMenu
import top.xihale.bangumi.mini.shared.core.types.ProfileTab
import top.xihale.bangumi.mini.shared.core.types.list.ListIndexType
import top.xihale.bangumi.mini.shared.core.utils.errMsg
import top.xihale.bangumi.mini.shared.data.cache.MultiLevelCache
import top.xihale.bangumi.mini.shared.data.manager.app.AppEvent
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.collection.CollectionSnapshotIndex
import top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionFacets
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.repository.SubjectRepository
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab

/**
 * 个人中心 Tab 页 ViewModel，管理标签配置及个人收藏 Zen 快照筛选与偏好持久化。
 *
 * @param subjectRepository 条目与收藏快照仓库。
 * @param multiLevelCache 用于持久化展示与排序偏好的多级缓存。
 * @param userManager 当前登录用户管理器。
 * @param personalStateStore 全局个人数据事件总线。
 */
class ProfileViewModel(
    subjectRepository: SubjectRepository,
    multiLevelCache: MultiLevelCache,
    private val userManager: UserManager,
    personalStateStore: PersonalStateStore,
) : BaseViewModel<ProfileState, ProfileSideEffect, ProfileEvent.Action>() {

    internal var collectionController = ZenCollectionController(
        subjectRepository = subjectRepository,
        multiLevelCache = multiLevelCache,
    )
    internal var collectionJob: Job? = null
    internal var collectionQueryJob: Job? = null
    private var collectionQuerySequence: Long = 0L
    private var cachedSnapshotKey: String = ""
    private var cachedSnapshotIndex: CollectionSnapshotIndex = CollectionSnapshotIndex.Empty

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val prefs = collectionController.loadPreferences()
            intent {
                val updated = collectionController.applyPreferencesImmediate(state.data.collection, prefs)
                reduceData {
                    state.copy(collection = updated)
                }
                if (updated.rawSnapshotItems.isNotEmpty()) {
                    scheduleCollectionQuery(collectionState = updated, debounce = false)
                }
            }
        }

        personalStateStore.events
            .filterIsInstance<AppEvent.SubjectUpdated>()
            .onEach { event ->
                handleSubjectUpdated(event.data)
            }
            .launchIn(viewModelScope)
    }

    override fun createInitialState() = ProfileState(
        tabs = persistentListOf(
            ComposeTextTab(ProfileTab.COLLECTION, label = Res.string.global_collection),
            ComposeTextTab(ProfileTab.MONO, label = Res.string.global_mono),
            ComposeTextTab(ProfileTab.INDEX, label = Res.string.global_index),
            ComposeTextTab(ProfileTab.FRIEND, label = Res.string.global_friend),
        ),
        topBarMenu = persistentListOf(
            ComposeTextTab(ProfileMenu.TIME_MACHINE, label = Res.string.profile_time_machine),
            ComposeTextTab(ProfileMenu.BIO, label = Res.string.profile_bio),
            ComposeTextTab(ProfileMenu.TIMELINE, label = Res.string.global_timeline),
            ComposeTextTab(ProfileMenu.STATE, label = Res.string.profile_state),
        ),
        monoTypeFilters = persistentListOf(
            ComposeTextTab(MonoType.CHARACTER, Res.string.type_topic_crt),
            ComposeTextTab(MonoType.PERSON, Res.string.type_topic_person),
        ),
        indexFilters = persistentListOf(
            ComposeTextTab(ListIndexType.USER_CREATE, Res.string.index_my_create),
            ComposeTextTab(ListIndexType.USER_COLLECTION, Res.string.index_my_collection),
        ),
    )

    override fun onEvent(event: ProfileEvent.Action) {
        when (event) {
            ProfileEvent.Action.OnRefresh -> {
                val username = userManager.userInfo.username
                if (userManager.isLogin && username.isNotBlank()) {
                    loadCollection(username = username, forceRefresh = true, skipIfLoaded = false)
                }
            }

            ProfileEvent.Action.OnLogout -> {
                viewModelScope.launch(Dispatchers.IO) {
                    userManager.logout()
                }
            }

            is ProfileEvent.Action.OnCollectionAction -> onCollectionAction(event.action)
        }
    }

    private fun onCollectionAction(action: ZenCollectionAction) {
        when (action) {
            is ZenCollectionAction.EnsureLoaded -> loadCollection(
                username = action.username,
                forceRefresh = false,
                skipIfLoaded = true,
            )

            is ZenCollectionAction.OnRefresh -> loadCollection(
                username = action.username,
                forceRefresh = action.forceRefresh,
                skipIfLoaded = false,
            )

            is ZenCollectionAction.OnChangeSubjectType -> intent {
                resetCollectionWorkers()
                reduceData {
                    state.copy(
                        collection = state.collection.copy(
                            subjectType = action.subjectType,
                            rawSnapshotItems = persistentListOf(),
                            filteredItems = persistentListOf(),
                            facets = ComposeCollectionFacets.Empty,
                            isPartial = false,
                            errorMessage = null,
                            loadedKey = "",
                        )
                    )
                }
                val username = userManager.userInfo.username
                if (userManager.isLogin && username.isNotBlank()) {
                    loadCollection(username = username, forceRefresh = false, skipIfLoaded = false)
                }
            }

            is ZenCollectionAction.OnChangeCollectionType -> intent {
                resetCollectionWorkers()
                reduceData {
                    state.copy(
                        collection = state.collection.copy(
                            collectionType = action.collectionType,
                            rawSnapshotItems = persistentListOf(),
                            filteredItems = persistentListOf(),
                            facets = ComposeCollectionFacets.Empty,
                            isPartial = false,
                            errorMessage = null,
                            loadedKey = "",
                        )
                    )
                }
                val username = userManager.userInfo.username
                if (userManager.isLogin && username.isNotBlank()) {
                    loadCollection(username = username, forceRefresh = false, skipIfLoaded = false)
                }
            }

            else -> intent {
                val reduction = collectionController.reduceLocalActionImmediate(state.data.collection, action)
                reduceData { state.copy(collection = reduction.state) }
                if (reduction.shouldPersistPreferences) {
                    val prefs = reduction.state.toPreferences()
                    viewModelScope.launch(Dispatchers.IO) {
                        collectionController.savePreferences(prefs)
                    }
                }
                if (reduction.needsRequery) {
                    scheduleCollectionQuery(
                        collectionState = reduction.state,
                        debounce = reduction.debounceQuery,
                    )
                }
            }
        }
    }

    /**
     * 在后台计算调度器上执行收藏筛选与排序，使用单调递增序列号与快照键防止陈旧结果覆盖新状态。
     *
     * @param collectionState 发起查询时的收藏状态快照。
     * @param debounce 是否启用短防抖（关键词连续输入时为 `true`）。
     */
    private fun scheduleCollectionQuery(
        collectionState: ComposeZenCollectionState,
        debounce: Boolean,
    ) {
        collectionQueryJob?.cancel()
        val requestSeq = ++collectionQuerySequence
        val targetKey = collectionState.loadedKey
        val targetQuery = collectionState.query
        val rawItems = collectionState.rawSnapshotItems

        if (rawItems.isEmpty()) {
            intent {
                if (requestSeq != collectionQuerySequence || state.data.collection.loadedKey != targetKey) {
                    return@intent
                }
                reduceData {
                    state.copy(collection = state.collection.copy(filteredItems = persistentListOf()))
                }
            }
            return
        }

        val indexSnapshot = if (cachedSnapshotKey == targetKey && cachedSnapshotIndex.size == rawItems.size) {
            cachedSnapshotIndex
        } else {
            null
        }
        val controller = collectionController
        collectionQueryJob = viewModelScope.launch(controller.computeDispatcher) {
            if (debounce && controller.keywordDebounceMs > 0L) {
                delay(controller.keywordDebounceMs)
            }
            val (activeIndex, filtered) = controller.computeQuery(
                existingIndex = indexSnapshot,
                rawItems = rawItems,
                query = targetQuery,
            )
            intent {
                if (requestSeq != collectionQuerySequence || state.data.collection.loadedKey != targetKey) {
                    return@intent
                }
                cachedSnapshotKey = targetKey
                cachedSnapshotIndex = activeIndex
                reduceData {
                    state.copy(collection = state.collection.copy(filteredItems = filtered))
                }
            }
        }
    }

    /**
     * 在后台计算调度器上以单条增量更新方式同步全局条目变更，并取消在途的旧检索任务。
     *
     * @param updated 发生变更的最新条目数据。
     */
    private fun handleSubjectUpdated(updated: ComposeSubject) = intent {
        val current = state.data.collection
        if (current.rawSnapshotItems.isEmpty() || updated.id <= 0L) return@intent
        val targetKey = current.loadedKey
        val indexSnapshot = if (cachedSnapshotKey == targetKey && cachedSnapshotIndex.size == current.rawSnapshotItems.size) {
            if (updated.id !in cachedSnapshotIndex) return@intent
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
        val controller = collectionController

        collectionQueryJob = viewModelScope.launch(controller.computeDispatcher) {
            val prepared = controller.prepareSubjectUpdate(
                existingIndex = indexSnapshot,
                rawItems = rawItems,
                updated = updated,
                subjectType = subjectType,
                collectionType = collectionType,
                query = targetQuery,
            ) ?: return@launch

            intent {
                if (requestSeq != collectionQuerySequence || state.data.collection.loadedKey != targetKey) {
                    return@intent
                }
                cachedSnapshotKey = targetKey
                cachedSnapshotIndex = prepared.index
                reduceData {
                    state.copy(
                        collection = controller.applyPreparedSubjectUpdate(
                            state = state.collection,
                            prepared = prepared,
                        )
                    )
                }
            }
        }
    }

    private fun resetCollectionWorkers() {
        collectionJob?.cancel()
        collectionQueryJob?.cancel()
        collectionQuerySequence += 1L
        cachedSnapshotKey = ""
        cachedSnapshotIndex = CollectionSnapshotIndex.Empty
    }

    /**
     * 异步加载当前登录用户的收藏快照，命中缓存后自动执行 `since` 增量同步，并在后台计算调度器构建索引与分面。
     *
     * @param username 当前登录用户名。
     * @param forceRefresh 是否强制跳过增量状态全量刷新。
     * @param skipIfLoaded 当前维度已加载成功时是否跳过重复请求。
     */
    private fun loadCollection(
        username: String,
        forceRefresh: Boolean,
        skipIfLoaded: Boolean,
    ) = intent {
        if (!userManager.isLogin || username.isBlank()) return@intent
        val subjectType = state.data.collection.subjectType
        val collectionType = state.data.collection.collectionType
        val targetKey = ComposeZenCollectionState.snapshotKey(username, subjectType, collectionType)

        if (skipIfLoaded && state.data.collection.loadedKey == targetKey && state.data.collection.errorMessage == null) {
            return@intent
        }

        val hasData = state.data.collection.loadedKey == targetKey && state.data.collection.rawSnapshotItems.isNotEmpty()
        reduceData {
            state.copy(
                collection = state.collection.copy(
                    isLoading = !forceRefresh && !hasData,
                    isRefreshing = forceRefresh || hasData,
                    errorMessage = null,
                )
            )
        }

        collectionJob?.cancel()
        collectionQueryJob?.cancel()
        val loadSeq = ++collectionQuerySequence
        val initialQuery = state.data.collection.query
        val controller = collectionController

        collectionJob = viewModelScope.launch(Dispatchers.IO) {
            val result = controller.fetchSnapshot(
                username = username,
                isMyCollection = true,
                subjectType = subjectType,
                collectionType = collectionType,
                forceRefresh = forceRefresh,
            )
            result
                .onSuccess { snapshot ->
                    val prepared = controller.prepareSnapshot(
                        snapshot = snapshot,
                        query = initialQuery,
                        subjectType = subjectType,
                        collectionType = collectionType,
                    )
                    intent {
                        val currentKey = ComposeZenCollectionState.snapshotKey(
                            username,
                            state.data.collection.subjectType,
                            state.data.collection.collectionType,
                        )
                        if (currentKey != targetKey) return@intent
                        val queryStillCurrent = loadSeq == collectionQuerySequence
                        cachedSnapshotKey = targetKey
                        cachedSnapshotIndex = prepared.index
                        val updatedState = controller.applyPreparedSnapshot(
                            state = state.data.collection,
                            snapshot = snapshot,
                            prepared = prepared,
                            key = targetKey,
                            applyFiltered = queryStillCurrent,
                        )
                        reduceData {
                            state.copy(collection = updatedState)
                        }
                        if (!queryStillCurrent) {
                            scheduleCollectionQuery(collectionState = updatedState, debounce = false)
                        }
                    }
                }
                .onFailure { error ->
                    intent {
                        val currentKey = ComposeZenCollectionState.snapshotKey(
                            username,
                            state.data.collection.subjectType,
                            state.data.collection.collectionType,
                        )
                        if (currentKey != targetKey) return@intent
                        reduceData {
                            state.copy(
                                collection = state.collection.copy(
                                    isLoading = false,
                                    isRefreshing = false,
                                    errorMessage = error.errMsg,
                                )
                            )
                        }
                    }
                }
        }
    }
}
