package top.xihale.bangumi.mini.features.main.tab.timeline

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_all
import top.xihale.bangumi.mini.core_resource.resources.global_friend
import top.xihale.bangumi.mini.core_resource.resources.global_search
import top.xihale.bangumi.mini.core_resource.resources.global_self
import top.xihale.bangumi.mini.core_resource.resources.ic_action_create
import top.xihale.bangumi.mini.core_resource.resources.ic_action_search
import top.xihale.bangumi.mini.core_resource.resources.timeline_add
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
import top.xihale.bangumi.mini.shared.data.manager.shared.LocalSharedState
import top.xihale.bangumi.mini.shared.data.manager.shared.currentSettings
import top.xihale.bangumi.mini.shared.data.manager.shared.currentUser
import top.xihale.bangumi.mini.shared.data.model.request.list.timeline.ListTimelineParam
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.chip.DropMenuActionButton
import top.xihale.bangumi.mini.shared.ui.component.layout.BgmRequireLogin
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonChipRow
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonList
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.pager.BgmTabHorizontalPager
import top.xihale.bangumi.mini.shared.ui.component.scroll.LocalZenChromeState
import top.xihale.bangumi.mini.shared.ui.component.scroll.ZenCollapsibleHeader
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberEffectiveZenChromeState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenScrollSource
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens.timelineTabs
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn

/**
 * 时间胶囊页面路由入口，绑定 [TimelineViewModel] 并处理导航事件。
 *
 * @param viewModel 时间线状态控制器。
 * @param onNavUp 返回上一级回调。
 * @param onNavScreen 跳转目标页面回调。
 */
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

    val surfaceColor = MaterialTheme.colorScheme.surface

    CompositionLocalProvider(LocalZenChromeState provides zenScope.state) {
        StateLayout(
            modifier = Modifier.fillMaxSize(),
            uiState = uiState,
            loadingContent = {
                TimelineScreenSkeleton()
            },
        ) { state ->
            Box(modifier = Modifier.fillMaxSize()) {
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .zenScrollSource(zenScope),
                    topBar = {
                        ZenCollapsibleHeader(state = zenScope.state) {
                            BgmTopAppBar(
                                title = stringResource(Res.string.timeline_title) + " · " + when (state.selectedMode) {
                                    TimelineTab.TIMELINE_ANYONE -> stringResource(Res.string.global_all)
                                    TimelineTab.TIMELINE_FRIEND -> stringResource(Res.string.global_friend)
                                    TimelineTab.TIMELINE_SELF -> stringResource(Res.string.global_self)
                                    else -> stringResource(Res.string.global_all)
                                },
                                onNavigationClick = { onUiEvent(TimelineEvent.UI.OnNavUp) },
                                actions = {
                                    IconButton(onClick = { onUiEvent(TimelineEvent.UI.OnNavScreen(Screen.SearchInput())) }) {
                                        Icon(
                                            vectorResource(Res.drawable.ic_action_search),
                                            contentDescription = stringResource(Res.string.global_search),
                                        )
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
                    },
                    floatingActionButton = {
                        // 未登录态隐藏发表吐槽悬浮按钮，避免弱化空态登录引导层级
                        if (LocalSharedState.current.isLogin) {
                            // 仅保留底部胶囊悬浮按钮作为单一发表吐槽入口，随滚动自动隐藏
                            val fabBottomPadding = zenContentBottomPadding(extra = ContentMarginHalf)
                            ExtendedFloatingActionButton(
                                modifier = Modifier
                                    .padding(bottom = fabBottomPadding)
                                    .graphicsLayer {
                                        val progress = zenScope.state.collapseFraction.coerceIn(0f, 1f)
                                        translationY = progress * 48.dp.toPx()
                                        alpha = (1f - progress * 1.15f).coerceIn(0f, 1f)
                                    },
                                shape = MaterialTheme.shapes.large,
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                onClick = {
                                    onUiEvent(TimelineEvent.UI.OnNavScreen(Screen.PublishMain(PublishPostType.TIMELINE_STATUS)))
                                },
                                icon = { Icon(vectorResource(Res.drawable.ic_action_create), contentDescription = null) },
                                text = { Text(text = stringResource(Res.string.timeline_add)) },
                            )
                        }
                    }
                ) { innerPadding ->
                    TimelineScreenContent(
                        modifier = Modifier.padding(innerPadding),
                        state = state,
                        onUiEvent = onUiEvent,
                        onActionEvent = onActionEvent
                    )
                }

                // 折叠态状态栏保护遮罩与顶部渐变缓冲
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsTopHeight(WindowInsets.statusBars)
                            .drawBehind {
                                val fraction = zenScope.state.collapseFraction.coerceIn(0f, 1f)
                                if (fraction > 0f) {
                                    drawRect(color = surfaceColor, alpha = 0.96f * fraction)
                                }
                            },
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(ContentMarginHalf)
                            .drawBehind {
                                val fraction = zenScope.state.collapseFraction.coerceIn(0f, 1f)
                                if (fraction > 0f) {
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                surfaceColor.copy(alpha = 0.85f * fraction),
                                                Color.Transparent,
                                            ),
                                        ),
                                    )
                                }
                            },
                    )
                }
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
            showDivider = false,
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
