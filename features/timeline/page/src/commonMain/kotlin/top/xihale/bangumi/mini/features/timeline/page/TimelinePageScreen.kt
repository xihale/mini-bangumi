package top.xihale.bangumi.mini.features.timeline.page

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.empty_timeline_subtitle
import top.xihale.bangumi.mini.core_resource.resources.empty_timeline_title
import top.xihale.bangumi.mini.core_resource.resources.ic_nav_timeline
import top.xihale.bangumi.mini.features.timeline.page.business.TimelinePageEvent
import top.xihale.bangumi.mini.features.timeline.page.business.TimelinePageViewModel
import top.xihale.bangumi.mini.features.timeline.page.business.koinTimelinePageViewModel
import top.xihale.bangumi.mini.shared.data.model.request.list.timeline.ListTimelineParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.ComposeReaction
import top.xihale.bangumi.mini.shared.data.model.response.bgm.timeline.ComposeTimeline
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonList
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLazyColumn
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptyAction
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptySpec
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenFabContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.kts.HideInPreview
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.view.timeline.TimelinePageItem

private const val CONTENT_TYPE_TIMELINE = "CONTENT_TYPE_TIMELINE"

@Composable
fun TimelinePageRoute(
    param: ListTimelineParam,
    onNavScreen: (Screen) -> Unit,
) = HideInPreview {
    val viewModel: TimelinePageViewModel = koinTimelinePageViewModel(param)
    val pagingItems = viewModel.timelines.collectAsLazyPagingItems()

    viewModel.collectBaseSideEffect {

    }

    TimelinePageScreen(
        pagingItems = pagingItems,
        onActionEvent = viewModel::onEvent,
        onUiEvent = { event ->
            if (event is TimelinePageEvent.UI.OnNavScreen) onNavScreen(event.screen)
        },
    )
}

@Composable
private fun TimelinePageScreen(
    pagingItems: LazyPagingItems<ComposeTimeline>,
    onUiEvent: (TimelinePageEvent.UI) -> Unit,
    onActionEvent: (TimelinePageEvent.Action) -> Unit,
) {
    StateLazyColumn(
        modifier = Modifier.fillMaxSize(),
        pagingItems = pagingItems,
        state = rememberScrollUpLazyListState(),
        contentPadding = PaddingValues(
            start = ContentMargin,
            end = ContentMargin,
            top = ContentMarginHalf,
            bottom = zenFabContentBottomPadding(),
        ),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf + 2.dp),
        key = { item, _ -> item.id },
        contentType = { CONTENT_TYPE_TIMELINE },
        emptySpec = ZenEmptySpec(
            icon = Res.drawable.ic_nav_timeline,
            titleRes = Res.string.empty_timeline_title,
            subtitleRes = Res.string.empty_timeline_subtitle,
            primaryAction = ZenEmptyAction.refresh(),
        ),
        loadLayout = {
            SkeletonList(
                count = 7,
                showDivider = false,
                mediaSize = 40.dp,
                lineCount = 3,
                showTrailing = true,
            )
        },
    ) { item, _ ->
        val onNavigate = remember(onUiEvent) {
            { screen: Screen -> onUiEvent(TimelinePageEvent.UI.OnNavScreen(screen)) }
        }
        val onReactionClick = remember(onActionEvent) {
            { timeline: ComposeTimeline, reaction: ComposeReaction ->
                onActionEvent(TimelinePageEvent.Action.OnClickRecation(timeline, reaction))
            }
        }
        val onDeleteClick = remember(onActionEvent) {
            { timeline: ComposeTimeline ->
                onActionEvent(TimelinePageEvent.Action.OnDeleteTimeline(timeline))
            }
        }
        TimelinePageItem(
            modifier = Modifier
                .animateItem()
                .fillMaxWidth(),
            item = item,
            onNavigate = onNavigate,
            onReactionClick = onReactionClick,
            onDeleteClick = onDeleteClick,
        )
    }
}
