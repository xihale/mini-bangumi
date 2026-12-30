package top.xihale.bangumi.mini.features.main.tab.profile.business

import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_blog
import top.xihale.bangumi.mini.core_resource.resources.global_collection
import top.xihale.bangumi.mini.core_resource.resources.global_friend
import top.xihale.bangumi.mini.core_resource.resources.global_group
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
import top.xihale.bangumi.mini.features.user.collection.ZenCollectionHost
import top.xihale.bangumi.mini.features.user.collection.ZenCollectionIntentScope
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.postEffect
import top.xihale.bangumi.mini.shared.core.mvi.postToast
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.ProfileMenu
import top.xihale.bangumi.mini.shared.core.types.ProfileTab
import top.xihale.bangumi.mini.shared.core.types.list.ListIndexType
import top.xihale.bangumi.mini.shared.core.utils.toUiError
import top.xihale.bangumi.mini.shared.data.cache.MultiLevelCache
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.repository.CollectionRepository
import top.xihale.bangumi.mini.shared.data.repository.SubjectRepository
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab

/**
 * 个人中心 Tab 页 ViewModel，管理标签配置及个人收藏 Zen 快照筛选与偏好持久化。
 *
 * @param subjectRepository 条目与收藏快照仓库。
 * @param collectionRepository 收藏与剧集/书籍进度提交仓库。
 * @param multiLevelCache 用于持久化展示与排序偏好的多级缓存。
 * @param userManager 当前登录用户管理器。
 * @param personalStateStore 全局个人数据事件总线。
 */
class ProfileViewModel(
    subjectRepository: SubjectRepository,
    collectionRepository: CollectionRepository,
    multiLevelCache: MultiLevelCache,
    private val userManager: UserManager,
    private val personalStateStore: PersonalStateStore,
) : BaseViewModel<ProfileState, ProfileSideEffect, ProfileEvent.Action>() {

    private var subjectUpdatesJob: Job? = null
    private val _collectionState = MutableStateFlow(ComposeZenCollectionState())

    /**
     * 个人收藏 Tab 独立的不可变状态流，避免搜索、筛选与进度更新触发根部 [ProfileState] 重组。
     */
    val collectionState: StateFlow<ComposeZenCollectionState> = _collectionState.asStateFlow()

    internal var collectionController = ZenCollectionController(
        subjectRepository = subjectRepository,
        multiLevelCache = multiLevelCache,
        collectionRepository = collectionRepository,
        personalStateStore = personalStateStore,
    )
        set(value) {
            field.resetWorkers()
            field = value
            attachSubjectUpdatesObserver()
        }
    internal val collectionJob: Job?
        get() = collectionController.collectionJob
    internal val collectionQueryJob: Job?
        get() = collectionController.collectionQueryJob

    private val collectionHost = ZenCollectionHost(
        scope = viewModelScope,
        dispatchIntent = ::dispatchCollectionIntent,
        resolveUsername = { requested ->
            if (!userManager.isLogin) {
                ""
            } else {
                requested ?: userManager.userInfo.username
            }
        },
        isMyCollection = { true },
        onShowToast = { error ->
            intent { postToast { error.toUiError().resolve() } }
        },
        onPromptCompletion = { subject ->
            intent { postEffect { ProfileSideEffect.OpenCompletionDialog(subject) } }
        },
    )

    init {
        collectionController.hydratePreferences(collectionHost)
        attachSubjectUpdatesObserver()
    }

    override fun createInitialState() = ProfileState(
        tabs = persistentListOf(
            ComposeTextTab(ProfileTab.COLLECTION, label = Res.string.global_collection),
            ComposeTextTab(ProfileTab.MONO, label = Res.string.global_mono),
            ComposeTextTab(ProfileTab.INDEX, label = Res.string.global_index),
            ComposeTextTab(ProfileTab.GROUP, label = Res.string.global_group),
            ComposeTextTab(ProfileTab.BLOG, label = Res.string.global_blog),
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
                collectionController.loadCollection(
                    host = collectionHost,
                    username = null,
                    forceRefresh = true,
                    skipIfLoaded = false,
                )
            }

            ProfileEvent.Action.OnLogout -> {
                viewModelScope.launch(Dispatchers.IO) {
                    userManager.logout()
                }
            }

            is ProfileEvent.Action.OnCollectionAction -> onCollectionAction(event.action)
        }
    }

    private fun attachSubjectUpdatesObserver() {
        subjectUpdatesJob?.cancel()
        subjectUpdatesJob = collectionController.observeSubjectUpdates(
            host = collectionHost,
            events = personalStateStore.events,
        )
    }

    private fun dispatchCollectionIntent(block: suspend ZenCollectionIntentScope.() -> Unit) {
        intent {
            val intentScope = object : ZenCollectionIntentScope {
                override val collectionState: ComposeZenCollectionState
                    get() = _collectionState.value

                override suspend fun reduceCollection(
                    transform: (ComposeZenCollectionState) -> ComposeZenCollectionState,
                ) {
                    _collectionState.update(transform)
                }
            }
            intentScope.block()
        }
    }

    private fun onCollectionAction(action: ZenCollectionAction) {
        collectionController.handleAction(
            host = collectionHost,
            action = action,
        )
    }
}
