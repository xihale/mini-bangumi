package top.xihale.bangumi.mini.features.main.tab.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.app_name
import top.xihale.bangumi.mini.core_resource.resources.global_search
import top.xihale.bangumi.mini.core_resource.resources.ic_action_search
import top.xihale.bangumi.mini.core_resource.resources.ic_logo_riff
import top.xihale.bangumi.mini.core_resource.resources.update_badge_new
import top.xihale.bangumi.mini.features.main.tab.home.business.HomeEvent
import top.xihale.bangumi.mini.features.main.tab.home.business.HomeState
import top.xihale.bangumi.mini.features.main.tab.home.business.HomeViewModel
import top.xihale.bangumi.mini.features.main.tab.home.page.HomeIndexScreen
import top.xihale.bangumi.mini.features.main.tab.home.page.HomeMainScreen
import top.xihale.bangumi.mini.features.main.tab.home.page.mono.HomeMonoScreen
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.HomeTab
import top.xihale.bangumi.mini.shared.core.utils.clickWithoutRipped
import top.xihale.bangumi.mini.shared.data.manager.shared.LocalSharedState
import top.xihale.bangumi.mini.shared.data.manager.shared.LocalSharedViewModel
import top.xihale.bangumi.mini.shared.data.manager.shared.currentSettings
import top.xihale.bangumi.mini.shared.data.model.response.chore.ComposeAppRelease
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonBox
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonLine
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonSectionHeader
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonSubjectCardRow
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.pager.BgmTabHorizontalPager
import top.xihale.bangumi.mini.shared.ui.component.scroll.LocalZenChromeState
import top.xihale.bangumi.mini.shared.ui.component.scroll.ZenCollapsibleHeader
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberEffectiveZenChromeState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenScrollSource
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens.mainHomeTabs
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenPillHeight

/**
 * 首页主入口路由，绑定 [HomeViewModel] 并处理导航与更新弹窗事件。
 *
 * @param viewModel 首页状态控制器。
 * @param onNavUp 返回上一级回调。
 * @param onNavScreen 跳转目标页面回调。
 */
@Composable
fun HomeRoute(
    viewModel: HomeViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val baseState by viewModel.collectAsState()
    val sharedViewModel = LocalSharedViewModel.current

    viewModel.collectBaseSideEffect {

    }

    HomeScreen(
        uiState = baseState,
        onActionEvent = viewModel::onEvent,
        onUiEvent = {
            when (it) {
                is HomeEvent.UI.OnNavUp -> onNavUp()
                is HomeEvent.UI.OnNavScreen -> onNavScreen(it.screen)
                HomeEvent.UI.OnShowAppUpdate -> sharedViewModel.onShowAppUpdate()
            }
        },
    )
}

@Composable
private fun HomeScreen(
    uiState: UiState<HomeState>,
    onUiEvent: (HomeEvent.UI) -> Unit,
    onActionEvent: (HomeEvent.Action) -> Unit,
) {
    val sharedState = LocalSharedState.current
    val zenScope = rememberEffectiveZenChromeState(enabled = currentSettings().ui.zenMode)

    val surfaceColor = MaterialTheme.colorScheme.surface

    CompositionLocalProvider(LocalZenChromeState provides zenScope.state) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .zenScrollSource(zenScope),
                topBar = {
                    ZenCollapsibleHeader(state = zenScope.state) {
                        BgmTopAppBar(
                            titleContent = {
                                BadgedBox(
                                    badge = {
                                        if (sharedState.appRelease != ComposeAppRelease.Empty) {
                                            Badge { Text(text = stringResource(Res.string.update_badge_new)) }
                                        }
                                    }
                                ) {
                                    Icon(
                                        modifier = Modifier
                                            .clickWithoutRipped { onUiEvent(HomeEvent.UI.OnShowAppUpdate) }
                                            .height(28.dp)
                                            .aspectRatio(27 / 7f),
                                        painter = painterResource(Res.drawable.ic_logo_riff),
                                        tint = MaterialTheme.colorScheme.primary,
                                        contentDescription = stringResource(Res.string.app_name),
                                    )
                                }
                            },
                            actions = {
                                IconButton(onClick = { onUiEvent(HomeEvent.UI.OnNavScreen(Screen.SearchInput())) }) {
                                    Icon(
                                        imageVector = vectorResource(Res.drawable.ic_action_search),
                                        contentDescription = stringResource(Res.string.global_search)
                                    )
                                }
                            }
                        )
                    }
                }
            ) { innerPadding ->
                StateLayout(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    onRefresh = { onActionEvent(HomeEvent.Action.OnRefresh(it)) },
                    uiState = uiState,
                    loadingContent = { HomeScreenSkeleton() },
                ) { state ->
                    HomeScreenContent(uiState, state, onUiEvent, onActionEvent)
                }
            }

            // 折叠态状态栏保护遮罩与柔化过渡，防止快捷入口卡片紧贴状态栏图标生硬裁切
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
                                drawRect(
                                    color = surfaceColor,
                                    alpha = 0.96f * fraction,
                                )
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


@Composable
private fun HomeScreenContent(
    uiState: UiState<HomeState>,
    state: HomeState,
    onUiEvent: (HomeEvent.UI) -> Unit,
    onActionEvent: (HomeEvent.Action) -> Unit,
) {
    BgmTabHorizontalPager(
        modifier = Modifier.fillMaxSize(),
        tabs = mainHomeTabs,
        collapseTabBar = true,
    ) {
        when (mainHomeTabs[it].type) {
            HomeTab.HOME -> HomeMainScreen(uiState, onUiEvent, onActionEvent)
            HomeTab.MONO -> HomeMonoScreen(onUiEvent, onActionEvent)
            HomeTab.INDEX -> HomeIndexScreen(state, onUiEvent, onActionEvent)
            else -> Unit
        }
    }
}

/**
 * 首页全页加载状态下的静态骨架占位，与顶部标签栏、轮播区、快捷入口及每日放送排布一致。
 * 冷启动保持 [PageStatus.Idle] 不触发此骨架，仅在显式触发整页加载时兜底避免全屏转圈。
 */
@Composable
private fun HomeScreenSkeleton() {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(mainHomeTabs.size) { index ->
                SkeletonBox(
                    modifier = Modifier
                        .width(if (index == 0) 64.dp else 56.dp)
                        .height(ZenPillHeight),
                    shape = MaterialTheme.shapes.extraSmall,
                )
            }
        }
        Spacer(modifier = Modifier.height(ContentMarginHalf))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentMargin)
                .height(176.dp),
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            listOf(0.55f, 1f, 1f, 0.55f).forEach { weight ->
                SkeletonBox(
                    modifier = Modifier
                        .weight(weight)
                        .height(176.dp),
                    shape = MaterialTheme.shapes.medium,
                )
            }
        }
        Spacer(modifier = Modifier.height(ContentMargin))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentMargin),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            repeat(4) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                ) {
                    SkeletonBox(
                        modifier = Modifier.size(56.dp),
                        shape = MaterialTheme.shapes.medium,
                    )
                    SkeletonLine(
                        modifier = Modifier.width(40.dp),
                        height = 12.dp,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(ContentMargin))
        SkeletonSectionHeader(showTrailing = true)
        SkeletonBox(
            modifier = Modifier
                .padding(horizontal = ContentMargin)
                .width(168.dp)
                .height(12.dp),
        )
        SkeletonSubjectCardRow()
        Spacer(modifier = Modifier.height(ContentMarginHalf))
        SkeletonSectionHeader(showTrailing = true)
        SkeletonSubjectCardRow()
    }
}

@Preview
@Composable
private fun PreviewHomeScreen() {
    PreviewColumn(modifier = Modifier.fillMaxSize()) {
        HomeScreen(
            uiState = UiState(data = HomeState(), status = PageStatus.Idle),
            onUiEvent = {},
            onActionEvent = {}
        )
    }
}
