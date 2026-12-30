package top.xihale.bangumi.mini.features.community.rakuen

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
import kotlinx.collections.immutable.PersistentList
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.ic_action_group
import top.xihale.bangumi.mini.core_resource.resources.rakuen_open_groups_cd
import top.xihale.bangumi.mini.core_resource.resources.rakuen_title
import top.xihale.bangumi.mini.features.community.list.BlogListRoute
import top.xihale.bangumi.mini.features.community.list.TopicListRoute
import top.xihale.bangumi.mini.features.community.rakuen.business.RakuenEvent
import top.xihale.bangumi.mini.features.community.rakuen.business.RakuenState
import top.xihale.bangumi.mini.features.community.rakuen.business.RakuenTab
import top.xihale.bangumi.mini.features.community.rakuen.business.RakuenViewModel
import top.xihale.bangumi.mini.shared.core.types.list.ListBlogType
import top.xihale.bangumi.mini.shared.core.types.list.ListTopicType
import top.xihale.bangumi.mini.shared.data.manager.shared.currentSettings
import top.xihale.bangumi.mini.shared.data.model.request.list.blog.ListBlogParam
import top.xihale.bangumi.mini.shared.data.model.request.list.topic.ListTopicParam
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.layout.BgmRequireLogin
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.pager.BgmTabHorizontalPager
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
 * 超展开社区聚合页路由入口，绑定 [RakuenViewModel] 并处理页面导航事件。
 *
 * @param viewModel 超展开状态控制器。
 * @param onNavUp 返回上一级回调。
 * @param onNavScreen 跳转目标页面回调。
 */
@Composable
fun RakuenRoute(
    viewModel: RakuenViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val baseState by viewModel.collectAsState()

    viewModel.collectBaseSideEffect {
    }

    RakuenScreen(
        state = baseState.data,
        onActionEvent = viewModel::onEvent,
        onUiEvent = {
            when (it) {
                RakuenEvent.UI.OnNavUp -> onNavUp()
                is RakuenEvent.UI.OnNavScreen -> onNavScreen(it.screen)
            }
        },
    )
}

/**
 * 超展开社区聚合页主视图，遵循 Zen 沉浸式顶栏折叠规范并提供小组话题、条目话题与日志三个子分页。
 *
 * @param state 超展开页面状态。
 * @param onUiEvent 页面导航等 UI 事件回调。
 * @param onActionEvent 业务筛选动作回调。
 */
@Composable
private fun RakuenScreen(
    state: RakuenState,
    onUiEvent: (RakuenEvent.UI) -> Unit,
    onActionEvent: (RakuenEvent.Action) -> Unit,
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
                            title = stringResource(Res.string.rakuen_title),
                            onNavigationClick = { onUiEvent(RakuenEvent.UI.OnNavUp) },
                            actions = {
                                IconButton(
                                    onClick = {
                                        onUiEvent(RakuenEvent.UI.OnNavScreen(Screen.GroupBrowser))
                                    },
                                ) {
                                    Icon(
                                        imageVector = vectorResource(Res.drawable.ic_action_group),
                                        contentDescription = stringResource(Res.string.rakuen_open_groups_cd),
                                    )
                                }
                            },
                        )
                    }
                },
            ) { padding ->
                BgmTabHorizontalPager(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    tabs = state.tabs,
                    collapseTabBar = true,
                ) { page ->
                    when (state.tabs[page].type) {
                        RakuenTab.GROUP_TOPICS -> RakuenGroupTopicsPage(
                            state = state,
                            onSelectFilter = {
                                onActionEvent(RakuenEvent.Action.OnSelectGroupTopicFilter(it))
                            },
                            onNavScreen = { onUiEvent(RakuenEvent.UI.OnNavScreen(it)) },
                        )

                        RakuenTab.SUBJECT_TOPICS -> RakuenSubjectTopicsPage(
                            onNavScreen = { onUiEvent(RakuenEvent.UI.OnNavScreen(it)) },
                        )

                        RakuenTab.BLOGS -> RakuenBlogsPage(
                            state = state,
                            onSelectSubjectType = {
                                onActionEvent(RakuenEvent.Action.OnSelectBlogSubjectType(it))
                            },
                            onNavScreen = { onUiEvent(RakuenEvent.UI.OnNavScreen(it)) },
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
 * 超展开「小组话题」子分页，支持按全站、已加入、我创建的、我回复的进行筛选，未登录时对个人筛选展示登录引导。
 *
 * @param state 超展开页面状态。
 * @param onSelectFilter 切换小组话题筛选回调。
 * @param onNavScreen 路由跳转回调。
 */
@Composable
private fun RakuenGroupTopicsPage(
    state: RakuenState,
    onSelectFilter: (String) -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        RakuenFilterChipRow(
            items = state.groupTopicFilters,
            selected = state.selectedGroupTopicFilter,
            onSelect = onSelectFilter,
        )

        BgmRequireLogin(
            modifier = Modifier.fillMaxSize(),
            enable = state.isGroupTopicFilterRequiresLogin,
        ) {
            TopicListRoute(
                param = remember(state.selectedGroupTopicFilter) {
                    ListTopicParam(
                        type = ListTopicType.GROUP_ALL,
                        mode = state.selectedGroupTopicFilter,
                    )
                },
                onNavScreen = onNavScreen,
            )
        }
    }
}

/**
 * 超展开「条目话题」子分页。
 *
 * @param onNavScreen 路由跳转回调。
 */
@Composable
private fun RakuenSubjectTopicsPage(
    onNavScreen: (Screen) -> Unit,
) {
    TopicListRoute(
        param = remember {
            ListTopicParam(type = ListTopicType.SUBJECT_ALL)
        },
        onNavScreen = onNavScreen,
    )
}

/**
 * 超展开「日志」子分页，支持按条目频道类型筛选全站日志。
 *
 * @param state 超展开页面状态。
 * @param onSelectSubjectType 切换频道类型回调。
 * @param onNavScreen 路由跳转回调。
 */
@Composable
private fun RakuenBlogsPage(
    state: RakuenState,
    onSelectSubjectType: (Int) -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        RakuenFilterChipRow(
            items = state.blogSubjectFilters,
            selected = state.selectedBlogSubjectType,
            onSelect = onSelectSubjectType,
        )

        BlogListRoute(
            param = remember(state.selectedBlogSubjectType) {
                ListBlogParam(
                    type = ListBlogType.BROWSER,
                    browserType = state.selectedBlogSubjectType,
                )
            },
            onNavScreen = onNavScreen,
        )
    }
}

/**
 * 水平滚动筛选芯片条。
 *
 * @param items 筛选选项列表。
 * @param selected 当前选中项键值。
 * @param onSelect 选中回调。
 * @param modifier 外部修饰符。
 */
@Composable
private fun <T : Any> RakuenFilterChipRow(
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
