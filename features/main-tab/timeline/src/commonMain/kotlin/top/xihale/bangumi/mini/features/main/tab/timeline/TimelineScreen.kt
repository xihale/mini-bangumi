package top.xihale.bangumi.mini.features.main.tab.timeline

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_all
import top.xihale.bangumi.mini.core_resource.resources.global_friend
import top.xihale.bangumi.mini.core_resource.resources.global_self
import top.xihale.bangumi.mini.core_resource.resources.ic_action_create
import top.xihale.bangumi.mini.core_resource.resources.ic_action_search
import top.xihale.bangumi.mini.core_resource.resources.timeline_title
import top.xihale.bangumi.mini.features.main.tab.timeline.business.TimelineEvent
import top.xihale.bangumi.mini.features.main.tab.timeline.business.TimelineState
import top.xihale.bangumi.mini.features.main.tab.timeline.business.TimelineViewModel
import top.xihale.bangumi.mini.features.timeline.page.TimelinePageRoute
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.PublishPostType
import top.xihale.bangumi.mini.shared.core.types.TimelineTab
import top.xihale.bangumi.mini.shared.core.types.TimelineTarget
import top.xihale.bangumi.mini.shared.core.types.list.ListTimelineType
import top.xihale.bangumi.mini.shared.data.manager.shared.currentUser
import top.xihale.bangumi.mini.shared.data.model.request.list.timeline.ListTimelineParam
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.chip.DropMenuActionButton
import top.xihale.bangumi.mini.shared.ui.component.layout.BgmRequireLogin
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonChipRow
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonList
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import androidx.compose.runtime.CompositionLocalProvider
import top.xihale.bangumi.mini.shared.data.manager.shared.currentSettings
import top.xihale.bangumi.mini.shared.ui.component.pager.BgmTabHorizontalPager
import top.xihale.bangumi.mini.shared.ui.component.scroll.LocalZenChromeState
import top.xihale.bangumi.mini.shared.ui.component.scroll.ZenCollapsibleHeader
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberEffectiveZenChromeState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenScrollSource
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens.timelineTabs
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.orbitmvi.orbit.compose.collectAsState

@Composable
fun TimelineRoute(
    viewModel: TimelineViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val baseState by viewModel.collectAsState()

    viewModel.collectBaseSideEffect {

    }

    TimelineScreen(
        uiState = baseState,
        onActionEvent = viewModel::onEvent,
        onUiEvent = {
            when (it) {
                is TimelineEvent.UI.OnNavUp -> onNavUp()
                is TimelineEvent.UI.OnNavScreen -> onNavScreen(it.screen)
            }
        },
    )
}

@Composable
private fun TimelineScreen(
    uiState: UiState<TimelineState>,
    onUiEvent: (TimelineEvent.UI) -> Unit,
    onActionEvent: (TimelineEvent.Action) -> Unit,
) {
    val zenScope = rememberEffectiveZenChromeState(enabled = currentSettings().ui.zenMode)

    CompositionLocalProvider(LocalZenChromeState provides zenScope.state) {
    StateLayout(
        modifier = Modifier.fillMaxSize(),
        uiState = uiState,
        loadingContent = {
            TimelineScreenSkeleton()
        },
    ) { state ->
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .zenScrollSource(zenScope),
            topBar = {
                ZenCollapsibleHeader(state = zenScope.state) {
                    BgmTopAppBar(
                    title = stringResource(Res.string.timeline_title) + "-" + when (state.selectedMode) {
                        TimelineTab.TIMELINE_ANYONE -> stringResource(Res.string.global_all)
                        TimelineTab.TIMELINE_FRIEND -> stringResource(Res.string.global_friend)
                        TimelineTab.TIMELINE_SELF -> stringResource(Res.string.global_self)
                        else -> stringResource(Res.string.global_all)
                    },
                    onNavigationClick = { onUiEvent(TimelineEvent.UI.OnNavUp) },
                    actions = {
                        IconButton(onClick = { onUiEvent(TimelineEvent.UI.OnNavScreen(Screen.SearchInput())) }) {
                            Icon(vectorResource(Res.drawable.ic_action_search), contentDescription = null)
                        }
                        IconButton(onClick = { onUiEvent(TimelineEvent.UI.OnNavScreen(Screen.PublishMain(PublishPostType.TIMELINE_STATUS))) }) {
                            Icon(vectorResource(Res.drawable.ic_action_create), contentDescription = null)
                        }
                        DropMenuActionButton(
                            options = uiState.data.actions,
                            onOptionClick = { mode ->
                                onActionEvent(TimelineEvent.Action.OnChangeTimeline(mode.type))
                            }
                        )
                    }
                )
                }
            }
        ) {
            TimelineScreenContent(
                modifier = Modifier.padding(it),
                state = state,
                onUiEvent = onUiEvent,
                onActionEvent = onActionEvent
            )
        }
    }
    }
}


@Composable
private fun TimelineScreenContent(
    modifier: Modifier,
    state: TimelineState,
    onUiEvent: (TimelineEvent.UI) -> Unit,
    onActionEvent: (TimelineEvent.Action) -> Unit,
) {
    BgmTabHorizontalPager(
        modifier = modifier.fillMaxSize(),
        tabs = timelineTabs,
        collapseTabBar = true,
    ) {
        val cat = timelineTabs[it].type
        val username = currentUser().username
        val tab = state.selectedMode

        BgmRequireLogin(
            modifier = Modifier.fillMaxSize(),
            enable = tab == TimelineTab.TIMELINE_SELF || tab == TimelineTab.TIMELINE_FRIEND
        ) {
            TimelinePageRoute(
                param = remember(tab, cat, username) {
                    ListTimelineParam(
                        type = ListTimelineType.BROWSER,
                        timelineMode = when (tab) {
                            TimelineTab.TIMELINE_ANYONE -> TimelineTarget.WHOLE
                            TimelineTab.TIMELINE_FRIEND -> TimelineTarget.FRIEND
                            TimelineTab.TIMELINE_SELF -> TimelineTarget.USER
                            else -> TimelineTarget.WHOLE
                        },
                        timelineCat = cat,
                        username = username
                    )
                },
                onNavScreen = { screen ->
                    onUiEvent(TimelineEvent.UI.OnNavScreen(screen))
                }
            )
        }
    }
}

/**
 * 时间线主界面的静态骨架兜底，匹配标签栏与动态列表条目排布。
 */
@Composable
private fun TimelineScreenSkeleton() {
    Column(modifier = Modifier.fillMaxSize()) {
        SkeletonChipRow(count = timelineTabs.size)
        SkeletonList(
            count = 8,
            showDivider = true,
            showMedia = true,
            mediaShape = CircleShape,
            lineCount = 3,
        )
    }
}

@Preview
@Composable
fun Test() {
    PreviewColumn {
        TimelineScreen(
            uiState = UiState(TimelineState()),
            onActionEvent = {},
            onUiEvent = {}
        )
    }
}
