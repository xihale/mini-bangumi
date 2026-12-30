package top.xihale.bangumi.mini.features.community.group.browser

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlinx.collections.immutable.PersistentList
import org.jetbrains.compose.resources.stringResource
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.group_browser_title
import top.xihale.bangumi.mini.features.community.group.browser.business.GroupBrowserEvent
import top.xihale.bangumi.mini.features.community.group.browser.business.GroupBrowserState
import top.xihale.bangumi.mini.features.community.group.browser.business.GroupBrowserViewModel
import top.xihale.bangumi.mini.features.community.list.GroupListRoute
import top.xihale.bangumi.mini.shared.core.types.list.ListGroupType
import top.xihale.bangumi.mini.shared.data.manager.shared.currentSettings
import top.xihale.bangumi.mini.shared.data.model.request.list.group.ListGroupBrowserParam
import top.xihale.bangumi.mini.shared.data.model.request.list.group.ListGroupParam
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.layout.BgmRequireLogin
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.scroll.LocalZenChromeState
import top.xihale.bangumi.mini.shared.ui.component.scroll.ZenCollapsibleHeader
import top.xihale.bangumi.mini.shared.ui.component.scroll.ZenStatusBarScrim
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberEffectiveZenChromeState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenScaffoldContentWindowInsets
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenScrollSource
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf

/**
 * 小组目录浏览页路由入口，绑定 [GroupBrowserViewModel] 并处理导航事件。
 *
 * @param viewModel 小组目录状态控制器。
 * @param onNavUp 返回上一级回调。
 * @param onNavScreen 跳转目标页面回调。
 */
@Composable
fun GroupBrowserRoute(
    viewModel: GroupBrowserViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val baseState by viewModel.collectAsState()

    viewModel.collectBaseSideEffect {
    }

    GroupBrowserScreen(
        state = baseState.data,
        onActionEvent = viewModel::onEvent,
        onUiEvent = {
            when (it) {
                GroupBrowserEvent.UI.OnNavUp -> onNavUp()
                is GroupBrowserEvent.UI.OnNavScreen -> onNavScreen(it.screen)
            }
        },
    )
}

/**
 * 小组目录浏览页主视图，支持按成员关系（全部、我加入的、我管理的）过滤及按话题、成员、创建时间排序。
 *
 * @param state 小组目录页面状态。
 * @param onUiEvent 页面导航等 UI 事件回调。
 * @param onActionEvent 筛选与排序变更回调。
 */
@Composable
private fun GroupBrowserScreen(
    state: GroupBrowserState,
    onUiEvent: (GroupBrowserEvent.UI) -> Unit,
    onActionEvent: (GroupBrowserEvent.Action) -> Unit,
) {
    val zenScope = rememberEffectiveZenChromeState(enabled = currentSettings().ui.zenMode)

    CompositionLocalProvider(LocalZenChromeState provides zenScope.state) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .zenScrollSource(zenScope),
                contentWindowInsets = zenScaffoldContentWindowInsets(),
                topBar = {
                    ZenCollapsibleHeader(state = zenScope.state) {
                        BgmTopAppBar(
                            title = stringResource(Res.string.group_browser_title),
                            onNavigationClick = { onUiEvent(GroupBrowserEvent.UI.OnNavUp) },
                        )
                    }
                },
            ) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                ) {
                    GroupBrowserFilterChipRow(
                        items = state.filterModes,
                        selected = state.selectedMode,
                        onSelect = { onActionEvent(GroupBrowserEvent.Action.OnSelectMode(it)) },
                    )

                    GroupBrowserFilterChipRow(
                        items = state.sortTypes,
                        selected = state.selectedSort,
                        onSelect = { onActionEvent(GroupBrowserEvent.Action.OnSelectSort(it)) },
                    )

                    BgmRequireLogin(
                        modifier = Modifier.fillMaxSize(),
                        enable = state.requiresLogin,
                    ) {
                        GroupListRoute(
                            param = remember(state.selectedMode, state.selectedSort) {
                                ListGroupParam(
                                    type = ListGroupType.BROWSER,
                                    browser = ListGroupBrowserParam(
                                        mode = state.selectedMode,
                                        sort = state.selectedSort,
                                    ),
                                )
                            },
                            onNavScreen = { onUiEvent(GroupBrowserEvent.UI.OnNavScreen(it)) },
                        )
                    }
                }
            }

            ZenStatusBarScrim(
                chromeState = zenScope.state,
                modifier = Modifier.align(Alignment.TopStart),
            )
        }
    }
}

/**
 * 小组目录水平滚动筛选芯片条。
 *
 * @param items 筛选选项列表。
 * @param selected 当前选中项键值。
 * @param onSelect 选中回调。
 * @param modifier 外部修饰符。
 */
@Composable
private fun <T : Any> GroupBrowserFilterChipRow(
    items: PersistentList<ComposeTextTab<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = ContentMargin, vertical = ContentMarginHalf / 2),
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        items(items = items, key = { it.type }) { tab ->
            val label = tab.displayText()
            FilterChip(
                selected = tab.type == selected,
                onClick = { onSelect(tab.type) },
                label = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                    )
                },
            )
        }
    }
}
