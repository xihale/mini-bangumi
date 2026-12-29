package top.xihale.bangumi.mini.features.timeline.page.business

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewModelScope
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.postRequireLogin
import top.xihale.bangumi.mini.shared.core.mvi.postToast
import top.xihale.bangumi.mini.shared.core.mvi.withActionLoading
import top.xihale.bangumi.mini.shared.core.types.PublishPostType
import top.xihale.bangumi.mini.shared.core.utils.toUiError
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.request.list.timeline.ListTimelineParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.ComposeReaction
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.refreshReaction
import top.xihale.bangumi.mini.shared.data.model.response.bgm.timeline.ComposeTimeline
import top.xihale.bangumi.mini.shared.data.repository.TimelineRepository
import top.xihale.bangumi.mini.shared.data.repository.datasource.bindTimelinePersonalState
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun koinTimelinePageViewModel(param: ListTimelineParam) = koinViewModel<TimelinePageViewModel>(
    key = param.uniqueKey,
    parameters = { parametersOf(param) }
)

/**
 * [TimelinePageViewModel]
 *
 * @author why
 * @since 2025/1/12
 */
class TimelinePageViewModel(
    param: ListTimelineParam,
    private val timelineRepository: TimelineRepository,
    private val personalStateStore: PersonalStateStore,
    private val userManager: UserManager,
) : BaseViewModel<TimelinePageState, TimelinePageSideEffect, TimelinePageEvent.Action>() {

    private val timelineController = timelineRepository.fetchTimelineDisplayPager(
        target = param.timelineMode,
        type = param.timelineCat,
        username = param.username
    )

    internal val timelines = timelineController.cachedIn(viewModelScope)

    init {
        timelineController.bindTimelinePersonalState(viewModelScope, personalStateStore)

        viewModelScope.launch {
            personalStateStore.publishSuccess
                .filter { it.type == PublishPostType.TIMELINE_STATUS }
                .collect {
                    timelineController.refresh()
                }
        }
    }

    override fun createInitialState() = TimelinePageState()

    override fun onEvent(event: TimelinePageEvent.Action) {
        when (event) {
            is TimelinePageEvent.Action.OnRefresh -> refresh(contentLoading = event.loading)
            is TimelinePageEvent.Action.OnClickRecation -> onClickRecation(event.timeline, event.reaction)
            is TimelinePageEvent.Action.OnDeleteTimeline -> onDeleteTimeline(event.timeline)
        }
    }

    private fun onClickRecation(timeline: ComposeTimeline, reaction: ComposeReaction) = intent {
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
        }
    }
}
