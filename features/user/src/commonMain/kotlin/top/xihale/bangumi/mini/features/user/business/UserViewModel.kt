package top.xihale.bangumi.mini.features.user.business

import androidx.lifecycle.viewModelScope
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.user_blocked_toast
import top.xihale.bangumi.mini.core_resource.resources.user_friend_added_toast
import top.xihale.bangumi.mini.core_resource.resources.user_friend_removed_toast
import top.xihale.bangumi.mini.core_resource.resources.user_no_collection_type
import top.xihale.bangumi.mini.core_resource.resources.user_pm_body_empty_error
import top.xihale.bangumi.mini.core_resource.resources.user_pm_sent_toast
import top.xihale.bangumi.mini.core_resource.resources.user_pm_subject_empty_error
import top.xihale.bangumi.mini.core_resource.resources.user_subject_title
import top.xihale.bangumi.mini.core_resource.resources.user_unblocked_toast
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.postEffect
import top.xihale.bangumi.mini.shared.core.mvi.postToast
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.mvi.reduceError
import top.xihale.bangumi.mini.shared.core.utils.toUiError
import top.xihale.bangumi.mini.shared.core.network.ResourcePriorityCoordinator
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.core.utils.ResultZip2
import top.xihale.bangumi.mini.shared.core.utils.awaitAll
import top.xihale.bangumi.mini.shared.core.utils.debugLog
import top.xihale.bangumi.mini.shared.data.cache.CacheKey
import top.xihale.bangumi.mini.shared.data.cache.CacheOptions
import top.xihale.bangumi.mini.shared.data.cache.MultiLevelCache
import top.xihale.bangumi.mini.shared.data.cache.loadMultiLevelCacheIntoState
import top.xihale.bangumi.mini.shared.data.cache.writeMultiLevelCache
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.response.base.ComposeSection
import top.xihale.bangumi.mini.shared.data.model.response.base.ComposeSectionTitle
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeCollectionInfo
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserStats
import top.xihale.bangumi.mini.shared.data.repository.UserRepository
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll as awaitAllDeferred
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.orbitmvi.orbit.syntax.Syntax
import top.xihale.bangumi.mini.features.user.collection.ComposeZenCollectionState
import top.xihale.bangumi.mini.features.user.collection.ZenCollectionAction
import top.xihale.bangumi.mini.features.user.collection.ZenCollectionController
import top.xihale.bangumi.mini.features.user.collection.ZenCollectionHost
import top.xihale.bangumi.mini.features.user.collection.ZenCollectionIntentScope
import top.xihale.bangumi.mini.shared.data.repository.CollectionRepository
import top.xihale.bangumi.mini.shared.data.repository.SubjectRepository

/**
 * [UserViewModel]
 *
 * @author why
 * @since 2025/1/12
 */
class UserViewModel(
    private val args: Screen.UserDetail,
    private val multiLevelCache: MultiLevelCache,
    private val userRepository: UserRepository,
    private val subjectRepository: SubjectRepository,
    private val collectionRepository: CollectionRepository,
    private val personalStateStore: PersonalStateStore,
    private val userManager: UserManager,
) : BaseViewModel<UserState, UserSideEffect, UserEvent.Action>() {
    private val cacheKey = CacheKey.build(CacheNamespace.USER, args.username)
    private val cacheOptions = CacheOptions(
        namespace = CacheNamespace.USER,
        scope = CacheScope.USER,
        tags = setOf("user:${args.username}"),
    )
    private var subjectUpdatesJob: Job? = null
    private val _collectionState = MutableStateFlow(
        ComposeZenCollectionState(
            subjectType = SubjectType.ANIME,
            collectionType = CollectionType.DONE,
        )
    )

    /**
     * 收藏页独立的不可变状态流，避免搜索、筛选与进度更新触发根部 [UserState] 重组。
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
    internal var timeMachineJob: Job? = null
    internal var relationshipJob: Job? = null
    internal var ratingStatsJob: Job? = null
    private var ratingStatsLoaded: Boolean = false
    private var isStateTabActive: Boolean = false
    internal var timeMachineStringResolver: TimeMachineStringResolver = ComposeTimeMachineStringResolver
    internal var socialStringResolver: UserSocialStringResolver = ComposeUserSocialStringResolver
    internal val collectionJob: Job?
        get() = collectionController.collectionJob
    internal val collectionQueryJob: Job?
        get() = collectionController.collectionQueryJob

    private val collectionHost = ZenCollectionHost(
        scope = viewModelScope,
        dispatchIntent = ::dispatchCollectionIntent,
        resolveUsername = { requested ->
            requested?.takeIf { it.isNotBlank() } ?: container.stateFlow.value.data.username
        },
        isMyCollection = { username -> isViewingSelf(username) },
        shouldHandleSubjectUpdate = { isViewingSelf() },
        onDimensionChanged = { saveCache() },
        onShowToast = { error ->
            intent { postToast { error.toUiError().resolve() } }
        },
        onPromptCompletion = { subject ->
            intent { postEffect { UserSideEffect.OpenCompletionDialog(subject) } }
        },
    )

    init {
        loadMultiLevelCacheIntoState(
            multiLevelCache = multiLevelCache,
            cacheKey = cacheKey,
            options = cacheOptions,
            canApply = { it.data.user == ComposeUser.Empty },
            transform = {
                it.copy(
                    timeMachine = it.timeMachine.distinctBy { item -> item.key }.toPersistentList(),
                    canShowSocialActions = canUseSocialActions(
                        username = it.user.username.ifBlank { args.username },
                        userId = it.user.id,
                    ),
                )
            },
            onApplied = { restored ->
                _collectionState.update { current ->
                    if (current.loadedKey.isBlank() && !current.isLoading) {
                        current.copy(
                            subjectType = restored.selectedSubjectType,
                            collectionType = restored.selectedCollectType,
                        )
                    } else {
                        current
                    }
                }
            },
        )

        collectionController.hydratePreferences(collectionHost)

        personalStateStore.state
            .drop(1)
            .onEach {
                saveCache()
            }
            .launchIn(viewModelScope)

        attachSubjectUpdatesObserver()
    }

    override fun initBaseState() = UiState(
        data = createInitialState(),
        status = PageStatus.Loading,
    )

    override fun createInitialState() = UserState(
        username = args.username,
        canShowSocialActions = canUseSocialActions(args.username),
    )

    private fun saveCache() = writeMultiLevelCache(
        multiLevelCache = multiLevelCache,
        cacheKey = cacheKey,
        options = cacheOptions,
        saveCondition = { it.user != ComposeUser.Empty },
    )

    override fun onEvent(event: UserEvent.Action) {
        when (event) {
            is UserEvent.Action.OnRefresh -> refresh(contentLoading = event.loading)
            is UserEvent.Action.OnChangeSubjectTypeFilter -> onCollectionAction(
                ZenCollectionAction.OnChangeSubjectType(event.type)
            )
            is UserEvent.Action.OnCollectionAction -> onCollectionAction(event.action)
            is UserEvent.Action.OnAddFriend -> onAddFriend()
            is UserEvent.Action.OnRemoveFriend -> onRemoveFriend()
            is UserEvent.Action.OnBlockUser -> onBlockUser()
            is UserEvent.Action.OnUnblockUser -> onUnblockUser()
            is UserEvent.Action.OnRetryRelationship -> refreshRelationshipStatus(container.stateFlow.value.data.user)
            is UserEvent.Action.OnSendPrivateMessage -> onSendPrivateMessage(
                title = event.title,
                body = event.body,
            )
            is UserEvent.Action.OnLoadRatingStats -> onLoadRatingStats()
        }
    }

    override suspend fun Syntax<UiState<UserState>, UiSideEffect<UserSideEffect>>.refreshSync() {
        val userResult = ResourcePriorityCoordinator.withCriticalTask {
            userRepository.fetchUserByUsername(args.username)
        }
        userResult
            .onFailure { reduceError { it } }
            .onSuccess { user ->
                ratingStatsLoaded = false
                val targetUsername = user.username.ifBlank { args.username }
                val canShowSocial = canUseSocialActions(username = targetUsername, userId = user.id)
                reduceData {
                    val mergedUser = if (
                        user.stats.rating == ComposeUserStats.Rating.Empty &&
                        state.user.stats.rating != ComposeUserStats.Rating.Empty
                    ) {
                        user.copy(stats = user.stats.copy(rating = state.user.stats.rating))
                    } else {
                        user
                    }
                    state.copy(
                        user = mergedUser,
                        canShowSocialActions = canShowSocial,
                        relationshipStatus = if (canShowSocial) {
                            state.relationshipStatus
                        } else {
                            RelationshipStatus.Loading
                        },
                    )
                }
                refreshTimeMachine(user)
                if (canShowSocial) {
                    refreshRelationshipStatus(user)
                } else {
                    relationshipJob?.cancel()
                }
                if (isStateTabActive) {
                    loadRatingStatsIfNeeded(username = targetUsername, force = true)
                }
            }
    }

    /**
     * 响应统计标签页激活事件，按需拉取网页端评分分布统计数据。
     */
    private fun onLoadRatingStats() {
        isStateTabActive = true
        val targetUsername = container.stateFlow.value.data.user.username.ifBlank { args.username }
        loadRatingStatsIfNeeded(username = targetUsername, force = false)
    }

    /**
     * 在后台 IO 调度器按需拉取用户评分分布统计，失败时静默降级以保留基础统计展示。
     *
     * @param username 目标用户名。
     * @param force 为 `true` 时忽略当前会话已加载标记重新拉取。
     */
    internal fun loadRatingStatsIfNeeded(
        username: String = container.stateFlow.value.data.user.username.ifBlank { args.username },
        force: Boolean = false,
    ) {
        if (username.isBlank()) return
        if (!force && (ratingStatsLoaded || ratingStatsJob?.isActive == true)) return
        ratingStatsJob?.cancel()
        ratingStatsJob = viewModelScope.launch(Dispatchers.IO) {
            userRepository.fetchUserRatingStats(username)
                .onSuccess { rating ->
                    ratingStatsLoaded = true
                    intent {
                        reduceData {
                            state.copy(
                                user = state.user.copy(
                                    stats = state.user.stats.copy(rating = rating),
                                ),
                            )
                        }
                    }.join()
                    saveCache()
                }
                .onFailure {
                    // 评分统计抓取失败时静默降级，允许后续切回统计页时重试
                    ratingStatsLoaded = false
                }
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

                override suspend fun reduceSubjectTypeChange(
                    @SubjectType subjectType: Int,
                    transform: (ComposeZenCollectionState) -> ComposeZenCollectionState,
                ) {
                    _collectionState.update(transform)
                    if (state.data.selectedSubjectType != subjectType) {
                        reduceData {
                            state.copy(selectedSubjectType = subjectType)
                        }
                    }
                }

                override suspend fun reduceCollectionTypeChange(
                    @CollectionType collectionType: Int,
                    transform: (ComposeZenCollectionState) -> ComposeZenCollectionState,
                ) {
                    _collectionState.update(transform)
                    if (state.data.selectedCollectType != collectionType) {
                        reduceData {
                            state.copy(selectedCollectType = collectionType)
                        }
                    }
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

    private fun isViewingSelf(
        username: String = args.username,
        userId: Long = 0L,
    ): Boolean = userManager.isLogin && (
        (username.isNotBlank() && userManager.userInfo.username == username) ||
            (userId > 0L && userManager.userInfo.id == userId)
        )

    private fun canUseSocialActions(
        username: String = args.username,
        userId: Long = 0L,
    ): Boolean = userManager.isLogin && username.isNotBlank() && !isViewingSelf(username = username, userId = userId)

    /**
     * 在后台 IO 调度器并行拉取当前登录用户的好友与绝交 ID 列表，同步目标用户的社交状态。
     *
     * @param user 已加载的目标用户信息。
     */
    internal fun refreshRelationshipStatus(user: ComposeUser) {
        val targetUsername = user.username.ifBlank { args.username }
        if (!canUseSocialActions(username = targetUsername, userId = user.id)) {
            relationshipJob?.cancel()
            return
        }
        val previousLoaded = container.stateFlow.value.data.relationshipStatus as? RelationshipStatus.Loaded
        relationshipJob?.cancel()
        relationshipJob = viewModelScope.launch(Dispatchers.IO) {
            intent {
                reduceData {
                    state.copy(relationshipStatus = RelationshipStatus.Loading)
                }
            }.join()
            val (friendIdsResult, blocklistIdsResult) = coroutineScope {
                val friendsDeferred = async { userRepository.fetchFriendIds() }
                val blocklistDeferred = async { userRepository.fetchBlocklistIds() }
                friendsDeferred.await() to blocklistDeferred.await()
            }
            val friendIds = friendIdsResult.getOrNull()
            val blocklistIds = blocklistIdsResult.getOrNull()
            if (friendIds == null && blocklistIds == null) {
                intent {
                    reduceData {
                        state.copy(relationshipStatus = RelationshipStatus.Failed)
                    }
                }.join()
                return@launch
            }
            val isFriend = friendIds?.let { user.id > 0L && user.id in it }
                ?: previousLoaded?.isFriend
                ?: false
            val isBlocked = blocklistIds?.let { user.id > 0L && user.id in it }
                ?: previousLoaded?.isBlocked
                ?: false
            intent {
                reduceData {
                    state.copy(
                        relationshipStatus = RelationshipStatus.Loaded(
                            isFriend = isFriend,
                            isBlocked = isBlocked,
                        ),
                    )
                }
            }.join()
        }
    }

    private fun onAddFriend() = intent {
        val targetUsername = state.data.user.username.ifBlank { args.username }
        val targetUserId = state.data.user.id
        if (!canUseSocialActions(username = targetUsername, userId = targetUserId) || state.data.isRelationshipBusy) {
            return@intent
        }
        reduceData { state.copy(isRelationshipBusy = true) }
        userRepository.addFriend(targetUsername)
            .onSuccess {
                reduceData {
                    val current = state.relationshipStatus as? RelationshipStatus.Loaded
                    state.copy(
                        relationshipStatus = RelationshipStatus.Loaded(
                            isFriend = true,
                            isBlocked = current?.isBlocked ?: false,
                        ),
                        isRelationshipBusy = false,
                    )
                }
                postToast { socialStringResolver.friendAddedToast() }
            }
            .onFailure { error ->
                reduceData { state.copy(isRelationshipBusy = false) }
                postToast { socialStringResolver.resolveError(error) }
            }
    }

    private fun onRemoveFriend() = intent {
        val targetUsername = state.data.user.username.ifBlank { args.username }
        val targetUserId = state.data.user.id
        if (!canUseSocialActions(username = targetUsername, userId = targetUserId) || state.data.isRelationshipBusy) {
            return@intent
        }
        reduceData { state.copy(isRelationshipBusy = true) }
        userRepository.removeFriend(targetUsername)
            .onSuccess {
                reduceData {
                    val current = state.relationshipStatus as? RelationshipStatus.Loaded
                    state.copy(
                        relationshipStatus = RelationshipStatus.Loaded(
                            isFriend = false,
                            isBlocked = current?.isBlocked ?: false,
                        ),
                        isRelationshipBusy = false,
                    )
                }
                postToast { socialStringResolver.friendRemovedToast() }
            }
            .onFailure { error ->
                reduceData { state.copy(isRelationshipBusy = false) }
                postToast { socialStringResolver.resolveError(error) }
            }
    }

    private fun onBlockUser() = intent {
        val targetUsername = state.data.user.username.ifBlank { args.username }
        val targetUserId = state.data.user.id
        if (!canUseSocialActions(username = targetUsername, userId = targetUserId) || state.data.isRelationshipBusy) {
            return@intent
        }
        reduceData { state.copy(isRelationshipBusy = true) }
        userRepository.addUserToBlocklist(targetUsername)
            .onSuccess { blocklist ->
                val isBlocked = if (targetUserId > 0L) targetUserId in blocklist.blocklist else true
                reduceData {
                    val current = state.relationshipStatus as? RelationshipStatus.Loaded
                    state.copy(
                        relationshipStatus = RelationshipStatus.Loaded(
                            isFriend = if (isBlocked) false else current?.isFriend ?: false,
                            isBlocked = isBlocked,
                        ),
                        isRelationshipBusy = false,
                    )
                }
                postToast { socialStringResolver.userBlockedToast() }
            }
            .onFailure { error ->
                reduceData { state.copy(isRelationshipBusy = false) }
                postToast { socialStringResolver.resolveError(error) }
            }
    }

    private fun onUnblockUser() = intent {
        val targetUsername = state.data.user.username.ifBlank { args.username }
        val targetUserId = state.data.user.id
        if (!canUseSocialActions(username = targetUsername, userId = targetUserId) || state.data.isRelationshipBusy) {
            return@intent
        }
        reduceData { state.copy(isRelationshipBusy = true) }
        userRepository.removeUserFromBlocklist(targetUsername)
            .onSuccess { blocklist ->
                val isBlocked = if (targetUserId > 0L) targetUserId in blocklist.blocklist else false
                reduceData {
                    val current = state.relationshipStatus as? RelationshipStatus.Loaded
                    state.copy(
                        relationshipStatus = RelationshipStatus.Loaded(
                            isFriend = current?.isFriend ?: false,
                            isBlocked = isBlocked,
                        ),
                        isRelationshipBusy = false,
                    )
                }
                postToast { socialStringResolver.userUnblockedToast() }
            }
            .onFailure { error ->
                reduceData { state.copy(isRelationshipBusy = false) }
                postToast { socialStringResolver.resolveError(error) }
            }
    }

    private fun onSendPrivateMessage(title: String, body: String) = intent {
        val targetUsername = state.data.user.username.ifBlank { args.username }
        val targetUserId = state.data.user.id
        if (!canUseSocialActions(username = targetUsername, userId = targetUserId) || state.data.isSendingPm) {
            return@intent
        }
        val trimmedTitle = title.trim()
        if (trimmedTitle.isBlank()) {
            postToast { socialStringResolver.pmSubjectEmptyError() }
            return@intent
        }
        val trimmedBody = body.trim()
        if (trimmedBody.isBlank()) {
            postToast { socialStringResolver.pmBodyEmptyError() }
            return@intent
        }
        reduceData { state.copy(isSendingPm = true) }
        userRepository.submitNewPrivateMessage(
            receiverUsername = targetUsername,
            title = trimmedTitle,
            body = trimmedBody,
        )
            .onSuccess {
                reduceData { state.copy(isSendingPm = false) }
                postEffect { UserSideEffect.OnPmSent }
                postToast { socialStringResolver.pmSentToast() }
            }
            .onFailure { error ->
                reduceData { state.copy(isSendingPm = false) }
                postToast { socialStringResolver.resolveError(error) }
            }
    }

    /**
     * 在后台 IO 调度器并行刷新用户时光机各分类收藏，并允许单分类失败独立降级。
     *
     * 访问他人主页时，根据预加载的 `user.stats.subject` 跳过零计数分类与状态请求；
     * 访问本人主页时，因 `GET p1/users/{username}` 统计可能不含私密收藏，回退为全量拉取以保留私密条目。
     *
     * @param user 已加载的用户信息。
     */
    internal fun refreshTimeMachine(user: ComposeUser) {
        timeMachineJob?.cancel()
        timeMachineJob = viewModelScope.launch(Dispatchers.IO) {
            val batchSize = userManager.settings.ui.timeMachineGridLimit
            val sections = loadTimeMachineSections(
                user = user,
                batchSize = batchSize,
            )

            if (sections.isNotEmpty()) {
                intent {
                    reduceData { state.copy(timeMachine = sections.toImmutableList()) }
                }
                saveCache()
            }
        }
    }

    /**
     * 按固定分类顺序加载时光机分组数据，并按统计计数跳过空分类任务。
     *
     * @param user 已加载的用户信息。
     * @param batchSize 每个分类状态拉取的条目上限。
     */
    internal suspend fun loadTimeMachineSections(
        user: ComposeUser,
        batchSize: Int = userManager.settings.ui.timeMachineGridLimit,
    ): List<ComposeSection<ComposeSubject>> {
        val includePrivateFallback = isViewingSelf()
        val targetTypes = TIME_MACHINE_SUBJECT_TYPES.filter { type ->
            val collection = user.stats.subject.collectionInfoFor(type)
            includePrivateFallback || collection.collect > 0 || collection.doing > 0
        }
        if (targetTypes.isEmpty()) return emptyList()

        return coroutineScope {
            targetTypes.map { type ->
                async { fetchSingleSection(user, type, batchSize, includePrivateFallback) }
            }.awaitAllDeferred()
        }.flatMap { it.getOrDefault(emptyList()) }
            .distinctBy { section -> section.key }
    }

    /**
     * 拉取单个条目分类的时光机分组数据，先读取预加载统计以跳过零计数状态请求。
     *
     * @param user 已加载的用户信息。
     * @param type 条目分类类型。
     * @param limit 单次收藏状态请求的最大条目数。
     * @param includePrivateFallback 是否为本人主页回退全量拉取（保留私密收藏）。
     */
    internal suspend fun fetchSingleSection(
        user: ComposeUser,
        @SubjectType type: Int,
        limit: Int = 10,
        includePrivateFallback: Boolean = isViewingSelf(),
    ): Result<ImmutableList<ComposeSection<ComposeSubject>>> {
        val collection = user.stats.subject.collectionInfoFor(type)
        try {
            debugLog { "collection:$collection" }
        } catch (_: UninitializedPropertyAccessException) {
            // 宿主单元测试无 Android Application 上下文时跳过调试日志
        }

        val shouldFetchDone = includePrivateFallback || collection.collect > 0
        val shouldFetchDoing = includePrivateFallback || collection.doing > 0
        if (!shouldFetchDone && !shouldFetchDoing) {
            return Result.success(persistentListOf())
        }

        val result = when {
            shouldFetchDone && shouldFetchDoing -> awaitAll(
                block1 = {
                    userRepository.fetchUserCollectionSubject(args.username, type, CollectionType.DONE, limit = limit)
                        .recover { emptyList() }
                },
                block2 = {
                    userRepository.fetchUserCollectionSubject(args.username, type, CollectionType.DOING, limit = limit)
                        .recover { emptyList() }
                }
            ).getOrNull() ?: ResultZip2(emptyList(), emptyList())

            shouldFetchDone -> ResultZip2(
                data1 = userRepository.fetchUserCollectionSubject(args.username, type, CollectionType.DONE, limit = limit)
                    .recover { emptyList() }
                    .getOrDefault(emptyList()),
                data2 = emptyList(),
            )

            else -> ResultZip2(
                data1 = emptyList(),
                data2 = userRepository.fetchUserCollectionSubject(args.username, type, CollectionType.DOING, limit = limit)
                    .recover { emptyList() }
                    .getOrDefault(emptyList()),
            )
        }

        val sections = mutableListOf<ComposeSection<ComposeSubject>>()

        val collectionInfo = buildList {
            if (collection.doing > 0) add(timeMachineStringResolver.collectionTypeLabel(type, CollectionType.DOING) + " " + collection.doing)
            if (collection.wish > 0) add(timeMachineStringResolver.collectionTypeLabel(type, CollectionType.WISH) + " " + collection.wish)
            if (collection.collect > 0) add(timeMachineStringResolver.collectionTypeLabel(type, CollectionType.DONE) + " " + collection.collect)
            if (collection.onHold > 0) add(timeMachineStringResolver.collectionTypeLabel(type, CollectionType.ASIDE) + " " + collection.onHold)
            if (collection.dropped > 0) add(timeMachineStringResolver.collectionTypeLabel(type, CollectionType.DROP) + " " + collection.dropped)
        }
        val collectionInfoText = if (collectionInfo.isEmpty()) {
            timeMachineStringResolver.emptyCollectionLabel()
        } else {
            collectionInfo.joinToString("、")
        }

        // 有数据才添加块头
        if (result.data1.isNotEmpty() || result.data2.isNotEmpty()) {
            sections.add(
                ComposeSection(
                    key = type.toString(),
                    header = ComposeSectionTitle(
                        id = type.toString(),
                        title = timeMachineStringResolver.sectionTitle(type),
                        subtitle = collectionInfoText
                    ),
                    item = ComposeSubject.Empty
                )
            )
        }

        result.data1.forEach {
            sections.add(
                ComposeSection(
                    key = it.subject.id.toString(),
                    header = ComposeSectionTitle.Empty,
                    item = it.subject
                )
            )
        }
        result.data2.forEach {
            sections.add(
                ComposeSection(
                    key = it.subject.id.toString(),
                    header = ComposeSectionTitle.Empty,
                    item = it.subject
                )
            )
        }
        return Result.success(sections.distinctBy { it.key }.toImmutableList())
    }

    companion object {
        private val TIME_MACHINE_SUBJECT_TYPES = listOf(
            SubjectType.ANIME,
            SubjectType.BOOK,
            SubjectType.GAME,
            SubjectType.MUSIC,
            SubjectType.REAL,
        )
    }
}

/**
 * 根据条目分类读取对应的预加载收藏统计信息。
 *
 * @param type 条目分类类型。
 */
private fun ComposeUserStats.Subject.collectionInfoFor(@SubjectType type: Int): ComposeCollectionInfo =
    when (type) {
        SubjectType.BOOK -> book
        SubjectType.ANIME -> anime
        SubjectType.MUSIC -> music
        SubjectType.GAME -> game
        SubjectType.REAL -> real
        else -> ComposeCollectionInfo.Empty
    }

/**
 * 时光机分组标题与副标题文本解析器，便于在单测中脱离 Compose 资源上下文验证。
 */
internal interface TimeMachineStringResolver {
    /**
     * 解析指定条目分类与收藏状态的文案标签。
     *
     * @param subjectType 条目分类类型。
     * @param collectionType 收藏状态类型。
     */
    suspend fun collectionTypeLabel(@SubjectType subjectType: Int, @CollectionType collectionType: Int): String

    /**
     * 解析空收藏统计时的占位文案。
     */
    suspend fun emptyCollectionLabel(): String

    /**
     * 解析指定条目分类的时光机分组标题。
     *
     * @param subjectType 条目分类类型。
     */
    suspend fun sectionTitle(@SubjectType subjectType: Int): String
}

private object ComposeTimeMachineStringResolver : TimeMachineStringResolver {
    override suspend fun collectionTypeLabel(
        @SubjectType subjectType: Int,
        @CollectionType collectionType: Int,
    ): String = CollectionType.stringSync(subjectType, collectionType)

    override suspend fun emptyCollectionLabel(): String =
        getString(Res.string.user_no_collection_type)

    override suspend fun sectionTitle(@SubjectType subjectType: Int): String =
        getString(Res.string.user_subject_title, getString(SubjectType.string(subjectType)))
}

/**
 * 用户主页社交操作与私信反馈文案解析器，便于在单测中脱离 Compose 资源上下文验证。
 */
internal interface UserSocialStringResolver {
    suspend fun friendAddedToast(): String
    suspend fun friendRemovedToast(): String
    suspend fun userBlockedToast(): String
    suspend fun userUnblockedToast(): String
    suspend fun pmSentToast(): String
    suspend fun pmSubjectEmptyError(): String
    suspend fun pmBodyEmptyError(): String
    suspend fun resolveError(error: Throwable): String
}

private object ComposeUserSocialStringResolver : UserSocialStringResolver {
    override suspend fun friendAddedToast(): String = getString(Res.string.user_friend_added_toast)
    override suspend fun friendRemovedToast(): String = getString(Res.string.user_friend_removed_toast)
    override suspend fun userBlockedToast(): String = getString(Res.string.user_blocked_toast)
    override suspend fun userUnblockedToast(): String = getString(Res.string.user_unblocked_toast)
    override suspend fun pmSentToast(): String = getString(Res.string.user_pm_sent_toast)
    override suspend fun pmSubjectEmptyError(): String = getString(Res.string.user_pm_subject_empty_error)
    override suspend fun pmBodyEmptyError(): String = getString(Res.string.user_pm_body_empty_error)
    override suspend fun resolveError(error: Throwable): String = error.toUiError().resolve()
}
