package top.xihale.bangumi.mini.features.main.tab.tracking.business

import androidx.lifecycle.viewModelScope
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_anime
import top.xihale.bangumi.mini.core_resource.resources.global_book
import top.xihale.bangumi.mini.core_resource.resources.global_real
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.postToast
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.mvi.reduceError
import top.xihale.bangumi.mini.shared.core.mvi.withActionLoading
import top.xihale.bangumi.mini.shared.core.types.CollectionEpisodeType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.utils.errMsg
import top.xihale.bangumi.mini.shared.core.utils.formatDate
import top.xihale.bangumi.mini.shared.core.utils.formatMills
import top.xihale.bangumi.mini.shared.core.utils.isToday
import top.xihale.bangumi.mini.shared.libnative.System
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.orbitmvi.orbit.syntax.Syntax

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

    init {
        viewModelScope.launch {
            personalStateStore.updateTrackingSuccess
                .filter { it.source != TRACKING_EVENT_SOURCE }
                .collectLatest {
                    onRefreshTrackingData()
                }
        }
    }

    override fun initBaseState(): UiState<TrackingState> = initBaseLoadingState()

    override fun createInitialState() = TrackingState(
        tabs = persistentListOf(
            ComposeTextTab(SubjectType.ANIME, Res.string.global_anime),
            ComposeTextTab(SubjectType.BOOK, Res.string.global_book),
            ComposeTextTab(SubjectType.REAL, Res.string.global_real),
        )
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
            is TrackingEvent.Action.OnLoadSubjectTags -> onLoadSubjectTags(event.subjectId)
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

        val (detailResult, myTagsResult) = coroutineScope {
            val detailDeferred = async { subjectRepository.fetchSubjectDetail(subjectId) }
            val tagsDeferred = async { subjectRepository.fetchMySubjectTags(subjectId).recover { emptyList() } }
            detailDeferred.await() to tagsDeferred.await()
        }
        val commonTags = detailResult.getOrNull()?.tags.orEmpty()
        val myTags = myTagsResult.getOrDefault(emptyList())

        reduceData {
            if (state.editingSubjectId == subjectId) {
                state.copy(
                    editingCommonTags = commonTags.toPersistentList(),
                    editingMyTags = myTags.toPersistentList(),
                )
            } else {
                state
            }
        }
    }

    override suspend fun Syntax<UiState<TrackingState>, UiSideEffect<TrackingSideEffect>>.refreshSync() {
        onRefreshTrackingData()
    }

    private suspend fun onRefreshTrackingData() = subIntent {
        queryTrackingData()
            .onFailure { reduceError { it } }
            .onSuccess { updateTrackingState(it) }
    }

    private fun onUpdateSubjectCollection(
        subject: ComposeSubject,
        param: CollectionSubjectParam,
        fromDialog: Boolean = false,
    ) = intent {
        if (fromDialog) {
            reduceData { state.copy(collectionLoading = LoadingState.Loading) }
        }

        withActionLoading(enable = !fromDialog) {
            collectionRepository.submitUpdateSubjectCollection(subject.id, param)
                .mapCatching { queryTrackingData().getOrThrow() }
        }.onFailure {
            postToast { it.errMsg }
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

    private fun onUpdateSubjectProgress(subject: ComposeSubject, param: CollectionSubjectProgressParam) = intent {
        withActionLoading {
            collectionRepository.submitUpdateSubjectProgress(subject.id, param)
                .mapCatching { queryTrackingData().getOrThrow() }
        }.onFailure {
            postToast { it.errMsg }
        }.onSuccess { data ->
            updateTrackingState(data)
            val updatedSubject = findUpdatedSubject(data, subject)
                ?: subject.copy(interest = subject.interest.updateFrom(param))
            personalStateStore.emitSubjectUpdated(subject.id, updatedSubject, isMutation = true)
            personalStateStore.emitUpdateTrackingSuccess(subject.id, source = TRACKING_EVENT_SOURCE)
        }
    }


    private fun onUpdateEpisode(subject: ComposeSubject, episodes: List<ComposeEpisode>, type: Int) = intent {
        withActionLoading {
            collectionRepository.submitUpdateUserEpisode(subject.id, episodes, type)
                .mapCatching { queryTrackingData().getOrThrow() }
        }.onFailure {
            postToast { it.errMsg }
        }.onSuccess { data ->
            updateTrackingState(data)
            val updatedSubject = findUpdatedSubject(data, subject) ?: subject
            personalStateStore.emitSubjectUpdated(subject.id, updatedSubject, isMutation = true)
            personalStateStore.emitUpdateTrackingSuccess(subject.id, source = TRACKING_EVENT_SOURCE)
        }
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
    ) {
        reduceData(forceRefresh = true) {
            // 对每一类数据进行稳定排序，保证条目位置不会因状态更新而乱跳
            val (anime, animeOrder) = data.first.stableSort(state.animeOrder)
            val (book, bookOrder) = data.second.stableSort(state.bookOrder)
            val (real, realOrder) = data.third.stableSort(state.realOrder)

            state.copy(
                progressAnime = anime,
                progressBook = book,
                progressReal = real,
                animeOrder = animeOrder,
                bookOrder = bookOrder,
                realOrder = realOrder,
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
                val trackingDesc = userManager.settings.ui.trackingDesc
                val progresses = if (trackingDesc) homeInfo.progress.reversed() else homeInfo.progress
                val nowMillis = System.currentTimeMillis()
                val todayPrefix = nowMillis.formatDate("yyyy-MM-dd")
                val subjectProgress = progresses.sortedBy { progress ->
                    if (!progress.todayOnAir) return@sortedBy 3
                    val airingTodayEp = progress.eps.find { episode ->
                        val airdate = episode.airdate
                        if (airdate.isBlank()) {
                            false
                        } else if (airdate.startsWith(todayPrefix)) {
                            true
                        } else {
                            airdate.length != todayPrefix.length && airdate.formatMills().isToday()
                        }
                    }

                    when {
                        // 今日放送放、且还没有点的格子放在最前面
                        airingTodayEp != null && airingTodayEp.collection.status == CollectionEpisodeType.UNKNOWN -> 0
                        // 今日放送放、点过格子的其次
                        airingTodayEp != null -> 1
                        // 今日放送放但未匹配到对应的 EP
                        else -> 2
                    }
                }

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