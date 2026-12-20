package top.xihale.bangumi.mini.features.main.tab.tracking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_search
import top.xihale.bangumi.mini.core_resource.resources.ic_action_search
import top.xihale.bangumi.mini.core_resource.resources.title_process
import top.xihale.bangumi.mini.features.main.tab.tracking.business.TrackingEvent
import top.xihale.bangumi.mini.features.main.tab.tracking.business.TrackingState
import top.xihale.bangumi.mini.features.main.tab.tracking.business.TrackingViewModel
import top.xihale.bangumi.mini.features.main.tab.tracking.page.TrackingPageScreen
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.divider.BgmHorizontalDivider
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonBox
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonLine
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import androidx.compose.runtime.CompositionLocalProvider
import top.xihale.bangumi.mini.shared.data.manager.shared.currentSettings
import top.xihale.bangumi.mini.shared.ui.component.pager.BgmTabHorizontalPager
import top.xihale.bangumi.mini.shared.ui.component.scroll.LocalZenChromeState
import top.xihale.bangumi.mini.shared.ui.component.scroll.ZenCollapsibleHeader
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberEffectiveZenChromeState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenScrollSource
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import top.xihale.bangumi.mini.shared.ui.view.subject.LocalSubjectQuickCollect
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.orbitmvi.orbit.compose.collectAsState

@Composable
fun TrackingRoute(
    viewModel: TrackingViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val uiState by viewModel.collectAsState()

    viewModel.collectBaseSideEffect {

    }

    TrackingScreen(
        uiState = uiState,
        onActionEvent = viewModel::onEvent,
        onUiEvent = {
            when (it) {
                is TrackingEvent.UI.OnNavUp -> onNavUp()
                is TrackingEvent.UI.OnNavScreen -> onNavScreen(it.screen)
            }
        },
    )
}

@Composable
private fun TrackingScreen(
    uiState: UiState<TrackingState>,
    onUiEvent: (TrackingEvent.UI) -> Unit,
    onActionEvent: (TrackingEvent.Action) -> Unit,
) {
    val quickCollect = LocalSubjectQuickCollect.current
    val zenScope = rememberEffectiveZenChromeState(enabled = currentSettings().ui.zenMode)

    CompositionLocalProvider(LocalZenChromeState provides zenScope.state) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .zenScrollSource(zenScope),
            topBar = {
                ZenCollapsibleHeader(state = zenScope.state) {
                    BgmTopAppBar(
                title = stringResource(Res.string.title_process),
                actions = {
                    IconButton(onClick = { onUiEvent(TrackingEvent.UI.OnNavScreen(Screen.SearchInput())) }) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.ic_action_search),
                            contentDescription = stringResource(Res.string.global_search)
                        )
                    }
                },
                onNavigationClick = { onUiEvent(TrackingEvent.UI.OnNavUp) }
            )
            }
        }
    ) {
        StateLayout(
            modifier = Modifier
                .fillMaxSize()
                .padding(it),
            enablePullRefresh = true,
            pullRefreshIndicatorPaddingTop = 48.dp,
            onRefresh = { loading -> onActionEvent(TrackingEvent.Action.OnRefresh(loading)) },
            uiState = uiState,
            loadingContent = {
                TrackingScreenSkeleton(tabCount = uiState.data.tabs.size.coerceAtLeast(3))
            },
        ) { state ->
            TrackingScreenContent(
                state = state,
                onUiEvent = onUiEvent,
                onActionEvent = onActionEvent,
                onLongClickSubject = { subject ->
                    quickCollect(subject)
                },
            )
        }
    }
    }
}


@Composable
private fun TrackingScreenContent(
    state: TrackingState,
    onUiEvent: (TrackingEvent.UI) -> Unit,
    onActionEvent: (TrackingEvent.Action) -> Unit,
    onLongClickSubject: (ComposeSubject) -> Unit = {},
) {
    BgmTabHorizontalPager(
        modifier = Modifier.fillMaxSize(),
        tabs = state.tabs,
        collapseTabBar = true,
    ) {
        TrackingPageScreen(
            subjectType = state.tabs[it].type,
            items = when (state.tabs[it].type) {
                SubjectType.ANIME -> state.progressAnime
                SubjectType.REAL -> state.progressReal
                SubjectType.BOOK -> state.progressBook
                else -> persistentListOf()
            },
            onUiEvent = onUiEvent,
            onActionEvent = onActionEvent,
            onLongClickSubject = onLongClickSubject,
        )
    }
}

/**
 * 追番进度页面的静态骨架占位，匹配顶部标签栏及 [TrackingPageScreen] 的卡片排布。
 *
 * @param tabCount 顶部标签占位数量
 */
@Composable
private fun TrackingScreenSkeleton(
    tabCount: Int,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = ContentMargin),
            horizontalArrangement = Arrangement.spacedBy(ContentMargin * 2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(tabCount) { index ->
                SkeletonBox(
                    modifier = Modifier
                        .width(if (index == 0) 44.dp else 36.dp)
                        .height(16.dp),
                )
            }
        }
        BgmHorizontalDivider()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = ContentMarginHalf / 2),
        ) {
            repeat(4) {
                TrackingCardSkeletonItem()
            }
        }
    }
}

/**
 * 单条追番进度卡片的静态骨架占位，匹配封面、标题、在看人数、进度条、操作按钮及剧集格子。
 */
@Composable
private fun TrackingCardSkeletonItem() {
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ContentMarginHalf, vertical = ContentMarginHalf / 2),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(ContentMargin),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ContentMargin),
            ) {
                SkeletonBox(
                    modifier = Modifier
                        .width(85.dp)
                        .aspectRatio(3 / 4f),
                    shape = MaterialTheme.shapes.small,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                ) {
                    SkeletonLine(height = 16.dp, fraction = 0.78f)
                    SkeletonLine(
                        height = 12.dp,
                        fraction = 0.48f,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    )
                    SkeletonBox(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp),
                        shape = MaterialTheme.shapes.small,
                    )
                    Spacer(modifier = Modifier.height(ContentMarginHalf / 2))
                    Row(horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf)) {
                        repeat(3) {
                            SkeletonBox(
                                modifier = Modifier
                                    .width(44.dp)
                                    .height(22.dp),
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            ) {
                repeat(6) {
                    SkeletonBox(
                        modifier = Modifier.size(32.dp),
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun PreviewTrackingScreen() {
    PreviewColumn(modifier = Modifier.fillMaxSize()) {
        TrackingScreen(
            uiState = UiState(
                TrackingState()
            ),
            onActionEvent = {},
            onUiEvent = {}
        )
    }
}
