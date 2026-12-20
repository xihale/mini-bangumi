package top.xihale.bangumi.mini.features.user.business

import androidx.lifecycle.viewModelScope
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.user_no_collection_type
import top.xihale.bangumi.mini.core_resource.resources.user_subject_title
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.mvi.reduceError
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
import top.xihale.bangumi.mini.shared.data.repository.UserRepository
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.orbitmvi.orbit.syntax.Syntax
import top.xihale.bangumi.mini.features.user.collection.ComposeZenCollectionState
import top.xihale.bangumi.mini.features.user.collection.ZenCollectionAction
import top.xihale.bangumi.mini.features.user.collection.ZenCollectionController
import top.xihale.bangumi.mini.shared.data.manager.app.AppEvent
import top.xihale.bangumi.mini.shared.data.repository.SubjectRepository
import top.xihale.bangumi.mini.shared.core.utils.errMsg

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
    private val personalStateStore: PersonalStateStore,
    private val userManager: UserManager,
) : BaseViewModel<UserState, UserSideEffect, UserEvent.Action>() {
    private val cacheKey = CacheKey.build(CacheNamespace.USER, args.username)
    private val cacheOptions = CacheOptions(
        namespace = CacheNamespace.USER,
        scope = CacheScope.USER,
        tags = setOf("user:${args.username}"),
    )
    private val collectionController = ZenCollectionController(
        subjectRepository = subjectRepository,
        multiLevelCache = multiLevelCache,
    )
    private var timeMachineJob: Job? = null
    private var collectionJob: Job? = null

    init {
        loadMultiLevelCacheIntoState(
            multiLevelCache = multiLevelCache,
            cacheKey = cacheKey,
            options = cacheOptions,
            canApply = { it.data.user == ComposeUser.Empty },
            transform = {
                it.copy(
                    timeMachine = it.timeMachine.distinctBy { item -> item.key }.toPersistentList(),
                    collection = it.collection.copy(
                        subjectType = it.selectedSubjectType,
                        collectionType = it.selectedCollectType,
                    ),
                )
            },
        )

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

        personalStateStore.state
            .drop(1)
            .onEach {
                saveCache()
            }
            .launchIn(viewModelScope)

        personalStateStore.events
            .filterIsInstance<AppEvent.SubjectUpdated>()
            .onEach { event ->
                if (isViewingSelf()) {
                    intent {
                        reduceData {
                            state.copy(
                                collection = collectionController.applySubjectUpdate(state.collection, event.data)
                            )
                        }
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    override fun initBaseState() = UiState(
        data = createInitialState(),
        status = PageStatus.Loading,
    )

    override fun createInitialState() = UserState(
        username = args.username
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
        }
    }

    override suspend fun Syntax<UiState<UserState>, UiSideEffect<UserSideEffect>>.refreshSync() {
        val userResult = ResourcePriorityCoordinator.withCriticalTask {
            userRepository.fetchUserInfo(args.username)
        }
        userResult
            .onFailure { reduceError { it } }
            .onSuccess { user ->
                reduceData { state.copy(user = user) }
                refreshTimeMachine(user)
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
                        selectedSubjectType = action.subjectType,
                        collection = state.collection.copy(
                            subjectType = action.subjectType,
                            rawSnapshotItems = kotlinx.collections.immutable.persistentListOf(),
                            filteredItems = kotlinx.collections.immutable.persistentListOf(),
                            facets = top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionFacets.Empty,
                            isPartial = false,
                            errorMessage = null,
                            loadedKey = "",
                        ),
                    )
                }
                saveCache()
                loadCollection(username = state.data.username, forceRefresh = false, skipIfLoaded = false)
            }

            is ZenCollectionAction.OnChangeCollectionType -> intent {
                reduceData {
                    state.copy(
                        selectedCollectType = action.collectionType,
                        collection = state.collection.copy(
                            collectionType = action.collectionType,
                            rawSnapshotItems = kotlinx.collections.immutable.persistentListOf(),
                            filteredItems = kotlinx.collections.immutable.persistentListOf(),
                            facets = top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionFacets.Empty,
                            isPartial = false,
                            errorMessage = null,
                            loadedKey = "",
                        ),
                    )
                }
                saveCache()
                loadCollection(username = state.data.username, forceRefresh = false, skipIfLoaded = false)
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
     * 异步加载用户收藏快照，复用持久化缓存并在本人主页启用 `since` 增量同步。
     *
     * @param username 目标用户名。
     * @param forceRefresh 是否强制跳过增量状态全量刷新。
     * @param skipIfLoaded 当前维度已加载成功时是否跳过重复请求。
     */
    private fun loadCollection(
        username: String,
        forceRefresh: Boolean,
        skipIfLoaded: Boolean,
    ) = intent {
        val targetUsername = username.ifBlank { state.data.username }
        if (targetUsername.isBlank()) return@intent
        val subjectType = state.data.collection.subjectType
        val collectionType = state.data.collection.collectionType
        val targetKey = ComposeZenCollectionState.snapshotKey(targetUsername, subjectType, collectionType)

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
                username = targetUsername,
                isMyCollection = isViewingSelf(targetUsername),
                subjectType = subjectType,
                collectionType = collectionType,
                forceRefresh = forceRefresh,
            )
            intent {
                val currentKey = ComposeZenCollectionState.snapshotKey(
                    targetUsername,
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

    private fun isViewingSelf(username: String = args.username): Boolean =
        userManager.isLogin && username.isNotBlank() && userManager.userInfo.username == username

    /**
     * 在后台 IO 调度器并行刷新用户时光机各分类收藏，并允许单分类失败独立降级。
     *
     * @param user 已加载的用户信息。
     */
    private fun refreshTimeMachine(user: ComposeUser) {
        timeMachineJob?.cancel()
        timeMachineJob = viewModelScope.launch(Dispatchers.IO) {
            val batchSize = userManager.settings.ui.timeMachineGridLimit
            val sections = awaitAll(
                block1 = { fetchSingleSection(user, SubjectType.ANIME, batchSize) },
                block2 = { fetchSingleSection(user, SubjectType.BOOK, batchSize) },
                block3 = { fetchSingleSection(user, SubjectType.GAME, batchSize) },
                block4 = { fetchSingleSection(user, SubjectType.MUSIC, batchSize) },
                block5 = { fetchSingleSection(user, SubjectType.REAL, batchSize) },
            ).map {
                (it.data1 + it.data2 + it.data3 + it.data4 + it.data5).distinctBy { section -> section.key }
            }.getOrDefault(emptyList())

            if (sections.isNotEmpty()) {
                intent {
                    reduceData { state.copy(timeMachine = sections.toImmutableList()) }
                }
                saveCache()
            }
        }
    }


    private suspend fun fetchSingleSection(
        user: ComposeUser,
        @SubjectType type: Int,
        limit: Int = 10,
    ): Result<ImmutableList<ComposeSection<ComposeSubject>>> {
        val result = awaitAll(
            block1 = {
                userRepository.fetchUserCollectionSubject(args.username, type, CollectionType.DONE, limit = limit)
                    .recover { emptyList() }
            },
            block2 = {
                userRepository.fetchUserCollectionSubject(args.username, type, CollectionType.DOING, limit = limit)
                    .recover { emptyList() }
            }
        ).getOrNull() ?: ResultZip2(emptyList(), emptyList())

        val sections = mutableListOf<ComposeSection<ComposeSubject>>()

        val collection = when (type) {
            SubjectType.BOOK -> user.stats.subject.book
            SubjectType.ANIME -> user.stats.subject.anime
            SubjectType.MUSIC -> user.stats.subject.music
            SubjectType.GAME -> user.stats.subject.game
            SubjectType.REAL -> user.stats.subject.real
            else -> ComposeCollectionInfo.Empty
        }
        debugLog { "collection:$collection" }

        val collectionInfo = buildList {
            if (collection.doing > 0) add(CollectionType.stringSync(type, CollectionType.DOING) + " " + collection.doing)
            if (collection.wish > 0) add(CollectionType.stringSync(type, CollectionType.WISH) + " " + collection.wish)
            if (collection.collect > 0) add(CollectionType.stringSync(type, CollectionType.DONE) + " " + collection.collect)
            if (collection.onHold > 0) add(CollectionType.stringSync(type, CollectionType.ASIDE) + " " + collection.onHold)
            if (collection.dropped > 0) add(CollectionType.stringSync(type, CollectionType.DROP) + " " + collection.dropped)
        }
        val collectionInfoText = if (collectionInfo.isEmpty()) getString(Res.string.user_no_collection_type) else collectionInfo.joinToString("、")

        // 有数据才添加块头
        if (result.data1.isNotEmpty() || result.data2.isNotEmpty()) {
            sections.add(
                ComposeSection(
                    key = type.toString(),
                    header = ComposeSectionTitle(
                        id = type.toString(),
                        title = getString(Res.string.user_subject_title, getString(SubjectType.string(type))),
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
}
