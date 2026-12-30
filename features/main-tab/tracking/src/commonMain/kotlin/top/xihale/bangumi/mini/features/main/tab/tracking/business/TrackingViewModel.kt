package top.xihale.bangumi.mini.features.main.tab.tracking.business

import androidx.lifecycle.viewModelScope
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_anime
import top.xihale.bangumi.mini.core_resource.resources.global_book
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
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toPersistentList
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
    private var latestSortMode: Int = userManager.settings.ui.trackingSortMode
    private var latestSortDesc: Boolean = userManager.settings.ui.trackingDesc
    private var rawAnimeOrderIds: List<Long> = emptyList()
    private var rawBookOrderIds: List<Long> = emptyList()
    private var rawRealOrderIds: List<Long> = emptyList()
    private var wasLoggedIn: Boolean = userManager.isLogin

    private data class SortedTrackingTabs(
        val anime: ImmutableList<ComposeHomeProgress>,
        val book: ImmutableList<ComposeHomeProgress>,
        val real: ImmutableList<ComposeHomeProgress>,
        val animeOrder: ImmutableList<Long>,
        val bookOrder: ImmutableList<Long>,
        val realOrder: ImmutableList<Long>,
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
                intent {
                    val sortChanged = latestSortMode != persistedSortMode ||
                        latestSortDesc != persistedSortDesc
                    if (sortChanged) {
                        latestSortMode = persistedSortMode
                        latestSortDesc = persistedSortDesc
                        applySortChange(
                            sortMode = persistedSortMode,
                            sortDesc = persistedSortDesc,
                            pinnedIds = persistedPins,
                            hintDismissed = persistedHintDismissed,
                        )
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
            ComposeTextTab(SubjectType.ANIME, Res.string.global_anime),
            ComposeTextTab(SubjectType.BOOK, Res.string.global_book),
            ComposeTextTab(SubjectType.REAL, Res.string.global_real),
        ),
        pinnedSubjectIds = userManager.settings.ui.pinnedTrackingSubjectIds,
        sortMode = userManager.settings.ui.trackingSortMode,
        sortDesc = userManager.settings.ui.trackingDesc,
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
    }

    /**
     * 切换“今日放送”快捷筛选开关。
     */
    private fun onToggleFilterAiringToday() = intent {
        reduceData { state.copy(filterAiringToday = !state.filterAiringToday) }
    }

    /**
     * 切换“有未看已播”快捷筛选开关。
     */
    private fun onToggleFilterHasUnwatchedAired() = intent {
        reduceData { state.copy(filterHasUnwatchedAired = !state.filterHasUnwatchedAired) }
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
    }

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
        val persistedPins = userManager.settings.ui.pinnedTrackingSubjectIds
        val persistedHintDismissed = userManager.settings.ui.trackingSlideHintDismissed
        applySortChange(
            sortMode = sortMode,
            sortDesc = currentDesc,
            pinnedIds = persistedPins,
            hintDismissed = persistedHintDismissed,
        )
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
        val persistedPins = userManager.settings.ui.pinnedTrackingSubjectIds
        val persistedHintDismissed = userManager.settings.ui.trackingSlideHintDismissed
        applySortChange(
            sortMode = currentSortMode,
            sortDesc = nextDesc,
            pinnedIds = persistedPins,
            hintDismissed = persistedHintDismissed,
        )
    }

    /**
     * 按给定排序模式与方向在本地即时重排三类进度列表并重置缓存顺序。
     *
     * @param sortMode 目标排序模式。
     * @param sortDesc 目标排序方向。
     * @param pinnedIds 当前置顶条目 ID 列表。
     * @param hintDismissed 当前滑动提示关闭状态。
     */
    private suspend fun Syntax<UiState<TrackingState>, UiSideEffect<TrackingSideEffect>>.applySortChange(
        @SettingTrackingSortMode sortMode: Int,
        sortDesc: Boolean,
        pinnedIds: SerializeList<Long>,
        hintDismissed: Boolean,
    ) {
        val revision = ++sortRevision
        while (revision == sortRevision) {
            val snapshot = state.data
            val snapshotAnime = snapshot.progressAnime
            val snapshotBook = snapshot.progressBook
            val snapshotReal = snapshot.progressReal
            val snapshotRawAnimeIds = rawAnimeOrderIds
            val snapshotRawBookIds = rawBookOrderIds
            val snapshotRawRealIds = rawRealOrderIds

            val sortedTabs = withContext(Dispatchers.Default) {
                val nowMillis = Clock.System.now().toEpochMilliseconds()
                val todayPrefix = nowMillis.formatDate("yyyy-MM-dd")
                val todayWeekday = isoWeekdayOf(nowMillis)

                val rawAnime = reorderByRawIds(snapshotAnime, snapshotRawAnimeIds)
                val rawBook = reorderByRawIds(snapshotBook, snapshotRawBookIds)
                val rawReal = reorderByRawIds(snapshotReal, snapshotRawRealIds)

                val anime = sortTrackingProgress(
                    rawProgresses = rawAnime,
                    pinnedIds = pinnedIds,
                    trackingDesc = sortDesc,
                    sortMode = sortMode,
                    nowMillis = nowMillis,
                    todayPrefix = todayPrefix,
                    todayWeekday = todayWeekday,
                )
                val book = sortTrackingProgress(
                    rawProgresses = rawBook,
                    pinnedIds = pinnedIds,
                    trackingDesc = sortDesc,
                    sortMode = sortMode,
                    nowMillis = nowMillis,
                    todayPrefix = todayPrefix,
                    todayWeekday = todayWeekday,
                )
                val real = sortTrackingProgress(
                    rawProgresses = rawReal,
                    pinnedIds = pinnedIds,
                    trackingDesc = sortDesc,
                    sortMode = sortMode,
                    nowMillis = nowMillis,
                    todayPrefix = todayPrefix,
                    todayWeekday = todayWeekday,
                )
                SortedTrackingTabs(
                    anime = anime,
                    book = book,
                    real = real,
                    animeOrder = anime.map { it.subject.id }.toImmutableList(),
                    bookOrder = book.map { it.subject.id }.toImmutableList(),
                    realOrder = real.map { it.subject.id }.toImmutableList(),
                )
            }

            var done = false
            reduceData(forceRefresh = true) {
                if (revision != sortRevision) {
                    done = true
                    state
                } else if (
                    state.progressAnime !== snapshotAnime ||
                    state.progressBook !== snapshotBook ||
                    state.progressReal !== snapshotReal ||
                    rawAnimeOrderIds !== snapshotRawAnimeIds ||
                    rawBookOrderIds !== snapshotRawBookIds ||
                    rawRealOrderIds !== snapshotRawRealIds
                ) {
                    state
                } else {
                    done = true
                    state.copy(
                        progressAnime = sortedTabs.anime,
                        progressBook = sortedTabs.book,
                        progressReal = sortedTabs.real,
                        animeOrder = sortedTabs.animeOrder,
                        bookOrder = sortedTabs.bookOrder,
                        realOrder = sortedTabs.realOrder,
                        pinnedSubjectIds = pinnedIds,
                        sortMode = sortMode,
                        sortDesc = sortDesc,
                        trackingSlideHintDismissed = hintDismissed,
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
        val sortMode = userManager.settings.ui.trackingSortMode
        val sortDesc = userManager.settings.ui.trackingDesc
        val revision = ++sortRevision
        userManager.updateSettings { current ->
            current.copy(
                ui = current.ui.copy(
                    pinnedTrackingSubjectIds = updatedPins,
                ),
            )
        }
        while (revision == sortRevision) {
            val snapshot = state.data
            val snapshotAnime = snapshot.progressAnime
            val snapshotBook = snapshot.progressBook
            val snapshotReal = snapshot.progressReal
            val snapshotRawAnimeIds = rawAnimeOrderIds
            val snapshotRawBookIds = rawBookOrderIds
            val snapshotRawRealIds = rawRealOrderIds

            val sortedTabs = withContext(Dispatchers.Default) {
                val nowMillis = Clock.System.now().toEpochMilliseconds()
                val todayPrefix = nowMillis.formatDate("yyyy-MM-dd")
                val todayWeekday = isoWeekdayOf(nowMillis)

                val (anime, animeOrder) = resortTrackingItemsForPinChange(
                    items = snapshotAnime,
                    pinnedIds = updatedPins,
                    baseOrderIds = snapshotRawAnimeIds,
                    sortMode = sortMode,
                    trackingDesc = sortDesc,
                    nowMillis = nowMillis,
                    todayPrefix = todayPrefix,
                    todayWeekday = todayWeekday,
                )
                val (book, bookOrder) = resortTrackingItemsForPinChange(
                    items = snapshotBook,
                    pinnedIds = updatedPins,
                    baseOrderIds = snapshotRawBookIds,
                    sortMode = sortMode,
                    trackingDesc = sortDesc,
                    nowMillis = nowMillis,
                    todayPrefix = todayPrefix,
                    todayWeekday = todayWeekday,
                )
                val (real, realOrder) = resortTrackingItemsForPinChange(
                    items = snapshotReal,
                    pinnedIds = updatedPins,
                    baseOrderIds = snapshotRawRealIds,
                    sortMode = sortMode,
                    trackingDesc = sortDesc,
                    nowMillis = nowMillis,
                    todayPrefix = todayPrefix,
                    todayWeekday = todayWeekday,
                )
                SortedTrackingTabs(
                    anime = anime,
                    book = book,
                    real = real,
                    animeOrder = animeOrder,
                    bookOrder = bookOrder,
                    realOrder = realOrder,
                )
            }

            var done = false
            reduceData(forceRefresh = true) {
                if (revision != sortRevision) {
                    done = true
                    state
                } else if (
                    state.progressAnime !== snapshotAnime ||
                    state.progressBook !== snapshotBook ||
                    state.progressReal !== snapshotReal ||
                    rawAnimeOrderIds !== snapshotRawAnimeIds ||
                    rawBookOrderIds !== snapshotRawBookIds ||
                    rawRealOrderIds !== snapshotRawRealIds
                ) {
                    state
                } else {
                    done = true
                    state.copy(
                        progressAnime = sortedTabs.anime,
                        progressBook = sortedTabs.book,
                        progressReal = sortedTabs.real,
                        animeOrder = sortedTabs.animeOrder,
                        bookOrder = sortedTabs.bookOrder,
                        realOrder = sortedTabs.realOrder,
                        pinnedSubjectIds = updatedPins,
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
        pendingCommitJob?.cancel()
        pendingCommitJob = null
        pendingCommit = null
        activeOptimisticItem = null
        suppressCompletionDialogSubjectId = null
        rawAnimeOrderIds = emptyList()
        rawBookOrderIds = emptyList()
        rawRealOrderIds = emptyList()
        reduceData(forceRefresh = true) {
            state.copy(
                progressAnime = persistentListOf(),
                progressBook = persistentListOf(),
                progressReal = persistentListOf(),
                animeOrder = persistentListOf(),
                bookOrder = persistentListOf(),
                realOrder = persistentListOf(),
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
            collectionRepository.submitUpdateSubjectCollection(subject.id, param)
                .mapCatching { queryTrackingData().getOrThrow() }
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
            collectionRepository.submitUpdateSubjectProgress(subject.id, param)
                .mapCatching { queryTrackingData().getOrThrow() }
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
                .mapCatching { queryTrackingData().getOrThrow() }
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
        reduceData(forceRefresh = true) {
            state.replaceItem(subject.id, optimisticItem).copy(
                pendingUndo = ComposePendingProgressUndo(
                    id = newCommit.id,
                    subjectId = subject.id,
                    targetLabel = newCommit.targetLabel,
                    isVolume = false,
                ),
            )
        }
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
        reduceData(forceRefresh = true) {
            state.replaceItem(subject.id, optimisticItem).copy(
                pendingUndo = ComposePendingProgressUndo(
                    id = newCommit.id,
                    subjectId = subject.id,
                    targetLabel = newCommit.targetLabel,
                    isVolume = isVolume,
                ),
            )
        }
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
        reduceData(forceRefresh = true) {
            state.replaceItem(commit.subject.id, commit.previousItem).copy(
                pendingUndo = null,
            )
        }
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
                        reduceData(forceRefresh = true) {
                            state.replaceItem(commit.subject.id, commit.previousItem)
                        }
                    }
                    postToast { error.toUiError().resolve() }
                }
            }.onSuccess {
                val refreshed = queryTrackingData()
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
    }

    private fun TrackingState.replaceItem(
        subjectId: Long,
        replacement: ComposeHomeProgress,
    ): TrackingState = copy(
        progressAnime = progressAnime.replaceById(subjectId, replacement),
        progressBook = progressBook.replaceById(subjectId, replacement),
        progressReal = progressReal.replaceById(subjectId, replacement),
    )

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
        data: Triple<ImmutableList<ComposeHomeProgress>, ImmutableList<ComposeHomeProgress>, ImmutableList<ComposeHomeProgress>>,
        fallback: ComposeSubject,
    ): ComposeSubject? {
        val progress = data.first.firstOrNull { it.subject.id == fallback.id }
            ?: data.second.firstOrNull { it.subject.id == fallback.id }
            ?: data.third.firstOrNull { it.subject.id == fallback.id }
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
        data: Triple<ImmutableList<ComposeHomeProgress>, ImmutableList<ComposeHomeProgress>, ImmutableList<ComposeHomeProgress>>,
        resetOrder: Boolean = false,
    ) {
        val activePending = pendingCommit
        val optimistic = activeOptimisticItem
        val overlaid = if (activePending != null && optimistic != null) {
            Triple(
                data.first.replaceById(activePending.subject.id, optimistic),
                data.second.replaceById(activePending.subject.id, optimistic),
                data.third.replaceById(activePending.subject.id, optimistic),
            )
        } else {
            data
        }
        val persistedPins = userManager.settings.ui.pinnedTrackingSubjectIds
        val persistedSortMode = userManager.settings.ui.trackingSortMode
        val persistedSortDesc = userManager.settings.ui.trackingDesc
        reduceData(forceRefresh = true) {
            // 显式下拉刷新时清空缓存顺序以按最新置顶/放送状态重排；普通单集点选保留稳定位置
            val (anime, animeOrder) = overlaid.first.stableSort(if (resetOrder) emptyList() else state.animeOrder)
            val (book, bookOrder) = overlaid.second.stableSort(if (resetOrder) emptyList() else state.bookOrder)
            val (real, realOrder) = overlaid.third.stableSort(if (resetOrder) emptyList() else state.realOrder)

            state.copy(
                progressAnime = anime,
                progressBook = book,
                progressReal = real,
                animeOrder = animeOrder,
                bookOrder = bookOrder,
                realOrder = realOrder,
                pinnedSubjectIds = persistedPins,
                sortMode = persistedSortMode,
                sortDesc = persistedSortDesc,
            )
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

    private suspend fun queryTrackingData(): Result<Triple<ImmutableList<ComposeHomeProgress>, ImmutableList<ComposeHomeProgress>, ImmutableList<ComposeHomeProgress>>> {
        return userRepository.fetchUserHomeInfo().map { homeInfo ->
            withContext(Dispatchers.Default) {
                val sortMode = userManager.settings.ui.trackingSortMode
                val trackingDesc = userManager.settings.ui.trackingDesc
                val pinnedIds = userManager.settings.ui.pinnedTrackingSubjectIds
                rawAnimeOrderIds = homeInfo.progress
                    .filter { it.subject.type == SubjectType.ANIME }
                    .map { it.subject.id }
                rawBookOrderIds = homeInfo.progress
                    .filter { it.subject.type == SubjectType.BOOK }
                    .map { it.subject.id }
                rawRealOrderIds = homeInfo.progress
                    .filter { it.subject.type == SubjectType.REAL }
                    .map { it.subject.id }

                val subjectProgress = sortTrackingProgress(
                    rawProgresses = homeInfo.progress,
                    pinnedIds = pinnedIds,
                    trackingDesc = trackingDesc,
                    sortMode = sortMode,
                )

                val progressAnime = subjectProgress
                    .filter { progress -> progress.subject.type == SubjectType.ANIME }
                    .toImmutableList()
                val progressBook = subjectProgress
                    .filter { progress -> progress.subject.type == SubjectType.BOOK }
                    .toImmutableList()
                val progressReal = subjectProgress
                    .filter { progress -> progress.subject.type == SubjectType.REAL }
                    .toImmutableList()
                Triple(progressAnime, progressBook, progressReal)
            }
        }
    }
}