package top.xihale.bangumi.mini.features.tag.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_search
import top.xihale.bangumi.mini.core_resource.resources.global_tag
import top.xihale.bangumi.mini.core_resource.resources.ic_action_search
import top.xihale.bangumi.mini.features.tag.detail.business.TagDetailEvent
import top.xihale.bangumi.mini.features.tag.detail.business.TagDetailState
import top.xihale.bangumi.mini.features.tag.detail.business.TagDetailViewModel
import top.xihale.bangumi.mini.features.tag.page.TagPageRoute
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.list.ListTagType
import top.xihale.bangumi.mini.shared.data.model.request.list.tag.ListTagParam
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonBox
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonChipRow
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.data.manager.shared.currentSettings
import top.xihale.bangumi.mini.shared.ui.component.pager.BgmTabHorizontalPager
import top.xihale.bangumi.mini.shared.ui.component.scroll.LocalZenChromeState
import top.xihale.bangumi.mini.shared.ui.component.scroll.ZenCollapsibleHeader
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberEffectiveZenChromeState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenScrollSource
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens.subjectTypeTabs
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginGrid
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.orbitmvi.orbit.compose.collectAsState

/**
 * 标签浏览详情页路由入口。
 *
 * @param viewModel 标签详情视图模型。
 * @param onNavUp 返回上一页回调。
 * @param onNavScreen 路由跳转回调。
 */
@Composable
fun TagDetailRoute(
    viewModel: TagDetailViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val baseState by viewModel.collectAsState()
    val onUiEvent = remember(onNavUp, onNavScreen) {
        { event: TagDetailEvent.UI ->
            when (event) {
                is TagDetailEvent.UI.OnNavUp -> onNavUp()
                is TagDetailEvent.UI.OnNavScreen -> onNavScreen(event.screen)
            }
        }
    }

    viewModel.collectBaseSideEffect {

    }

    TagDetailScreen(
        uiState = baseState,
        onActionEvent = viewModel::onEvent,
        onUiEvent = onUiEvent,
    )
}

@Composable
private fun TagDetailScreen(
    uiState: UiState<TagDetailState>,
    onUiEvent: (TagDetailEvent.UI) -> Unit,
    onActionEvent: (TagDetailEvent.Action) -> Unit,
) {
    val onRefresh = remember(onActionEvent) {
        { loading: Boolean -> onActionEvent(TagDetailEvent.Action.OnRefresh(loading)) }
    }

    val zenScope = rememberEffectiveZenChromeState(enabled = currentSettings().ui.zenMode)

    CompositionLocalProvider(LocalZenChromeState provides zenScope.state) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .zenScrollSource(zenScope),
            topBar = {
                ZenCollapsibleHeader(state = zenScope.state) {
                    BgmTopAppBar(
                title = stringResource(Res.string.global_tag),
                actions = {
                    IconButton(onClick = { onUiEvent(TagDetailEvent.UI.OnNavScreen(Screen.SearchInput())) }) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.ic_action_search),
                            contentDescription = stringResource(Res.string.global_search)
                        )
                    }
                },
                onNavigationClick = { onUiEvent(TagDetailEvent.UI.OnNavUp) }
            )
            }
        }
    ) {
        StateLayout(
            modifier = Modifier
                .fillMaxSize()
                .padding(it),
            onRefresh = onRefresh,
            uiState = uiState,
            loadingContent = {
                Column(modifier = Modifier.fillMaxSize()) {
                    SkeletonChipRow(
                        count = 5,
                        chipWidth = 56.dp,
                        chipHeight = 28.dp,
                        contentPadding = PaddingValues(horizontal = ContentMargin, vertical = ContentMarginHalf),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
                        verticalArrangement = Arrangement.spacedBy(ContentMarginGrid),
                    ) {
                        repeat(5) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(ContentMarginGrid),
                            ) {
                                repeat(4) {
                                    SkeletonBox(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f),
                                        shape = MaterialTheme.shapes.medium,
                                    )
                                }
                            }
                        }
                    }
                }
            },
        ) { state ->
            TagDetailScreenContent(state, onUiEvent)
        }
    }
    }
}


@Composable
private fun TagDetailScreenContent(
    state: TagDetailState,
    onUiEvent: (TagDetailEvent.UI) -> Unit,
) {
    val initialPage = remember(state.type) {
        subjectTypeTabs.indexOfFirst { it.type == state.type }.coerceAtLeast(0)
    }
    val onPageNavScreen = remember(onUiEvent) {
        { screen: Screen -> onUiEvent(TagDetailEvent.UI.OnNavScreen(screen)) }
    }

    BgmTabHorizontalPager(
        modifier = Modifier.fillMaxSize(),
        tabs = subjectTypeTabs,
        initialPage = initialPage,
        collapseTabBar = true,
    ) { page ->
        val subjectType = subjectTypeTabs[page].type
        val param = remember(subjectType) {
            ListTagParam(
                type = ListTagType.BROWSER,
                subjectType = subjectType,
            )
        }
        TagPageRoute(
            param = param,
            onNavScreen = onPageNavScreen,
        )
    }
}
