package top.xihale.bangumi.mini.features.search.result

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_search
import top.xihale.bangumi.mini.core_resource.resources.ic_action_search
import top.xihale.bangumi.mini.features.search.result.business.SearchResultEvent
import top.xihale.bangumi.mini.features.search.result.business.SearchResultState
import top.xihale.bangumi.mini.features.search.result.business.SearchResultViewModel
import top.xihale.bangumi.mini.features.search.result.page.SearchResultCharacter
import top.xihale.bangumi.mini.features.search.result.page.SearchResultIndex
import top.xihale.bangumi.mini.features.search.result.page.SearchResultPerson
import top.xihale.bangumi.mini.features.search.result.page.SearchResultSubject
import top.xihale.bangumi.mini.features.search.result.page.SearchResultTag
import top.xihale.bangumi.mini.features.search.result.page.SearchResultUser
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.SearchType
import top.xihale.bangumi.mini.shared.core.utils.clickWithoutRipped
import top.xihale.bangumi.mini.shared.data.manager.shared.currentSettings
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonChipRow
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonSubjectGrid
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.pager.BgmTabHorizontalPager
import top.xihale.bangumi.mini.shared.ui.component.scroll.LocalZenChromeState
import top.xihale.bangumi.mini.shared.ui.component.scroll.ZenCollapsibleHeader
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberEffectiveZenChromeState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenScrollSource
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.kts.isExtraSmallScreen
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginGrid
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf

/**
 * 搜索结果页路由入口。
 *
 * @param viewModel 搜索结果视图模型。
 * @param onNavUp 返回上一页回调。
 * @param onNavScreen 路由跳转回调。
 */
@Composable
fun SearchResultRoute(
    viewModel: SearchResultViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val baseState by viewModel.collectAsState()

    viewModel.collectBaseSideEffect {

    }

    SearchResultScreen(
        uiState = baseState,
        onActionEvent = viewModel::onEvent,
        onUiEvent = {
            when (it) {
                is SearchResultEvent.UI.OnNavUp -> onNavUp()
                is SearchResultEvent.UI.OnNavScreen -> onNavScreen(it.screen)
            }
        },
    )
}

/**
 * 搜索结果主视图，支持沉浸式顶栏收起与多分类水平分页。
 *
 * @param uiState 页面 UI 状态。
 * @param onUiEvent UI 导航事件回调。
 * @param onActionEvent 业务操作事件回调。
 */
@Composable
private fun SearchResultScreen(
    uiState: UiState<SearchResultState>,
    onUiEvent: (SearchResultEvent.UI) -> Unit,
    onActionEvent: (SearchResultEvent.Action) -> Unit,
) {
    val zenScope = rememberEffectiveZenChromeState(enabled = currentSettings().ui.zenMode)

    CompositionLocalProvider(LocalZenChromeState provides zenScope.state) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .zenScrollSource(zenScope),
            topBar = {
                ZenCollapsibleHeader(state = zenScope.state) {
                    uiState.data.run {
                        SearchResultTopBar(
                            state = this,
                            onUiEvent = onUiEvent,
                        )
                    }
                }
            }
        ) {
            val skeletonColumns = if (isExtraSmallScreen) 3 else 4
            StateLayout(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(it),
                onRefresh = { onActionEvent(SearchResultEvent.Action.OnRefresh(it)) },
                uiState = uiState,
                loadingContent = {
                    Column(modifier = Modifier.fillMaxSize()) {
                        SkeletonChipRow(
                            count = 6,
                            chipWidth = 56.dp,
                            chipHeight = 28.dp,
                            contentPadding = PaddingValues(horizontal = ContentMargin, vertical = ContentMarginHalf),
                        )
                        SkeletonChipRow(
                            count = 4,
                            chipWidth = 72.dp,
                            chipHeight = 32.dp,
                            contentPadding = PaddingValues(horizontal = ContentMargin, vertical = ContentMarginHalf),
                            spacing = ContentMarginGrid,
                        )
                        SkeletonSubjectGrid(
                            columns = skeletonColumns,
                            rows = 4,
                            contentPadding = PaddingValues(ContentMargin),
                            horizontalSpacing = ContentMarginHalf,
                            verticalSpacing = ContentMarginHalf,
                        )
                    }
                },
            ) { state ->
                SearchResultScreenContent(state, onUiEvent, onActionEvent)
            }
        }
    }
}

/**
 * 搜索结果多标签分页内容。
 *
 * @param state 搜索结果状态。
 * @param onUiEvent UI 导航事件回调。
 * @param onActionEvent 业务操作事件回调。
 */
@Composable
private fun SearchResultScreenContent(
    state: SearchResultState,
    onUiEvent: (SearchResultEvent.UI) -> Unit,
    onActionEvent: (SearchResultEvent.Action) -> Unit,
) {
    BgmTabHorizontalPager(
        modifier = Modifier.fillMaxSize(),
        tabs = state.tabs,
        collapseTabBar = true,
    ) {
        when (state.tabs[it].type) {
            SearchType.SUBJECT -> SearchResultSubject(state, onUiEvent, onActionEvent)
            SearchType.PERSON -> SearchResultPerson(state, onUiEvent, onActionEvent)
            SearchType.CHARACTER -> SearchResultCharacter(state, onUiEvent, onActionEvent)
            SearchType.INDEX -> SearchResultIndex(state, onUiEvent, onActionEvent)
            SearchType.TAG -> SearchResultTag(state, onUiEvent, onActionEvent)
            SearchType.USER -> SearchResultUser(state, onUiEvent, onActionEvent)
        }
    }
}

/**
 * 搜索结果顶部栏，中间使用柔和胶囊展示当前关键字并点击回到搜索输入页。
 *
 * @param state 搜索结果状态。
 * @param onUiEvent UI 导航事件回调。
 */
@Composable
private fun SearchResultTopBar(
    state: SearchResultState,
    onUiEvent: (SearchResultEvent.UI) -> Unit,
) {
    BgmTopAppBar(
        modifier = Modifier.fillMaxWidth(),
        titleContent = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickWithoutRipped {
                        onUiEvent(SearchResultEvent.UI.OnNavScreen(Screen.SearchInput(state.query)))
                    }
                    .padding(horizontal = ContentMarginHalf + 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            ) {
                Icon(
                    modifier = Modifier.size(18.dp),
                    imageVector = vectorResource(Res.drawable.ic_action_search),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    modifier = Modifier.weight(1f),
                    text = state.query.ifBlank { stringResource(Res.string.global_search) },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (state.query.isBlank()) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        actions = {
            IconButton(
                onClick = {
                    onUiEvent(SearchResultEvent.UI.OnNavScreen(Screen.SearchInput(state.query)))
                },
                content = {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_action_search),
                        contentDescription = stringResource(Res.string.global_search),
                    )
                }
            )
        },
        onNavigationClick = { onUiEvent(SearchResultEvent.UI.OnNavUp) }
    )
}
