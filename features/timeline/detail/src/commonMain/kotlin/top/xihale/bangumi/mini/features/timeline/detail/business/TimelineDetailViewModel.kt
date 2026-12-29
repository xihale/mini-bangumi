package top.xihale.bangumi.mini.features.timeline.detail.business

import androidx.lifecycle.viewModelScope
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.postEffect
import top.xihale.bangumi.mini.shared.core.mvi.postRequireLogin
import top.xihale.bangumi.mini.shared.core.mvi.postToast
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.mvi.reduceError
import top.xihale.bangumi.mini.shared.core.mvi.withActionLoading
import top.xihale.bangumi.mini.shared.core.utils.toUiError
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.ComposeReaction
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.refreshReaction
import top.xihale.bangumi.mini.shared.data.model.response.bgm.timeline.ComposeTimeline
import top.xihale.bangumi.mini.shared.data.repository.TimelineRepository
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import org.orbitmvi.orbit.syntax.Syntax

/**
 * [TimelineDetailViewModel]
 *
 * @author why
 * @since 2025/1/12
 */
class TimelineDetailViewModel(
    private val args: Screen.TimelineDetail,
    private val timelineRepository: TimelineRepository,
    private val personalStateStore: PersonalStateStore,
    private val userManager: UserManager,
) : BaseViewModel<TimelineDetailState, TimelineDetailSideEffect, TimelineDetailEvent.Action>() {

    init {
        viewModelScope.launch {
            personalStateStore.onTimelineUpdated
                .filter { it.id == args.timeline.id }
                .collect { event ->
                    intent { reduceData { state.copy(timeline = event.data) } }
                }
        }
    }

    override fun initBaseState(): UiState<TimelineDetailState> = UiState(
        data = createInitialState(),
        status = PageStatus.Loading,
    )

    override fun createInitialState() = TimelineDetailState(timeline = args.timeline)

    override fun onEvent(event: TimelineDetailEvent.Action) {
        when (event) {
            is TimelineDetailEvent.Action.OnRefresh -> refresh(contentLoading = event.loading)
            is TimelineDetailEvent.Action.OnClickReaction -> onClickReaction(event.timeline, event.reaction)
            is TimelineDetailEvent.Action.OnDeleteTimeline -> onDeleteTimeline(event.timeline)
            TimelineDetailEvent.Action.OnAppendComment -> onAppendComment()
        }
    }

    private fun onClickReaction(timeline: ComposeTimeline, reaction: ComposeReaction) = intent {
        if (!userManager.isLogin) {
            postRequireLogin()
            return@intent
        }

        val isLiked = reaction.users.any { it.username == userManager.userInfo.username }

        withActionLoading {
            timelineRepository.submitTimelineReaction(timeline.id, if (isLiked) null else reaction.value)
        }.onFailure {
            postToast { it.toUiError().resolve() }
        }.onSuccess {
            personalStateStore.emitTimelineUpdated(timeline.id, timeline.refreshReaction(userManager, reaction))
        }
    }

    private fun onDeleteTimeline(timeline: ComposeTimeline) = intent {
        withActionLoading {
            timelineRepository.submitDeleteTimeline(timeline.id)
        }.onFailure {
            postToast { it.toUiError().resolve() }
        }.onSuccess {
            personalStateStore.emitTimelineDeleted(timeline.id)
            postEffect { TimelineDetailSideEffect.OnNavUp }
        }
    }

    private fun onAppendComment() = intent {
        timelineRepository.fetchTimelineReplies(args.timeline.id)
            .onFailure { postToast { it.toUiError().resolve() } }
            .onSuccess { replies ->
                val updatedTimeline = state.data.timeline.copy(replies = state.data.timeline.replies + 1)
                personalStateStore.emitTimelineUpdated(updatedTimeline.id, updatedTimeline)
                reduceData { state.copy(replies = replies.toImmutableList()) }
            }
    }

    override suspend fun Syntax<UiState<TimelineDetailState>, UiSideEffect<TimelineDetailSideEffect>>.refreshSync() {
        timelineRepository.fetchTimelineReplies(args.timeline.id)
            .onFailure { reduceError { it } }
            .onSuccess { replies ->
                reduceData { state.copy(replies = replies.toImmutableList()) }
            }
    }

}
