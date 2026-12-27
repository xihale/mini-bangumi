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
    internal var timeMachineJob: Job? = null
    internal var timeMachineStringResolver: TimeMachineStringResolver = ComposeTimeMachineStringResolver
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
