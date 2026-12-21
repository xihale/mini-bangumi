package top.xihale.bangumi.mini.features.main.tab.profile.business

import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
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
import top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionFacets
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

    private val collectionController = ZenCollectionController(
        subjectRepository = subjectRepository,
        multiLevelCache = multiLevelCache,
    )
    private var collectionJob: Job? = null

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val prefs = collectionController.loadPreferences()
            intent {
                reduceData {
                    state.copy(
                        collection = collectionController.applyPreferences(state.collection, prefs)
                    )
                }
            }
        }

        personalStateStore.events
            .filterIsInstance<AppEvent.SubjectUpdated>()
            .onEach { event ->
                intent {
                    reduceData {
                        state.copy(
                            collection = collectionController.applySubjectUpdate(state.collection, event.data)
                        )
                    }
                }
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
                val (updated, shouldPersist) = collectionController.reduceLocalAction(state.data.collection, action)
                reduceData { state.copy(collection = updated) }
                if (shouldPersist) {
                    val prefs = updated.toPreferences()
                    viewModelScope.launch(Dispatchers.IO) {
                        collectionController.savePreferences(prefs)
                    }
                }
            }
        }
    }

    /**
     * 异步加载当前登录用户的收藏快照，命中缓存后自动执行 `since` 增量同步。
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
        collectionJob = viewModelScope.launch(Dispatchers.IO) {
            val result = collectionController.fetchSnapshot(
                username = username,
                isMyCollection = true,
                subjectType = subjectType,
                collectionType = collectionType,
                forceRefresh = forceRefresh,
            )
            intent {
                val currentKey = ComposeZenCollectionState.snapshotKey(
                    username,
                    state.data.collection.subjectType,
                    state.data.collection.collectionType,
                )
                if (currentKey != targetKey) return@intent
                result
                    .onSuccess { snapshot ->
                        reduceData {
                            state.copy(
                                collection = collectionController.applySnapshot(
                                    state = state.collection,
                                    snapshot = snapshot,
                                    key = targetKey,
                                )
                            )
                        }
                    }
                    .onFailure { error ->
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
