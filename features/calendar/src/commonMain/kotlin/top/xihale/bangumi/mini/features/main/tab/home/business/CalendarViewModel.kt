package top.xihale.bangumi.mini.features.main.tab.home.business

import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import org.orbitmvi.orbit.syntax.Syntax
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.login_first
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.postToast
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.mvi.reduceError
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.data.cache.CacheKey
import top.xihale.bangumi.mini.shared.data.cache.CacheOptions
import top.xihale.bangumi.mini.shared.data.cache.MultiLevelCache
import top.xihale.bangumi.mini.shared.data.cache.readMultiLevelCache
import top.xihale.bangumi.mini.shared.data.cache.writeMultiLevelCache
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.repository.AniListRepository
import top.xihale.bangumi.mini.shared.data.repository.SubjectRepository
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * 每日放送状态控制器，负责加载全局放送表、同步登录用户的动画收藏状态并驱动“仅看收藏”筛选。
 *
 * @param args 页面路由参数。
 * @param multiLevelCache 全局放送表多级缓存。
 * @param subjectRepository 条目与个人收藏快照仓库。
 * @param aniListRepository AniList 数据仓库。
 * @param userManager 用户会话管理器。
 * @param personalStateStore 全局个人状态存储。
 */
class CalendarViewModel(
    private val args: Screen.Calendar,
    private val multiLevelCache: MultiLevelCache,
    private val subjectRepository: SubjectRepository,
    private val aniListRepository: AniListRepository,
    private val userManager: UserManager,
    private val personalStateStore: PersonalStateStore,
) : BaseViewModel<CalendarState, CalendarSideEffect, CalendarEvent.Action>() {

    private val cacheKey = CacheKey.build(CacheNamespace.CALENDAR, args.isToday)
    private val cacheOptions = CacheOptions(
        namespace = CacheNamespace.CALENDAR,
        scope = CacheScope.GLOBAL,
    )

    private var activeUserKey: String? = currentUserKey()
    private var snapshotCollectionStatusMap: Map<Long, Int> = emptyMap()
    private var hasLoadedSnapshotForCurrentUser: Boolean = false
    private var collectionSnapshotJob: Job? = null

    init {
        loadGlobalBroadcastCache()
        observePersonalState()
        observeSubjectMutations()
        observeUserSessionChanges()

        activeUserKey?.let { launchCollectionSnapshotLoad(expectedUserKey = it) }
    }

    override fun initBaseState() = UiState(
        data = createInitialState(),
        status = PageStatus.Loading,
    )

    override fun createInitialState() = CalendarState(
        isToday = args.isToday,
        collectionStatusMap = if (currentUserKey() != null) {
            mergeCalendarCollectionStatuses(
                snapshotStatuses = emptyMap(),
                personalSubjects = personalStateStore.state.value.subjects,
            )
        } else {
            persistentMapOf()
        },
    )

    private fun currentUserKey(): String? {
        if (!userManager.isLogin) return null
        return userManager.userInfo.username.takeIf { it.isNotBlank() }
    }

    /**
     * 仅将全局广播缓存字段合并到状态，避免覆盖已加载的内存态个人收藏与筛选开关。
     */
    private fun loadGlobalBroadcastCache() {
        viewModelScope.launch {
            val cached = withContext(Dispatchers.IO) {
                readMultiLevelCache<CalendarState>(
                    multiLevelCache = multiLevelCache,
                    cacheKey = cacheKey,
                    options = cacheOptions,
                )
            } ?: return@launch

            intent {
                if (state.data.calendarMap.isEmpty()) {
                    reduce {
                        state.copy(
                            data = state.data.copy(
                                isToday = args.isToday,
                                isGrid = cached.data.isGrid,
                                calendarMap = cached.data.calendarMap,
                            ),
                            status = PageStatus.Idle,
                        )
                    }
                }
            }
        }
    }

    private fun observePersonalState() {
        viewModelScope.launch {
            personalStateStore.state
                .map { it.subjects }
                .distinctUntilChanged()
                .collect { personalSubjects ->
                    intent {
                        val userKey = currentUserKey()
                        val nextMap = if (userKey != null) {
                            mergeCalendarCollectionStatuses(
                                snapshotStatuses = snapshotCollectionStatusMap,
                                personalSubjects = personalSubjects,
                            )
                        } else {
                            persistentMapOf()
                        }
                        if (state.data.collectionStatusMap != nextMap) {
                            reduceData { state.copy(collectionStatusMap = nextMap) }
                        }
                    }
                }
        }
    }

    private fun observeSubjectMutations() {
        viewModelScope.launch {
            personalStateStore.onSubjectUpdated.collect { event ->
                intent {
                    if (currentUserKey() == null || event.id <= 0L) return@intent
                    val nextType = event.data.interest.type
                    val currentMap = state.data.collectionStatusMap
                    val updatedMap = if (nextType != CollectionType.UNKNOWN) {
                        if (currentMap[event.id] == nextType) {
                            currentMap
                        } else {
                            currentMap.toMutableMap().apply { put(event.id, nextType) }.toPersistentMap()
                        }
                    } else {
                        if (!currentMap.containsKey(event.id)) {
                            currentMap
                        } else {
                            currentMap.toMutableMap().apply { remove(event.id) }.toPersistentMap()
                        }
                    }
                    if (updatedMap != currentMap) {
                        reduceData { state.copy(collectionStatusMap = updatedMap) }
                    }
                }
            }
        }
    }

    private fun observeUserSessionChanges() {
        viewModelScope.launch {
            userManager.notification.collect {
                val nextUserKey = currentUserKey()
                if (nextUserKey == activeUserKey) return@collect

                collectionSnapshotJob?.cancel()
                activeUserKey = nextUserKey
                snapshotCollectionStatusMap = emptyMap()
                hasLoadedSnapshotForCurrentUser = false

                intent {
                    val seededMap = if (nextUserKey != null) {
                        mergeCalendarCollectionStatuses(
                            snapshotStatuses = emptyMap(),
                            personalSubjects = personalStateStore.state.value.subjects,
                        )
                    } else {
                        persistentMapOf()
                    }
                    reduceData {
                        state.copy(
                            onlyCollected = false,
                            collectionStatusMap = seededMap,
                        )
                    }
                }

                if (nextUserKey != null) {
                    launchCollectionSnapshotLoad(expectedUserKey = nextUserKey)
                }
            }
        }
    }

    private fun launchCollectionSnapshotLoad(
        expectedUserKey: String,
        forceRefresh: Boolean = false,
    ) {
        collectionSnapshotJob?.cancel()
        collectionSnapshotJob = viewModelScope.launch {
            fetchAndApplyCollectionSnapshot(
                expectedUserKey = expectedUserKey,
                forceRefresh = forceRefresh,
            )
        }
    }

    private suspend fun fetchAndApplyCollectionSnapshot(
        expectedUserKey: String,
        forceRefresh: Boolean = false,
    ) {
        if (currentUserKey() != expectedUserKey) return
        subjectRepository.fetchMyCollectionSnapshot(
            subjectType = SubjectType.ANIME,
            collectionType = CollectionType.UNKNOWN,
            forceRefresh = forceRefresh,
        ).onSuccess { snapshot ->
            if (currentUserKey() != expectedUserKey) return@onSuccess
            val nextSnapshotStatuses = buildMap<Long, Int>(snapshot.items.size) {
                snapshot.items.forEach { subject ->
                    if (subject.id > 0L && subject.interest.type != CollectionType.UNKNOWN) {
                        put(subject.id, subject.interest.type)
                    }
                }
            }
            intent {
                if (currentUserKey() != expectedUserKey) return@intent
                snapshotCollectionStatusMap = nextSnapshotStatuses
                hasLoadedSnapshotForCurrentUser = true
                val merged = mergeCalendarCollectionStatuses(
                    snapshotStatuses = snapshotCollectionStatusMap,
                    personalSubjects = personalStateStore.state.value.subjects,
                )
                reduceData { state.copy(collectionStatusMap = merged) }
            }
        }
    }

    private fun saveCache() {
        writeMultiLevelCache(
            multiLevelCache = multiLevelCache,
            cacheKey = cacheKey,
            options = cacheOptions,
            saveCondition = { it.calendarMap.isNotEmpty() },
        )
    }

    override fun onEvent(event: CalendarEvent.Action) {
        when (event) {
            is CalendarEvent.Action.OnRefresh -> refresh(contentLoading = event.loading)
            CalendarEvent.Action.OnChangeLayoutMode -> onChangeLayoutMode()
            CalendarEvent.Action.OnToggleOnlyCollected -> onToggleOnlyCollected()
            CalendarEvent.Action.OnResetCollectedFilter -> onResetCollectedFilter()
        }
    }

    override suspend fun Syntax<UiState<CalendarState>, UiSideEffect<CalendarSideEffect>>.refreshSync() {
        subjectRepository.fetchCalendar()
            .onFailure { reduceError { it } }
            .onSuccess {
                reduceData { state.copy(calendarMap = it.toPersistentMap()) }
            }

        saveCache()

        currentUserKey()?.let { expectedUserKey ->
            fetchAndApplyCollectionSnapshot(expectedUserKey = expectedUserKey)
        }
    }

    private fun onChangeLayoutMode() = intent {
        reduceData { state.copy(isGrid = !state.isGrid) }

        saveCache()
    }

    private fun onToggleOnlyCollected() = intent {
        val userKey = currentUserKey()
        if (userKey == null) {
            if (state.data.onlyCollected || state.data.collectionStatusMap.isNotEmpty()) {
                reduceData {
                    state.copy(
                        onlyCollected = false,
                        collectionStatusMap = persistentMapOf(),
                    )
                }
            }
            postToast { getString(Res.string.login_first) }
            return@intent
        }

        val nextOnlyCollected = !state.data.onlyCollected
        reduceData { state.copy(onlyCollected = nextOnlyCollected) }

        if (nextOnlyCollected && !hasLoadedSnapshotForCurrentUser) {
            launchCollectionSnapshotLoad(expectedUserKey = userKey)
        }
    }

    private fun onResetCollectedFilter() = intent {
        if (!state.data.onlyCollected) return@intent
        reduceData { state.copy(onlyCollected = false) }
    }
}
