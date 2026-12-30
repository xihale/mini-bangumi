package top.xihale.bangumi.mini.features.main.tab.tracking.business

import androidx.lifecycle.viewModelScope
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_all
import top.xihale.bangumi.mini.core_resource.resources.global_anime
import top.xihale.bangumi.mini.core_resource.resources.global_book
import top.xihale.bangumi.mini.core_resource.resources.global_game
import top.xihale.bangumi.mini.core_resource.resources.global_real
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.postEffect
import top.xihale.bangumi.mini.shared.core.mvi.postToast
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.mvi.reduceError
import top.xihale.bangumi.mini.shared.core.mvi.withActionLoading
import top.xihale.bangumi.mini.shared.core.types.CollectionEpisodeType
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.EpisodeType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.settings.SettingTrackingSortMode
import top.xihale.bangumi.mini.shared.core.utils.formatDate
import top.xihale.bangumi.mini.shared.core.utils.localDayBounds
import top.xihale.bangumi.mini.shared.core.utils.toUiError
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectProgressParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.home.ComposeHomeProgress
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.repository.CollectionRepository
import top.xihale.bangumi.mini.shared.data.repository.SubjectRepository
import top.xihale.bangumi.mini.shared.data.repository.UserRepository
import top.xihale.bangumi.mini.shared.core.types.LoadingState
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toPersistentList
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.orbitmvi.orbit.syntax.Syntax
import kotlin.concurrent.Volatile
import kotlin.time.Clock

/**
 * [TrackingViewModel]
 *
 * @author why
 * @since 2025/1/12
 */
class TrackingViewModel(
    private val userRepository: UserRepository,
    private val collectionRepository: CollectionRepository,
    private val subjectRepository: SubjectRepository,
    private val personalStateStore: PersonalStateStore,
    private val userManager: UserManager,
) : BaseViewModel<TrackingState, TrackingSideEffect, TrackingEvent.Action>() {

    private val flushScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var pendingCommit: PendingCommit? = null
    private var activeOptimisticItem: ComposeHomeProgress? = null
    private var pendingCommitJob: Job? = null
    private var suppressCompletionDialogSubjectId: Long? = null
    private var undoIdSeed: Long = 0L
    private var sortRevision: Long = 0L
    private var filterRevision: Long = 0L
    private var latestSortMode: Int = userManager.settings.ui.trackingSortMode
    private var latestSortDesc: Boolean = userManager.settings.ui.trackingDesc
    private var latestShowGameInAll: Boolean = userManager.settings.ui.trackingShowGameInAll
    private var rawAllOrderIds: List<Long> = emptyList()
    private var rawAnimeOrderIds: List<Long> = emptyList()
    private var rawBookOrderIds: List<Long> = emptyList()
    private var rawRealOrderIds: List<Long> = emptyList()
    private var rawGameOrderIds: List<Long> = emptyList()
    @Volatile
    private var cachedDoingGameSubjects: List<ComposeSubject>? = null
    private var wasLoggedIn: Boolean = userManager.isLogin

    private data class FilteredTrackingTabs(
        val all: ImmutableList<ComposeHomeProgress>,
        val anime: ImmutableList<ComposeHomeProgress>,
        val book: ImmutableList<ComposeHomeProgress>,
        val real: ImmutableList<ComposeHomeProgress>,
        val game: ImmutableList<ComposeHomeProgress>,
    )

    private data class SortedTrackingTabs(
        val all: ImmutableList<ComposeHomeProgress>,
        val anime: ImmutableList<ComposeHomeProgress>,
        val book: ImmutableList<ComposeHomeProgress>,
        val real: ImmutableList<ComposeHomeProgress>,
        val game: ImmutableList<ComposeHomeProgress>,
        val filtered: FilteredTrackingTabs,
        val cardProjections: ImmutableMap<Long, ComposeTrackingCardProjection>,
        val allOrder: ImmutableList<Long>,
        val animeOrder: ImmutableList<Long>,
        val bookOrder: ImmutableList<Long>,
        val realOrder: ImmutableList<Long>,
        val gameOrder: ImmutableList<Long>,
    )

    private data class TrackingQueryResult(
        val all: ImmutableList<ComposeHomeProgress>,
        val anime: ImmutableList<ComposeHomeProgress>,
        val book: ImmutableList<ComposeHomeProgress>,
        val real: ImmutableList<ComposeHomeProgress>,
        val game: ImmutableList<ComposeHomeProgress>,
    )

    private sealed class PendingCommit {
        abstract val id: Long
        abstract val subject: ComposeSubject
        abstract val previousItem: ComposeHomeProgress
        abstract val targetLabel: String
        abstract val isVolume: Boolean

        data class EpisodeBatch(
            override val id: Long,
            override val subject: ComposeSubject,
            override val previousItem: ComposeHomeProgress,
            val episodes: List<ComposeEpisode>,
            override val targetLabel: String,
            override val isVolume: Boolean = false,
        ) : PendingCommit()

        data class SubjectProgress(
            override val id: Long,
            override val subject: ComposeSubject,
            override val previousItem: ComposeHomeProgress,
            val param: CollectionSubjectProgressParam,
            override val targetLabel: String,
            override val isVolume: Boolean,
        ) : PendingCommit()
    }

    init {
        viewModelScope.launch {
            personalStateStore.updateTrackingSuccess
                .filter { it.source != TRACKING_EVENT_SOURCE }
                .collectLatest {
                    onRefreshTrackingData(resetOrder = false)
                }
        }
        viewModelScope.launch {
            userManager.notification.collectLatest {
                val isLoggedIn = userManager.isLogin
                val loginStateChanged = isLoggedIn != wasLoggedIn
                wasLoggedIn = isLoggedIn
                val persistedPins = userManager.settings.ui.pinnedTrackingSubjectIds
                val persistedHintDismissed = userManager.settings.ui.trackingSlideHintDismissed
                val persistedSortMode = userManager.settings.ui.trackingSortMode
                val persistedSortDesc = userManager.settings.ui.trackingDesc
                val persistedShowGameInAll = userManager.settings.ui.trackingShowGameInAll
                intent {
                    val sortOrCompositionChanged = latestSortMode != persistedSortMode ||
                        latestSortDesc != persistedSortDesc ||
                        latestShowGameInAll != persistedShowGameInAll
                    if (sortOrCompositionChanged) {
                        latestSortMode = persistedSortMode
                        latestSortDesc = persistedSortDesc
                        latestShowGameInAll = persistedShowGameInAll
                        applySortChange()
                    } else if (state.data.pinnedSubjectIds != persistedPins ||
                        state.data.trackingSlideHintDismissed != persistedHintDismissed
                    ) {
                        reduceData {
                            state.copy(
                                pinnedSubjectIds = persistedPins,
                                trackingSlideHintDismissed = persistedHintDismissed,
                            )
                        }
                    }
                }
                if (loginStateChanged) {
                    if (isLoggedIn) {
                        refresh(contentLoading = true)
                    } else {
                        clearTrackingStateOnLogout()
                    }
                }
            }
        }
    }

    override fun initBaseState(): UiState<TrackingState> = initBaseLoadingState()

    override fun createInitialState() = TrackingState(
        tabs = persistentListOf(
            ComposeTextTab(SubjectType.UNKNOWN, Res.string.global_all),
            ComposeTextTab(SubjectType.ANIME, Res.string.global_anime),
            ComposeTextTab(SubjectType.BOOK, Res.string.global_book),
            ComposeTextTab(SubjectType.REAL, Res.string.global_real),
            ComposeTextTab(SubjectType.GAME, Res.string.global_game),
        ),
        pinnedSubjectIds = userManager.settings.ui.pinnedTrackingSubjectIds,
        sortMode = userManager.settings.ui.trackingSortMode,
        sortDesc = userManager.settings.ui.trackingDesc,
        showGameInAll = userManager.settings.ui.trackingShowGameInAll,
        trackingSlideHintDismissed = userManager.settings.ui.trackingSlideHintDismissed,
    )

    override fun onEvent(event: TrackingEvent.Action) {
        when (event) {
            is TrackingEvent.Action.OnRefresh -> refresh(contentLoading = event.loading)
            is TrackingEvent.Action.OnUpdateEpisode -> onUpdateEpisode(event.subject, event.eps, event.type)
            is TrackingEvent.Action.OnUpdateSubjectCollection -> onUpdateSubjectCollection(
                subject = event.subject,
                param = event.param,
                fromDialog = event.fromDialog,
            )
            is TrackingEvent.Action.OnUpdateSubjectProgress -> onUpdateSubjectProgress(event.subject, event.param)
            is TrackingEvent.Action.OnScheduleEpisodeProgress -> onScheduleEpisodeProgress(
                subject = event.subject,
                episodes = event.episodes,
                targetLabel = event.targetLabel,
            )
            is TrackingEvent.Action.OnScheduleSubjectProgress -> onScheduleSubjectProgress(
                subject = event.subject,
                param = event.param,
                targetLabel = event.targetLabel,
                isVolume = event.isVolume,
            )
            is TrackingEvent.Action.OnUndoPendingProgress -> onUndoPendingProgress(event.undoId)
            is TrackingEvent.Action.OnLoadSubjectTags -> onLoadSubjectTags(event.subjectId)
            is TrackingEvent.Action.OnLoadMySubjectTags -> onLoadMySubjectTags(event.subjectId)
            is TrackingEvent.Action.OnFilterQueryChange -> onFilterQueryChange(event.query)
            is TrackingEvent.Action.OnToggleFilterAiringToday -> onToggleFilterAiringToday()
            is TrackingEvent.Action.OnToggleFilterHasUnwatchedAired -> onToggleFilterHasUnwatchedAired()
            is TrackingEvent.Action.OnClearFilters -> onClearFilters()
            is TrackingEvent.Action.OnSelectSortMode -> onSelectSortMode(event.sortMode)
            is TrackingEvent.Action.OnToggleSortDirection -> onToggleSortDirection()
            is TrackingEvent.Action.OnTogglePinSubject -> onTogglePinSubject(event.subjectId)
            is TrackingEvent.Action.OnDismissTrackingSlideHint -> onDismissTrackingSlideHint()
            is TrackingEvent.Action.OnRequestMarkSubjectDone -> onRequestMarkSubjectDone(event.subject)
        }
    }

    /**
     * 关闭追番进度 `+` 按钮长按滑动提示，并持久化至本地配置以防重复展示。
     */
    private fun onDismissTrackingSlideHint() = intent {
        if (!userManager.settings.ui.trackingSlideHintDismissed) {
            userManager.updateSettings { current ->
                current.copy(
                    ui = current.ui.copy(
                        trackingSlideHintDismissed = true,
                    ),
                )
            }
        }
        if (!state.data.trackingSlideHintDismissed) {
            reduceData { state.copy(trackingSlideHintDismissed = true) }
        }
    }

    /**
     * 更新内联标题筛选关键词，仅作用于本地列表，不触发网络请求。
     *
     * @param query 新的筛选文本。
     */
    private fun onFilterQueryChange(query: String) = intent {
        reduceData { state.copy(filterQuery = query) }
        recomputeFilteredTabs()
    }

    /**
     * 切换“今日放送”快捷筛选开关。
     */
    private fun onToggleFilterAiringToday() = intent {
        reduceData { state.copy(filterAiringToday = !state.filterAiringToday) }
        recomputeFilteredTabs()
    }

    /**
     * 切换“有未看已播”快捷筛选开关。
     */
    private fun onToggleFilterHasUnwatchedAired() = intent {
        reduceData { state.copy(filterHasUnwatchedAired = !state.filterHasUnwatchedAired) }
        recomputeFilteredTabs()
    }

    /**
     * 重置全部内联筛选条件。
     */
    private fun onClearFilters() = intent {
        reduceData {
            state.copy(
                filterQuery = "",
                filterAiringToday = false,
                filterHasUnwatchedAired = false,
            )
        }
        recomputeFilteredTabs()
    }

    /**
     * 在 [Dispatchers.Default] 上按当前筛选条件重新计算五个分页的预过滤列表，并通过版本号防止过期结果覆盖最新状态。
     */
    private suspend fun Syntax<UiState<TrackingState>, UiSideEffect<TrackingSideEffect>>.recomputeFilteredTabs() {
        val revision = ++filterRevision
        while (revision == filterRevision) {
            val snapshot = state.data
            val snapshotAll = snapshot.progressAll
            val snapshotAnime = snapshot.progressAnime
            val snapshotBook = snapshot.progressBook
            val snapshotReal = snapshot.progressReal
            val snapshotGame = snapshot.progressGame
            val snapshotProjections = snapshot.cardProjections
            val snapshotQuery = snapshot.filterQuery
            val snapshotAiringToday = snapshot.filterAiringToday
            val snapshotHasUnwatchedAired = snapshot.filterHasUnwatchedAired

            val filteredTabs = withContext(Dispatchers.Default) {
                val nowMillis = Clock.System.now().toEpochMilliseconds()
                val todayPrefix = nowMillis.formatDate("yyyy-MM-dd")
                computeFilteredTabs(
                    all = snapshotAll,
                    anime = snapshotAnime,
                    book = snapshotBook,
                    real = snapshotReal,
                    game = snapshotGame,
                    query = snapshotQuery,
                    airingTodayOnly = snapshotAiringToday,
                    hasUnwatchedAiredOnly = snapshotHasUnwatchedAired,
                    nowMillis = nowMillis,
                    todayPrefix = todayPrefix,
                    cardProjections = snapshotProjections,
                )
            }

            var done = false
            reduceData {
                if (revision != filterRevision) {
                    done = true
                    state
                } else if (
                    state.progressAll !== snapshotAll ||
                    state.progressAnime !== snapshotAnime ||
                    state.progressBook !== snapshotBook ||
                    state.progressReal !== snapshotReal ||
                    state.progressGame !== snapshotGame ||
                    state.cardProjections !== snapshotProjections ||
                    state.filterQuery != snapshotQuery ||
                    state.filterAiringToday != snapshotAiringToday ||
                    state.filterHasUnwatchedAired != snapshotHasUnwatchedAired
                ) {
                    state
                } else {
                    done = true
                    state.copy(
                        filteredAll = filteredTabs.all,
                        filteredAnime = filteredTabs.anime,
                        filteredBook = filteredTabs.book,
                        filteredReal = filteredTabs.real,
                        filteredGame = filteredTabs.game,
                    )
                }
            }
            if (done) break
        }
    }

    /**
     * 按当前筛选条件与卡片投影计算五个分页的预过滤结果。
     *
     * @param all 「全部」分页原始列表。
     * @param anime 「动画」分页原始列表。
     * @param book 「书籍」分页原始列表。
     * @param real 「三次元」分页原始列表。
     * @param game 「游戏」分页原始列表。
     * @param query 标题筛选关键词。
     * @param airingTodayOnly 是否仅看今日放送。
     * @param hasUnwatchedAiredOnly 是否仅看存在未看已播剧集的条目。
     * @param nowMillis 当前参考时间戳（毫秒）。
     * @param todayPrefix 今日日期前缀（`yyyy-MM-dd`）。
     * @param cardProjections 预计算的追番卡片投影映射。
     */
    private fun computeFilteredTabs(
        all: List<ComposeHomeProgress>,
        anime: List<ComposeHomeProgress>,
        book: List<ComposeHomeProgress>,
        real: List<ComposeHomeProgress>,
        game: List<ComposeHomeProgress>,
        query: String,
        airingTodayOnly: Boolean,
        hasUnwatchedAiredOnly: Boolean,
        nowMillis: Long,
        todayPrefix: String,
        cardProjections: Map<Long, ComposeTrackingCardProjection>,
    ): FilteredTrackingTabs = FilteredTrackingTabs(
        all = filterTrackingItems(
            items = all,
            subjectType = SubjectType.UNKNOWN,
            query = query,
            airingTodayOnly = airingTodayOnly,
            hasUnwatchedAiredOnly = hasUnwatchedAiredOnly,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
            cardProjections = cardProjections,
        ),
        anime = filterTrackingItems(
            items = anime,
            subjectType = SubjectType.ANIME,
            query = query,
            airingTodayOnly = airingTodayOnly,
            hasUnwatchedAiredOnly = hasUnwatchedAiredOnly,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
            cardProjections = cardProjections,
        ),
        book = filterTrackingItems(
            items = book,
            subjectType = SubjectType.BOOK,
            query = query,
            airingTodayOnly = airingTodayOnly,
            hasUnwatchedAiredOnly = hasUnwatchedAiredOnly,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
            cardProjections = cardProjections,
        ),
        real = filterTrackingItems(
            items = real,
            subjectType = SubjectType.REAL,
            query = query,
            airingTodayOnly = airingTodayOnly,
            hasUnwatchedAiredOnly = hasUnwatchedAiredOnly,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
            cardProjections = cardProjections,
        ),
        game = filterTrackingItems(
            items = game,
            subjectType = SubjectType.GAME,
            query = query,
            airingTodayOnly = airingTodayOnly,
            hasUnwatchedAiredOnly = hasUnwatchedAiredOnly,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
            cardProjections = cardProjections,
        ),
    )

    /**
     * 切换追番进度排序模式，持久化至本地配置并在本地即时重排所有分页列表。
     *
     * @param sortMode 目标排序模式，取值见 [SettingTrackingSortMode]。
     */
    private fun onSelectSortMode(@SettingTrackingSortMode sortMode: Int) = intent {
        val currentDesc = userManager.settings.ui.trackingDesc
        if (latestSortMode == sortMode && state.data.sortMode == sortMode && userManager.settings.ui.trackingSortMode == sortMode) {
            return@intent
        }
        latestSortMode = sortMode
        latestSortDesc = currentDesc
        userManager.updateSettings { current ->
            current.copy(
                ui = current.ui.copy(
                    trackingSortMode = sortMode,
                ),
            )
        }
        latestShowGameInAll = userManager.settings.ui.trackingShowGameInAll
        applySortChange()
    }

    /**
     * 翻转追番进度排序方向，持久化至本地配置并在本地即时重排所有分页列表。
     */
    private fun onToggleSortDirection() = intent {
        val currentSortMode = userManager.settings.ui.trackingSortMode
        val nextDesc = !userManager.settings.ui.trackingDesc
        latestSortMode = currentSortMode
        latestSortDesc = nextDesc
        userManager.updateSettings { current ->
            current.copy(
                ui = current.ui.copy(
                    trackingDesc = nextDesc,
                ),
            )
        }
        latestShowGameInAll = userManager.settings.ui.trackingShowGameInAll
        applySortChange()
    }

    /**
     * 按当前本地配置中的排序模式、方向、置顶与全部页游戏展示开关即时重排五类进度列表并重置缓存顺序。
     */
    private suspend fun Syntax<UiState<TrackingState>, UiSideEffect<TrackingSideEffect>>.applySortChange() {
        val revision = ++sortRevision
        while (revision == sortRevision) {
            val currentUi = userManager.settings.ui
            val effectiveSortMode = currentUi.trackingSortMode
            val effectiveSortDesc = currentUi.trackingDesc
            val effectivePinnedIds = currentUi.pinnedTrackingSubjectIds
            val effectiveHintDismissed = currentUi.trackingSlideHintDismissed
            val effectiveShowGameInAll = currentUi.trackingShowGameInAll
            val snapshot = state.data
            val snapshotAll = snapshot.progressAll
            val snapshotAnime = snapshot.progressAnime
            val snapshotBook = snapshot.progressBook
            val snapshotReal = snapshot.progressReal
            val snapshotGame = snapshot.progressGame
            val snapshotRawAllIds = rawAllOrderIds
            val snapshotRawAnimeIds = rawAnimeOrderIds
            val snapshotRawBookIds = rawBookOrderIds
            val snapshotRawRealIds = rawRealOrderIds
            val snapshotRawGameIds = rawGameOrderIds
            val snapshotQuery = snapshot.filterQuery
            val snapshotAiringToday = snapshot.filterAiringToday
            val snapshotHasUnwatchedAired = snapshot.filterHasUnwatchedAired

            val sortedTabs = withContext(Dispatchers.Default) {
                val nowMillis = Clock.System.now().toEpochMilliseconds()
                val todayPrefix = nowMillis.formatDate("yyyy-MM-dd")
                val todayWeekday = isoWeekdayOf(nowMillis)
                val (dayStartMillis, nextDayStartMillis) = nowMillis.localDayBounds()

                val rawAnime = reorderByRawIds(snapshotAnime, snapshotRawAnimeIds)
                val rawBook = reorderByRawIds(snapshotBook, snapshotRawBookIds)
                val rawReal = reorderByRawIds(snapshotReal, snapshotRawRealIds)
                val rawGame = reorderByRawIds(snapshotGame, snapshotRawGameIds)
                val composedRawAll = buildList(
                    rawAnime.size + rawBook.size + rawReal.size + if (effectiveShowGameInAll) rawGame.size else 0,
                ) {
                    addAll(rawAnime)
                    addAll(rawBook)
                    addAll(rawReal)
                    if (effectiveShowGameInAll) addAll(rawGame)
                }.distinctBy { it.subject.id }
                val rawAll = reorderByRawIds(composedRawAll, snapshotRawAllIds)

                val all = sortTrackingProgress(
                    rawProgresses = rawAll,
                    pinnedIds = effectivePinnedIds,
                    trackingDesc = effectiveSortDesc,
                    sortMode = effectiveSortMode,
                    nowMillis = nowMillis,
                    todayPrefix = todayPrefix,
                    todayWeekday = todayWeekday,
                )
                val anime = sortTrackingProgress(
                    rawProgresses = rawAnime,
                    pinnedIds = effectivePinnedIds,
                    trackingDesc = effectiveSortDesc,
                    sortMode = effectiveSortMode,
                    nowMillis = nowMillis,
                    todayPrefix = todayPrefix,
                    todayWeekday = todayWeekday,
                )
                val book = sortTrackingProgress(
                    rawProgresses = rawBook,
                    pinnedIds = effectivePinnedIds,
                    trackingDesc = effectiveSortDesc,
                    sortMode = effectiveSortMode,
                    nowMillis = nowMillis,
                    todayPrefix = todayPrefix,
                    todayWeekday = todayWeekday,
                )
                val real = sortTrackingProgress(
                    rawProgresses = rawReal,
                    pinnedIds = effectivePinnedIds,
                    trackingDesc = effectiveSortDesc,
                    sortMode = effectiveSortMode,
                    nowMillis = nowMillis,
                    todayPrefix = todayPrefix,
                    todayWeekday = todayWeekday,
                )
                val game = sortTrackingProgress(
                    rawProgresses = rawGame,
                    pinnedIds = effectivePinnedIds,
                    trackingDesc = effectiveSortDesc,
                    sortMode = effectiveSortMode,
                    nowMillis = nowMillis,
                    todayPrefix = todayPrefix,
                    todayWeekday = todayWeekday,
                )
                val cardProjections = buildTrackingCardProjections(
                    items = all,
                    nowMillis = nowMillis,
                    todayPrefix = todayPrefix,
                    dayStartMillis = dayStartMillis,
                    nextDayStartMillis = nextDayStartMillis,
                )
                val filtered = computeFilteredTabs(
                    all = all,
                    anime = anime,
                    book = book,
                    real = real,
                    game = game,
                    query = snapshotQuery,
                    airingTodayOnly = snapshotAiringToday,
                    hasUnwatchedAiredOnly = snapshotHasUnwatchedAired,
                    nowMillis = nowMillis,
                    todayPrefix = todayPrefix,
                    cardProjections = cardProjections,
                )
                SortedTrackingTabs(
                    all = all,
                    anime = anime,
                    book = book,
                    real = real,
                    game = game,
                    filtered = filtered,
                    cardProjections = cardProjections,
                    allOrder = all.map { it.subject.id }.toImmutableList(),
                    animeOrder = anime.map { it.subject.id }.toImmutableList(),
                    bookOrder = book.map { it.subject.id }.toImmutableList(),
                    realOrder = real.map { it.subject.id }.toImmutableList(),
                    gameOrder = game.map { it.subject.id }.toImmutableList(),
                )
            }

            var done = false
            reduceData(forceRefresh = true) {
                if (revision != sortRevision) {
                    done = true
                    state
                } else if (
                    state.progressAll !== snapshotAll ||
                    state.progressAnime !== snapshotAnime ||
                    state.progressBook !== snapshotBook ||
                    state.progressReal !== snapshotReal ||
                    state.progressGame !== snapshotGame ||
                    rawAllOrderIds !== snapshotRawAllIds ||
                    rawAnimeOrderIds !== snapshotRawAnimeIds ||
                    rawBookOrderIds !== snapshotRawBookIds ||
                    rawRealOrderIds !== snapshotRawRealIds ||
                    rawGameOrderIds !== snapshotRawGameIds ||
                    state.filterQuery != snapshotQuery ||
                    state.filterAiringToday != snapshotAiringToday ||
                    state.filterHasUnwatchedAired != snapshotHasUnwatchedAired
                ) {
                    state
                } else {
                    done = true
                    state.copy(
                        progressAll = sortedTabs.all,
                        progressAnime = sortedTabs.anime,
                        progressBook = sortedTabs.book,
                        progressReal = sortedTabs.real,
                        progressGame = sortedTabs.game,
                        filteredAll = sortedTabs.filtered.all,
                        filteredAnime = sortedTabs.filtered.anime,
                        filteredBook = sortedTabs.filtered.book,
                        filteredReal = sortedTabs.filtered.real,
                        filteredGame = sortedTabs.filtered.game,
                        cardProjections = sortedTabs.cardProjections,
                        allOrder = sortedTabs.allOrder,
                        animeOrder = sortedTabs.animeOrder,
                        bookOrder = sortedTabs.bookOrder,
                        realOrder = sortedTabs.realOrder,
                        gameOrder = sortedTabs.gameOrder,
                        pinnedSubjectIds = effectivePinnedIds,
                        sortMode = effectiveSortMode,
                        sortDesc = effectiveSortDesc,
                        showGameInAll = effectiveShowGameInAll,
                        trackingSlideHintDismissed = effectiveHintDismissed,
                    )
                }
            }
            if (done) break
        }
    }

    /**
     * 按服务端原始顺序 [rawOrderIds] 还原列表顺序，确保多次切换排序或翻转方向时基准顺序不漂移。
     *
     * @param items 当前分页进度列表。
     * @param rawOrderIds 服务端原始条目 ID 顺序。
     */
    private fun reorderByRawIds(
        items: List<ComposeHomeProgress>,
        rawOrderIds: List<Long>,
    ): List<ComposeHomeProgress> {
        if (rawOrderIds.isEmpty() || items.size <= 1) return items
        val rawIndexMap = rawOrderIds.withIndex().associate { it.value to it.index }
        return items.sortedBy { rawIndexMap[it.subject.id] ?: Int.MAX_VALUE }
    }

    /**
     * 切换指定条目的置顶状态，持久化至本地配置并立即重排列表同时重置缓存顺序。
     *
     * @param subjectId 目标条目 ID。
     */
    private fun onTogglePinSubject(subjectId: Long) = intent {
        val updatedPins = togglePinnedSubjectId(
            currentPinnedIds = userManager.settings.ui.pinnedTrackingSubjectIds,
            subjectId = subjectId,
        )
        userManager.updateSettings { current ->
            current.copy(
                ui = current.ui.copy(
                    pinnedTrackingSubjectIds = updatedPins,
                ),
            )
        }
        val revision = ++sortRevision
        while (revision == sortRevision) {
            val currentUi = userManager.settings.ui
            val sortMode = currentUi.trackingSortMode
            val sortDesc = currentUi.trackingDesc
            val effectivePins = currentUi.pinnedTrackingSubjectIds
            val snapshot = state.data
            val snapshotAll = snapshot.progressAll
            val snapshotAnime = snapshot.progressAnime
            val snapshotBook = snapshot.progressBook
            val snapshotReal = snapshot.progressReal
            val snapshotGame = snapshot.progressGame
            val snapshotRawAllIds = rawAllOrderIds
            val snapshotRawAnimeIds = rawAnimeOrderIds
            val snapshotRawBookIds = rawBookOrderIds
            val snapshotRawRealIds = rawRealOrderIds
            val snapshotRawGameIds = rawGameOrderIds
            val snapshotQuery = snapshot.filterQuery
            val snapshotAiringToday = snapshot.filterAiringToday
            val snapshotHasUnwatchedAired = snapshot.filterHasUnwatchedAired

            val sortedTabs = withContext(Dispatchers.Default) {
                val nowMillis = Clock.System.now().toEpochMilliseconds()
                val todayPrefix = nowMillis.formatDate("yyyy-MM-dd")
                val todayWeekday = isoWeekdayOf(nowMillis)
                val (dayStartMillis, nextDayStartMillis) = nowMillis.localDayBounds()

                val (all, allOrder) = resortTrackingItemsForPinChange(
                    items = snapshotAll,
                    pinnedIds = effectivePins,
                    baseOrderIds = snapshotRawAllIds,
                    sortMode = sortMode,
                    trackingDesc = sortDesc,
                    nowMillis = nowMillis,
                    todayPrefix = todayPrefix,
                    todayWeekday = todayWeekday,
                )
                val (anime, animeOrder) = resortTrackingItemsForPinChange(
                    items = snapshotAnime,
                    pinnedIds = effectivePins,
                    baseOrderIds = snapshotRawAnimeIds,
                    sortMode = sortMode,
                    trackingDesc = sortDesc,
                    nowMillis = nowMillis,
                    todayPrefix = todayPrefix,
                    todayWeekday = todayWeekday,
                )
                val (book, bookOrder) = resortTrackingItemsForPinChange(
                    items = snapshotBook,
                    pinnedIds = effectivePins,
                    baseOrderIds = snapshotRawBookIds,
                    sortMode = sortMode,
                    trackingDesc = sortDesc,
                    nowMillis = nowMillis,
                    todayPrefix = todayPrefix,
                    todayWeekday = todayWeekday,
                )
                val (real, realOrder) = resortTrackingItemsForPinChange(
                    items = snapshotReal,
                    pinnedIds = effectivePins,
                    baseOrderIds = snapshotRawRealIds,
                    sortMode = sortMode,
                    trackingDesc = sortDesc,
                    nowMillis = nowMillis,
                    todayPrefix = todayPrefix,
                    todayWeekday = todayWeekday,
                )
                val (game, gameOrder) = resortTrackingItemsForPinChange(
                    items = snapshotGame,
                    pinnedIds = effectivePins,
                    baseOrderIds = snapshotRawGameIds,
                    sortMode = sortMode,
                    trackingDesc = sortDesc,
                    nowMillis = nowMillis,
                    todayPrefix = todayPrefix,
                    todayWeekday = todayWeekday,
                )
                val cardProjections = buildTrackingCardProjections(
                    items = all,
                    nowMillis = nowMillis,
                    todayPrefix = todayPrefix,
                    dayStartMillis = dayStartMillis,
                    nextDayStartMillis = nextDayStartMillis,
                )
                val filtered = computeFilteredTabs(
                    all = all,
                    anime = anime,
                    book = book,
                    real = real,
                    game = game,
                    query = snapshotQuery,
                    airingTodayOnly = snapshotAiringToday,
                    hasUnwatchedAiredOnly = snapshotHasUnwatchedAired,
                    nowMillis = nowMillis,
                    todayPrefix = todayPrefix,
                    cardProjections = cardProjections,
                )
                SortedTrackingTabs(
                    all = all,
                    anime = anime,
                    book = book,
                    real = real,
                    game = game,
                    filtered = filtered,
                    cardProjections = cardProjections,
                    allOrder = allOrder,
                    animeOrder = animeOrder,
                    bookOrder = bookOrder,
                    realOrder = realOrder,
                    gameOrder = gameOrder,
                )
            }

            var done = false
            reduceData(forceRefresh = true) {
                if (revision != sortRevision) {
                    done = true
                    state
                } else if (
                    state.progressAll !== snapshotAll ||
                    state.progressAnime !== snapshotAnime ||
                    state.progressBook !== snapshotBook ||
                    state.progressReal !== snapshotReal ||
                    state.progressGame !== snapshotGame ||
                    rawAllOrderIds !== snapshotRawAllIds ||
                    rawAnimeOrderIds !== snapshotRawAnimeIds ||
                    rawBookOrderIds !== snapshotRawBookIds ||
                    rawRealOrderIds !== snapshotRawRealIds ||
                    rawGameOrderIds !== snapshotRawGameIds ||
                    state.filterQuery != snapshotQuery ||
                    state.filterAiringToday != snapshotAiringToday ||
                    state.filterHasUnwatchedAired != snapshotHasUnwatchedAired
                ) {
                    state
                } else {
                    done = true
                    state.copy(
                        progressAll = sortedTabs.all,
                        progressAnime = sortedTabs.anime,
                        progressBook = sortedTabs.book,
                        progressReal = sortedTabs.real,
                        progressGame = sortedTabs.game,
                        filteredAll = sortedTabs.filtered.all,
                        filteredAnime = sortedTabs.filtered.anime,
                        filteredBook = sortedTabs.filtered.book,
                        filteredReal = sortedTabs.filtered.real,
                        filteredGame = sortedTabs.filtered.game,
                        cardProjections = sortedTabs.cardProjections,
                        allOrder = sortedTabs.allOrder,
                        animeOrder = sortedTabs.animeOrder,
                        bookOrder = sortedTabs.bookOrder,
                        realOrder = sortedTabs.realOrder,
                        gameOrder = sortedTabs.gameOrder,
                        pinnedSubjectIds = effectivePins,
                        sortMode = sortMode,
                        sortDesc = sortDesc,
                    )
                }
            }
            if (done) break
        }
    }

    private fun onLoadSubjectTags(subjectId: Long) = intent {
        reduceData {
            state.copy(
                editingSubjectId = subjectId,
                editingCommonTags = persistentListOf(),
                editingMyTags = persistentListOf(),
            )
        }

        val commonTags = subjectRepository.fetchSubjectDetail(subjectId)
            .getOrNull()
            ?.tags
            .orEmpty()

        reduceData {
            if (state.editingSubjectId == subjectId) {
                state.copy(
                    editingCommonTags = commonTags.toPersistentList(),
                )
            } else {
                state
            }
        }
    }

    /**
     * 按需懒加载当前正在编辑条目的用户个人标签，避免打开弹窗时触发网页抓取。
     *
     * @param subjectId 目标条目 ID。
     */
    private fun onLoadMySubjectTags(subjectId: Long) = intent {
        if (subjectId <= 0L) return@intent
        if (state.data.editingSubjectId != subjectId || state.data.editingMyTags.isNotEmpty()) return@intent

        val myTags = subjectRepository.fetchMySubjectTags(subjectId)
            .recover { emptyList() }
            .getOrDefault(emptyList())

        reduceData {
            if (state.editingSubjectId == subjectId) {
                state.copy(editingMyTags = myTags.toPersistentList())
            } else {
                state
            }
        }
    }

    override suspend fun Syntax<UiState<TrackingState>, UiSideEffect<TrackingSideEffect>>.refreshSync() {
        if (!userManager.isLogin) return
        onRefreshTrackingData(resetOrder = true)
    }

    private suspend fun onRefreshTrackingData(resetOrder: Boolean = false) = subIntent {
        if (!userManager.isLogin) return@subIntent
        queryTrackingData()
            .onFailure { reduceError { it } }
            .onSuccess { updateTrackingState(it, resetOrder = resetOrder) }
    }

    private fun clearTrackingStateOnLogout() = intent {
        ++sortRevision
        ++filterRevision
        pendingCommitJob?.cancel()
        pendingCommitJob = null
        pendingCommit = null
        activeOptimisticItem = null
        suppressCompletionDialogSubjectId = null
        rawAllOrderIds = emptyList()
        rawAnimeOrderIds = emptyList()
        rawBookOrderIds = emptyList()
        rawRealOrderIds = emptyList()
        rawGameOrderIds = emptyList()
        cachedDoingGameSubjects = null
        reduceData(forceRefresh = true) {
            state.copy(
                progressAll = persistentListOf(),
                progressAnime = persistentListOf(),
                progressBook = persistentListOf(),
                progressReal = persistentListOf(),
                progressGame = persistentListOf(),
                filteredAll = persistentListOf(),
                filteredAnime = persistentListOf(),
                filteredBook = persistentListOf(),
                filteredReal = persistentListOf(),
                filteredGame = persistentListOf(),
                cardProjections = persistentMapOf(),
                allOrder = persistentListOf(),
                animeOrder = persistentListOf(),
                bookOrder = persistentListOf(),
                realOrder = persistentListOf(),
                gameOrder = persistentListOf(),
                pendingUndo = null,
            )
        }
    }

    private fun onUpdateSubjectCollection(
        subject: ComposeSubject,
        param: CollectionSubjectParam,
        fromDialog: Boolean = false,
    ) = intent {
        flushPendingNow()
        if (fromDialog) {
            reduceData { state.copy(collectionLoading = LoadingState.Loading) }
        }

        withActionLoading(enable = !fromDialog) {
            val refreshGames = subject.type == SubjectType.GAME || subject.type == SubjectType.UNKNOWN
            collectionRepository.submitUpdateSubjectCollection(subject.id, param)
                .mapCatching { queryTrackingData(refreshGames = refreshGames).getOrThrow() }
        }.onFailure {
            if (fromDialog) {
                reduceData { state.copy(collectionLoading = LoadingState.Error(it)) }
            }
        }.onSuccess { data ->
            updateTrackingState(data)
            if (fromDialog) {
                reduceData { state.copy(collectionLoading = LoadingState.NotLoading) }
            }
            val updatedSubject = findUpdatedSubject(data, subject)
                ?: subject.copy(interest = subject.interest.updateFrom(param))
            personalStateStore.emitSubjectUpdated(subject.id, updatedSubject, isMutation = true)
            personalStateStore.emitUpdateTrackingSuccess(subject.id, source = TRACKING_EVENT_SOURCE)
        }
    }

    /**
     * 响应追番卡片上的“标记看完/读完”操作：先落盘该条目可能存在的待提交进度，再唤起预选为“看过/读过”的收藏弹窗。
     *
     * @param subject 目标条目数据。
     */
    private fun onRequestMarkSubjectDone(subject: ComposeSubject) = intent {
        if (pendingCommit?.subject?.id == subject.id) {
            suppressCompletionDialogSubjectId = subject.id
            flushPendingNow()
        }
        val currentItem = findProgressItem(state.data, subject.id)
        val resolvedSubject = if (currentItem != null) {
            currentItem.subject.copy(
                interest = currentItem.interest,
                episodes = currentItem.eps,
            )
        } else {
            subject
        }
        postEffect { TrackingSideEffect.OpenCompletionDialog(resolvedSubject) }
    }

    private fun onUpdateSubjectProgress(subject: ComposeSubject, param: CollectionSubjectProgressParam) = intent {
        flushPendingNow()
        val previousItem = findProgressItem(state.data, subject.id)
        withActionLoading {
            val refreshGames = subject.type == SubjectType.GAME || subject.type == SubjectType.UNKNOWN
            collectionRepository.submitUpdateSubjectProgress(subject.id, param)
                .mapCatching { queryTrackingData(refreshGames = refreshGames).getOrThrow() }
        }.onSuccess { data ->
            updateTrackingState(data)
            val updatedSubject = findUpdatedSubject(data, subject)
                ?: subject.copy(interest = subject.interest.updateFrom(param))
            personalStateStore.emitSubjectUpdated(subject.id, updatedSubject, isMutation = true)
            personalStateStore.emitUpdateTrackingSuccess(subject.id, source = TRACKING_EVENT_SOURCE)
            if (shouldPromptCompletionAfterSubjectProgress(updatedSubject, previousItem, param)) {
                postEffect { TrackingSideEffect.OpenCompletionDialog(updatedSubject) }
            }
        }
    }


    private fun onUpdateEpisode(subject: ComposeSubject, episodes: List<ComposeEpisode>, type: Int) = intent {
        flushPendingNow()
        val previousItem = findProgressItem(state.data, subject.id)
        withActionLoading {
            collectionRepository.submitUpdateUserEpisode(subject.id, episodes, type)
                .mapCatching { queryTrackingData(refreshGames = false).getOrThrow() }
        }.onSuccess { data ->
            updateTrackingState(data)
            val updatedSubject = findUpdatedSubject(data, subject) ?: subject
            personalStateStore.emitSubjectUpdated(subject.id, updatedSubject, isMutation = true)
            personalStateStore.emitUpdateTrackingSuccess(subject.id, source = TRACKING_EVENT_SOURCE)
            if (type == CollectionEpisodeType.DONE &&
                shouldPromptCompletionAfterEpisodeCommit(updatedSubject, previousItem)
            ) {
                postEffect { TrackingSideEffect.OpenCompletionDialog(updatedSubject) }
            }
        }
    }

    /**
     * 乐观更新剧集进度并启动延迟提交计时器；同条目连续操作会合并至同一次撤销窗口。
     */
    private fun onScheduleEpisodeProgress(
        subject: ComposeSubject,
        episodes: List<ComposeEpisode>,
        targetLabel: String,
    ) = intent {
        if (episodes.isEmpty()) return@intent
        val currentItem = findProgressItem(state.data, subject.id) ?: return@intent
        val existing = pendingCommit

        val newCommit: PendingCommit.EpisodeBatch
        val nextId = ++undoIdSeed
        if (existing is PendingCommit.EpisodeBatch && existing.subject.id == subject.id) {
            pendingCommitJob?.cancel()
            val mergedEps = (existing.episodes + episodes)
                .distinctBy { it.id }
                .sortedBy { it.sortOrder }
            newCommit = existing.copy(
                id = nextId,
                episodes = mergedEps,
                targetLabel = targetLabel,
            )
        } else {
            flushPendingNow()
            newCommit = PendingCommit.EpisodeBatch(
                id = nextId,
                subject = subject,
                previousItem = currentItem,
                episodes = episodes.sortedBy { it.sortOrder },
                targetLabel = targetLabel,
            )
        }

        val optimisticItem = applyEpisodeOptimistic(newCommit.previousItem, newCommit.episodes)
        pendingCommit = newCommit
        activeOptimisticItem = optimisticItem
        applyItemReplacement(
            subjectId = subject.id,
            replacement = optimisticItem,
            updatePendingUndo = {
                ComposePendingProgressUndo(
                    id = newCommit.id,
                    subjectId = subject.id,
                    targetLabel = newCommit.targetLabel,
                    isVolume = false,
                )
            },
        )
        startPendingCommitTimer(newCommit.id)
    }

    /**
     * 乐观更新书籍章节或卷数进度并启动延迟提交计时器；同条目同维度连续操作会合并。
     */
    private fun onScheduleSubjectProgress(
        subject: ComposeSubject,
        param: CollectionSubjectProgressParam,
        targetLabel: String,
        isVolume: Boolean,
    ) = intent {
        val currentItem = findProgressItem(state.data, subject.id) ?: return@intent
        val existing = pendingCommit

        val newCommit: PendingCommit.SubjectProgress
        val nextId = ++undoIdSeed
        if (existing is PendingCommit.SubjectProgress &&
            existing.subject.id == subject.id &&
            existing.isVolume == isVolume
        ) {
            pendingCommitJob?.cancel()
            newCommit = existing.copy(
                id = nextId,
                param = param,
                targetLabel = targetLabel,
            )
        } else {
            flushPendingNow()
            newCommit = PendingCommit.SubjectProgress(
                id = nextId,
                subject = subject,
                previousItem = currentItem,
                param = param,
                targetLabel = targetLabel,
                isVolume = isVolume,
            )
        }

        val optimisticItem = applySubjectProgressOptimistic(newCommit.previousItem, newCommit.param)
        pendingCommit = newCommit
        activeOptimisticItem = optimisticItem
        applyItemReplacement(
            subjectId = subject.id,
            replacement = optimisticItem,
            updatePendingUndo = {
                ComposePendingProgressUndo(
                    id = newCommit.id,
                    subjectId = subject.id,
                    targetLabel = newCommit.targetLabel,
                    isVolume = isVolume,
                )
            },
        )
        startPendingCommitTimer(newCommit.id)
    }

    /**
     * 取消尚未提交的进度变更并恢复至操作前快照，不触发任何网络请求。
     */
    private fun onUndoPendingProgress(undoId: Long) = intent {
        val commit = pendingCommit ?: return@intent
        if (commit.id != undoId) return@intent
        pendingCommitJob?.cancel()
        pendingCommitJob = null
        pendingCommit = null
        activeOptimisticItem = null
        applyItemReplacement(
            subjectId = commit.subject.id,
            replacement = commit.previousItem,
            updatePendingUndo = { null },
        )
    }

    private fun startPendingCommitTimer(commitId: Long) {
        pendingCommitJob?.cancel()
        pendingCommitJob = viewModelScope.launch {
            delay(ComposePendingProgressUndo.UNDO_TIMEOUT_MS)
            commitPendingById(commitId)
        }
    }

    private fun flushPendingNow() {
        val commit = pendingCommit ?: return
        pendingCommitJob?.cancel()
        pendingCommitJob = null
        pendingCommit = null
        activeOptimisticItem = null
        executeCommitAsync(commit)
    }

    private fun commitPendingById(commitId: Long) {
        val commit = pendingCommit ?: return
        if (commit.id != commitId) return
        pendingCommitJob = null
        pendingCommit = null
        activeOptimisticItem = null
        intent {
            reduceData {
                if (state.pendingUndo?.id == commitId) state.copy(pendingUndo = null) else state
            }
        }
        executeCommitAsync(commit)
    }

    private fun executeCommitAsync(commit: PendingCommit) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = when (commit) {
                is PendingCommit.EpisodeBatch -> collectionRepository.submitUpdateUserEpisode(
                    subjectId = commit.subject.id,
                    episodes = commit.episodes,
                    type = CollectionEpisodeType.DONE,
                )
                is PendingCommit.SubjectProgress -> collectionRepository.submitUpdateSubjectProgress(
                    subjectId = commit.subject.id,
                    update = commit.param,
                )
            }
            result.onFailure { error ->
                intent {
                    // 仅当当前没有针对该条目的新待提交操作时才回滚至旧快照
                    if (pendingCommit?.subject?.id != commit.subject.id) {
                        applyItemReplacement(
                            subjectId = commit.subject.id,
                            replacement = commit.previousItem,
                        )
                    }
                    postToast { error.toUiError().resolve() }
                }
            }.onSuccess {
                val refreshed = queryTrackingData(refreshGames = commit.subject.type == SubjectType.GAME)
                refreshed.onSuccess { data ->
                    intent {
                        updateTrackingState(data)
                        val updatedSubject = findUpdatedSubject(data, commit.subject)
                            ?: when (commit) {
                                is PendingCommit.SubjectProgress -> {
                                    val optimistic = applySubjectProgressOptimistic(commit.previousItem, commit.param)
                                    optimistic.subject.copy(
                                        interest = optimistic.interest,
                                        episodes = optimistic.eps,
                                    )
                                }
                                is PendingCommit.EpisodeBatch -> {
                                    val optimistic = applyEpisodeOptimistic(commit.previousItem, commit.episodes)
                                    optimistic.subject.copy(
                                        interest = optimistic.interest,
                                        episodes = optimistic.eps,
                                    )
                                }
                            }
                        personalStateStore.emitSubjectUpdated(commit.subject.id, updatedSubject, isMutation = true)
                        personalStateStore.emitUpdateTrackingSuccess(commit.subject.id, source = TRACKING_EVENT_SOURCE)

                        val suppressed = suppressCompletionDialogSubjectId == commit.subject.id
                        if (suppressed) {
                            suppressCompletionDialogSubjectId = null
                        }
                        if (!suppressed && shouldPromptCompletionAfterPendingCommit(commit, updatedSubject)) {
                            postEffect { TrackingSideEffect.OpenCompletionDialog(updatedSubject) }
                        }
                    }
                }
            }
        }
    }

    override fun onCleared() {
        val pending = pendingCommit
        pendingCommit = null
        pendingCommitJob?.cancel()
        pendingCommitJob = null
        activeOptimisticItem = null
        if (pending != null) {
            val repo = collectionRepository
            val scope = flushScope
            scope.launch {
                try {
                    when (pending) {
                        is PendingCommit.EpisodeBatch -> repo.submitUpdateUserEpisode(
                            subjectId = pending.subject.id,
                            episodes = pending.episodes,
                            type = CollectionEpisodeType.DONE,
                        )
                        is PendingCommit.SubjectProgress -> repo.submitUpdateSubjectProgress(
                            subjectId = pending.subject.id,
                            update = pending.param,
                        )
                    }
                } finally {
                    scope.cancel()
                }
            }
        } else {
            flushScope.cancel()
        }
        super.onCleared()
    }

    private fun findProgressItem(state: TrackingState, subjectId: Long): ComposeHomeProgress? {
        return state.progressAnime.firstOrNull { it.subject.id == subjectId }
            ?: state.progressBook.firstOrNull { it.subject.id == subjectId }
            ?: state.progressReal.firstOrNull { it.subject.id == subjectId }
            ?: state.progressGame.firstOrNull { it.subject.id == subjectId }
            ?: state.progressAll.firstOrNull { it.subject.id == subjectId }
    }

    /**
     * 在 [Dispatchers.Default] 上替换单个条目、重算该条目的卡片投影并更新五个分页的预过滤结果。
     *
     * @param subjectId 目标条目 ID。
     * @param replacement 替换后的进度条目。
     * @param updatePendingUndo 可选的撤销提示更新函数。
     */
    private suspend fun Syntax<UiState<TrackingState>, UiSideEffect<TrackingSideEffect>>.applyItemReplacement(
        subjectId: Long,
        replacement: ComposeHomeProgress,
        updatePendingUndo: (ComposePendingProgressUndo?) -> ComposePendingProgressUndo? = { it },
    ) {
        ++filterRevision
        while (true) {
            val snapshot = state.data
            val snapshotAll = snapshot.progressAll
            val snapshotAnime = snapshot.progressAnime
            val snapshotBook = snapshot.progressBook
            val snapshotReal = snapshot.progressReal
            val snapshotGame = snapshot.progressGame
            val snapshotProjections = snapshot.cardProjections
            val snapshotQuery = snapshot.filterQuery
            val snapshotAiringToday = snapshot.filterAiringToday
            val snapshotHasUnwatchedAired = snapshot.filterHasUnwatchedAired

            val updated = withContext(Dispatchers.Default) {
                val nowMillis = Clock.System.now().toEpochMilliseconds()
                val todayPrefix = nowMillis.formatDate("yyyy-MM-dd")
                val (dayStartMillis, nextDayStartMillis) = nowMillis.localDayBounds()

                val nextAll = snapshotAll.replaceById(subjectId, replacement)
                val nextAnime = snapshotAnime.replaceById(subjectId, replacement)
                val nextBook = snapshotBook.replaceById(subjectId, replacement)
                val nextReal = snapshotReal.replaceById(subjectId, replacement)
                val nextGame = snapshotGame.replaceById(subjectId, replacement)

                val nextProjections = if (replacement.eps.isNotEmpty()) {
                    val newProjection = buildTrackingCardProjection(
                        item = replacement,
                        nowMillis = nowMillis,
                        todayPrefix = todayPrefix,
                        dayStartMillis = dayStartMillis,
                        nextDayStartMillis = nextDayStartMillis,
                    )
                    snapshotProjections.toMutableMap().apply {
                        put(subjectId, newProjection)
                    }.toPersistentMap()
                } else if (subjectId in snapshotProjections) {
                    snapshotProjections.toMutableMap().apply {
                        remove(subjectId)
                    }.toPersistentMap()
                } else {
                    snapshotProjections
                }

                val nextFiltered = computeFilteredTabs(
                    all = nextAll,
                    anime = nextAnime,
                    book = nextBook,
                    real = nextReal,
                    game = nextGame,
                    query = snapshotQuery,
                    airingTodayOnly = snapshotAiringToday,
                    hasUnwatchedAiredOnly = snapshotHasUnwatchedAired,
                    nowMillis = nowMillis,
                    todayPrefix = todayPrefix,
                    cardProjections = nextProjections,
                )
                SortedTrackingTabs(
                    all = nextAll,
                    anime = nextAnime,
                    book = nextBook,
                    real = nextReal,
                    game = nextGame,
                    filtered = nextFiltered,
                    cardProjections = nextProjections,
                    allOrder = snapshot.allOrder,
                    animeOrder = snapshot.animeOrder,
                    bookOrder = snapshot.bookOrder,
                    realOrder = snapshot.realOrder,
                    gameOrder = snapshot.gameOrder,
                )
            }

            var done = false
            reduceData(forceRefresh = true) {
                if (
                    state.progressAll !== snapshotAll ||
                    state.progressAnime !== snapshotAnime ||
                    state.progressBook !== snapshotBook ||
                    state.progressReal !== snapshotReal ||
                    state.progressGame !== snapshotGame ||
                    state.cardProjections !== snapshotProjections ||
                    state.filterQuery != snapshotQuery ||
                    state.filterAiringToday != snapshotAiringToday ||
                    state.filterHasUnwatchedAired != snapshotHasUnwatchedAired
                ) {
                    state
                } else {
                    done = true
                    state.copy(
                        progressAll = updated.all,
                        progressAnime = updated.anime,
                        progressBook = updated.book,
                        progressReal = updated.real,
                        progressGame = updated.game,
                        filteredAll = updated.filtered.all,
                        filteredAnime = updated.filtered.anime,
                        filteredBook = updated.filtered.book,
                        filteredReal = updated.filtered.real,
                        filteredGame = updated.filtered.game,
                        cardProjections = updated.cardProjections,
                        pendingUndo = updatePendingUndo(state.pendingUndo),
                    )
                }
            }
            if (done) break
        }
    }

    private fun ImmutableList<ComposeHomeProgress>.replaceById(
        subjectId: Long,
        replacement: ComposeHomeProgress,
    ): ImmutableList<ComposeHomeProgress> {
        val index = indexOfFirst { it.subject.id == subjectId }
        if (index < 0) return this
        return toMutableList().apply { set(index, replacement) }.toImmutableList()
    }

    private fun applyEpisodeOptimistic(
        baseItem: ComposeHomeProgress,
        episodes: List<ComposeEpisode>,
    ): ComposeHomeProgress {
        val episodeIds = episodes.mapTo(HashSet(episodes.size)) { it.id }
        val updatedEps = baseItem.eps.map { ep ->
            if (ep.id in episodeIds) {
                ep.copy(collection = ep.collection.copy(status = CollectionEpisodeType.DONE))
            } else {
                ep
            }
        }.toImmutableList()
        val hasMainEps = updatedEps.any { it.episodeType == EpisodeType.TYPE_MAIN }
        val mainEps = if (hasMainEps) {
            updatedEps.filter { it.episodeType == EpisodeType.TYPE_MAIN }
        } else {
            updatedEps
        }
        val watchedCount = if (hasMainEps) {
            mainEps.count { it.collection.status == CollectionEpisodeType.DONE }
        } else {
            val newlyDoneCount = baseItem.eps.count {
                it.id in episodeIds && it.collection.status != CollectionEpisodeType.DONE
            }
            val raw = baseItem.interest.epStatus + newlyDoneCount
            if (baseItem.subject.eps > 0) raw.coerceAtMost(baseItem.subject.eps) else raw
        }
        val nextUnwatched = mainEps.firstOrNull { it.collection.status != CollectionEpisodeType.DONE }
            ?: ComposeEpisode.Empty
        val newPercent = if (baseItem.subject.eps > 0) {
            (watchedCount.toDouble() / baseItem.subject.eps).coerceIn(0.0, 1.0)
        } else {
            baseItem.percent
        }
        return baseItem.copy(
            interest = baseItem.interest.copy(epStatus = watchedCount),
            percent = newPercent,
            lastUnwatchedEp = nextUnwatched,
            eps = updatedEps,
        )
    }

    private fun applySubjectProgressOptimistic(
        baseItem: ComposeHomeProgress,
        param: CollectionSubjectProgressParam,
    ): ComposeHomeProgress {
        val newEpStatus = param.epStatus ?: baseItem.interest.epStatus
        val newVolStatus = param.volStatus ?: baseItem.interest.volStatus
        val newPercent = if (baseItem.subject.eps > 0) {
            (newEpStatus.toDouble() / baseItem.subject.eps).coerceIn(0.0, 1.0)
        } else {
            baseItem.percent
        }
        return baseItem.copy(
            interest = baseItem.interest.copy(
                epStatus = newEpStatus,
                volStatus = newVolStatus,
            ),
            percent = newPercent,
        )
    }

    private fun shouldPromptCompletionAfterPendingCommit(
        commit: PendingCommit,
        updatedSubject: ComposeSubject,
    ): Boolean = when (commit) {
        is PendingCommit.EpisodeBatch -> shouldPromptCompletionAfterEpisodeCommit(
            updatedSubject = updatedSubject,
            previousItem = commit.previousItem,
        )
        is PendingCommit.SubjectProgress -> shouldPromptCompletionAfterSubjectProgress(
            updatedSubject = updatedSubject,
            previousItem = commit.previousItem,
            param = commit.param,
        )
    }

    private fun shouldPromptCompletionAfterEpisodeCommit(
        updatedSubject: ComposeSubject,
        previousItem: ComposeHomeProgress?,
    ): Boolean {
        if (updatedSubject.interest.type == CollectionType.DONE) return false
        val mainEps = updatedSubject.episodes.filter { it.episodeType == EpisodeType.TYPE_MAIN }
        if (mainEps.isNotEmpty()) {
            val allMainDone = mainEps.all { it.collection.status == CollectionEpisodeType.DONE }
            val hadUnwatchedBefore = previousItem?.eps
                ?.filter { it.episodeType == EpisodeType.TYPE_MAIN }
                ?.any { it.collection.status != CollectionEpisodeType.DONE }
                ?: true
            if (allMainDone && hadUnwatchedBefore) return true
        }
        val totalEps = updatedSubject.eps
        if (totalEps > 0) {
            val reachedTotal = updatedSubject.interest.epStatus >= totalEps
            val wasBelowTotal = previousItem == null || previousItem.interest.epStatus < totalEps
            return reachedTotal && wasBelowTotal
        }
        return false
    }

    private fun shouldPromptCompletionAfterSubjectProgress(
        updatedSubject: ComposeSubject,
        previousItem: ComposeHomeProgress?,
        param: CollectionSubjectProgressParam,
    ): Boolean {
        if (updatedSubject.interest.type == CollectionType.DONE) return false
        val completedChapters = param.epStatus != null &&
            updatedSubject.eps > 0 &&
            updatedSubject.interest.epStatus >= updatedSubject.eps &&
            (previousItem == null || previousItem.interest.epStatus < updatedSubject.eps)
        val completedVolumes = param.volStatus != null &&
            updatedSubject.volumes > 0 &&
            updatedSubject.interest.volStatus >= updatedSubject.volumes &&
            (previousItem == null || previousItem.interest.volStatus < updatedSubject.volumes)
        return completedChapters || completedVolumes
    }

    private fun findUpdatedSubject(
        data: TrackingQueryResult,
        fallback: ComposeSubject,
    ): ComposeSubject? {
        val progress = data.anime.firstOrNull { it.subject.id == fallback.id }
            ?: data.book.firstOrNull { it.subject.id == fallback.id }
            ?: data.real.firstOrNull { it.subject.id == fallback.id }
            ?: data.game.firstOrNull { it.subject.id == fallback.id }
            ?: data.all.firstOrNull { it.subject.id == fallback.id }
            ?: return null
        return progress.subject.copy(
            interest = progress.interest,
            episodes = progress.eps,
        )
    }

    private companion object {
        const val TRACKING_EVENT_SOURCE = "tracking_view_model"
    }

    private suspend fun Syntax<UiState<TrackingState>, UiSideEffect<TrackingSideEffect>>.updateTrackingState(
        data: TrackingQueryResult,
        resetOrder: Boolean = false,
    ) {
        val activePending = pendingCommit
        val optimistic = activeOptimisticItem
        val overlaid = if (activePending != null && optimistic != null) {
            TrackingQueryResult(
                all = data.all.replaceById(activePending.subject.id, optimistic),
                anime = data.anime.replaceById(activePending.subject.id, optimistic),
                book = data.book.replaceById(activePending.subject.id, optimistic),
                real = data.real.replaceById(activePending.subject.id, optimistic),
                game = data.game.replaceById(activePending.subject.id, optimistic),
            )
        } else {
            data
        }
        val persistedPins = userManager.settings.ui.pinnedTrackingSubjectIds
        val persistedSortMode = userManager.settings.ui.trackingSortMode
        val persistedSortDesc = userManager.settings.ui.trackingDesc
        val persistedShowGameInAll = userManager.settings.ui.trackingShowGameInAll
        latestShowGameInAll = persistedShowGameInAll

        ++filterRevision
        while (true) {
            val snapshot = state.data
            val snapshotAllOrder = snapshot.allOrder
            val snapshotAnimeOrder = snapshot.animeOrder
            val snapshotBookOrder = snapshot.bookOrder
            val snapshotRealOrder = snapshot.realOrder
            val snapshotGameOrder = snapshot.gameOrder
            val snapshotQuery = snapshot.filterQuery
            val snapshotAiringToday = snapshot.filterAiringToday
            val snapshotHasUnwatchedAired = snapshot.filterHasUnwatchedAired

            val prepared = withContext(Dispatchers.Default) {
                val nowMillis = Clock.System.now().toEpochMilliseconds()
                val todayPrefix = nowMillis.formatDate("yyyy-MM-dd")
                val (dayStartMillis, nextDayStartMillis) = nowMillis.localDayBounds()

                // 显式下拉刷新时清空缓存顺序以按最新置顶/放送状态重排；普通单集点选保留稳定位置
                val (all, allOrder) = overlaid.all.stableSort(if (resetOrder) emptyList() else snapshotAllOrder)
                val (anime, animeOrder) = overlaid.anime.stableSort(if (resetOrder) emptyList() else snapshotAnimeOrder)
                val (book, bookOrder) = overlaid.book.stableSort(if (resetOrder) emptyList() else snapshotBookOrder)
                val (real, realOrder) = overlaid.real.stableSort(if (resetOrder) emptyList() else snapshotRealOrder)
                val (game, gameOrder) = overlaid.game.stableSort(if (resetOrder) emptyList() else snapshotGameOrder)

                val cardProjections = buildTrackingCardProjections(
                    items = all,
                    nowMillis = nowMillis,
                    todayPrefix = todayPrefix,
                    dayStartMillis = dayStartMillis,
                    nextDayStartMillis = nextDayStartMillis,
                )
                val filtered = computeFilteredTabs(
                    all = all,
                    anime = anime,
                    book = book,
                    real = real,
                    game = game,
                    query = snapshotQuery,
                    airingTodayOnly = snapshotAiringToday,
                    hasUnwatchedAiredOnly = snapshotHasUnwatchedAired,
                    nowMillis = nowMillis,
                    todayPrefix = todayPrefix,
                    cardProjections = cardProjections,
                )
                SortedTrackingTabs(
                    all = all,
                    anime = anime,
                    book = book,
                    real = real,
                    game = game,
                    filtered = filtered,
                    cardProjections = cardProjections,
                    allOrder = allOrder,
                    animeOrder = animeOrder,
                    bookOrder = bookOrder,
                    realOrder = realOrder,
                    gameOrder = gameOrder,
                )
            }

            var done = false
            reduceData(forceRefresh = true) {
                if (
                    state.allOrder !== snapshotAllOrder ||
                    state.animeOrder !== snapshotAnimeOrder ||
                    state.bookOrder !== snapshotBookOrder ||
                    state.realOrder !== snapshotRealOrder ||
                    state.gameOrder !== snapshotGameOrder ||
                    state.filterQuery != snapshotQuery ||
                    state.filterAiringToday != snapshotAiringToday ||
                    state.filterHasUnwatchedAired != snapshotHasUnwatchedAired
                ) {
                    state
                } else {
                    done = true
                    state.copy(
                        progressAll = prepared.all,
                        progressAnime = prepared.anime,
                        progressBook = prepared.book,
                        progressReal = prepared.real,
                        progressGame = prepared.game,
                        filteredAll = prepared.filtered.all,
                        filteredAnime = prepared.filtered.anime,
                        filteredBook = prepared.filtered.book,
                        filteredReal = prepared.filtered.real,
                        filteredGame = prepared.filtered.game,
                        cardProjections = prepared.cardProjections,
                        allOrder = prepared.allOrder,
                        animeOrder = prepared.animeOrder,
                        bookOrder = prepared.bookOrder,
                        realOrder = prepared.realOrder,
                        gameOrder = prepared.gameOrder,
                        pinnedSubjectIds = persistedPins,
                        sortMode = persistedSortMode,
                        sortDesc = persistedSortDesc,
                        showGameInAll = persistedShowGameInAll,
                    )
                }
            }
            if (done) break
        }
    }

    /**
     * 稳定排序逻辑：
     * 1. 首次加载时（oldOrder 为空），完全遵循服务端返回的顺序。
     * 2. 后续刷新时，已存在的条目固定在原位，新条目追加到列表末尾。
     */
    private fun List<ComposeHomeProgress>.stableSort(
        oldOrder: List<Long>,
    ): Pair<ImmutableList<ComposeHomeProgress>, SerializeList<Long>> {
        val oldOrderSet = oldOrder.toHashSet()
        // 过滤出当前列表里不在旧顺序中的新 ID
        val newIds = mapNotNull { progress ->
            val id = progress.subject.id
            if (oldOrderSet.add(id)) id else null
        }
        // 合并顺序：旧顺序 + 新条目 ID
        val newOrder = (oldOrder + newIds).toImmutableList()

        // 构建 ID 到索引的映射，用于快速排序
        val idToIndex = newOrder.withIndex().associate { it.value to it.index }
        val sortedList = sortedBy { idToIndex[it.subject.id] ?: Int.MAX_VALUE }.toImmutableList()

        return sortedList to newOrder
    }

    private fun ComposeSubject.toGameHomeProgress(): ComposeHomeProgress {
        val normalizedSubject = if (type == SubjectType.GAME) this else copy(type = SubjectType.GAME)
        return ComposeHomeProgress(
            subject = normalizedSubject,
            interest = normalizedSubject.interest,
            percent = 0.0,
            todayOnAir = false,
            eps = persistentListOf(),
        )
    }

    /**
     * 查询追番首页与「在玩」游戏收藏数据并汇总各分页结果。
     *
     * @param refreshGames 是否强制重新拉取「在玩」游戏列表；为 false 且存在缓存时直接复用缓存。
     * @return 汇总后的追番查询结果。
     */
    private suspend fun queryTrackingData(
        refreshGames: Boolean = true,
    ): Result<TrackingQueryResult> {
        return coroutineScope {
            val cachedGames = if (!refreshGames) cachedDoingGameSubjects else null
            val homeDeferred = async { userRepository.fetchUserHomeInfo() }
            val gameDeferred = if (cachedGames == null) {
                async {
                    try {
                        collectionRepository.fetchMyDoingGameCollections()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Throwable) {
                        Result.failure(e)
                    }
                }
            } else {
                null
            }
            val homeResult = homeDeferred.await()
            if (homeResult.isFailure) {
                gameDeferred?.cancel()
                return@coroutineScope Result.failure(homeResult.exceptionOrNull()!!)
            }
            val homeInfo = homeResult.getOrThrow()
            val gameSubjects = if (gameDeferred != null) {
                val gameResult = gameDeferred.await()
                gameResult.onSuccess { cachedDoingGameSubjects = it }
                gameResult.getOrDefault(emptyList())
            } else {
                cachedGames.orEmpty()
            }

            Result.success(
                withContext(Dispatchers.Default) {
                    val sortMode = userManager.settings.ui.trackingSortMode
                    val trackingDesc = userManager.settings.ui.trackingDesc
                    val pinnedIds = userManager.settings.ui.pinnedTrackingSubjectIds
                    val showGameInAll = userManager.settings.ui.trackingShowGameInAll

                    val rawHomeTracked = homeInfo.progress.filter { progress ->
                        progress.subject.type == SubjectType.ANIME ||
                            progress.subject.type == SubjectType.BOOK ||
                            progress.subject.type == SubjectType.REAL
                    }
                    val rawGame = (
                        gameSubjects.map { it.toGameHomeProgress() } +
                            homeInfo.progress.filter { it.subject.type == SubjectType.GAME }
                        ).distinctBy { it.subject.id }

                    rawAnimeOrderIds = rawHomeTracked
                        .filter { it.subject.type == SubjectType.ANIME }
                        .map { it.subject.id }
                    rawBookOrderIds = rawHomeTracked
                        .filter { it.subject.type == SubjectType.BOOK }
                        .map { it.subject.id }
                    rawRealOrderIds = rawHomeTracked
                        .filter { it.subject.type == SubjectType.REAL }
                        .map { it.subject.id }
                    rawGameOrderIds = rawGame.map { it.subject.id }
                    rawAllOrderIds = (rawHomeTracked.map { it.subject.id } + rawGameOrderIds).distinct()

                    val sortedHomeProgress = sortTrackingProgress(
                        rawProgresses = rawHomeTracked,
                        pinnedIds = pinnedIds,
                        trackingDesc = trackingDesc,
                        sortMode = sortMode,
                    )
                    val progressAnime = sortedHomeProgress
                        .filter { progress -> progress.subject.type == SubjectType.ANIME }
                        .toImmutableList()
                    val progressBook = sortedHomeProgress
                        .filter { progress -> progress.subject.type == SubjectType.BOOK }
                        .toImmutableList()
                    val progressReal = sortedHomeProgress
                        .filter { progress -> progress.subject.type == SubjectType.REAL }
                        .toImmutableList()
                    val progressGame = sortTrackingProgress(
                        rawProgresses = rawGame,
                        pinnedIds = pinnedIds,
                        trackingDesc = trackingDesc,
                        sortMode = sortMode,
                    )
                    val rawAll = if (showGameInAll) {
                        (rawHomeTracked + rawGame).distinctBy { it.subject.id }
                    } else {
                        rawHomeTracked
                    }
                    val progressAll = sortTrackingProgress(
                        rawProgresses = rawAll,
                        pinnedIds = pinnedIds,
                        trackingDesc = trackingDesc,
                        sortMode = sortMode,
                    )

                    TrackingQueryResult(
                        all = progressAll,
                        anime = progressAnime,
                        book = progressBook,
                        real = progressReal,
                        game = progressGame,
                    )
                },
            )
        }
    }
}