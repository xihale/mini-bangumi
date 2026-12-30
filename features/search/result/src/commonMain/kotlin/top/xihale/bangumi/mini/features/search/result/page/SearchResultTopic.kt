package top.xihale.bangumi.mini.features.search.result.page

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.empty_search_subtitle
import top.xihale.bangumi.mini.core_resource.resources.global_match
import top.xihale.bangumi.mini.core_resource.resources.global_sort
import top.xihale.bangumi.mini.core_resource.resources.global_summary
import top.xihale.bangumi.mini.core_resource.resources.ic_action_topic
import top.xihale.bangumi.mini.core_resource.resources.zen_empty_filtered_title
import top.xihale.bangumi.mini.features.search.result.business.SearchResultEvent
import top.xihale.bangumi.mini.features.search.result.business.SearchResultState
import top.xihale.bangumi.mini.shared.data.model.request.list.topic.ListTopicParam
import top.xihale.bangumi.mini.shared.data.model.request.list.topic.LocalListTopicParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.topic.ComposeTopicDetail
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.repository.TopicRepository
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonList
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLazyColumn
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptyAction
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptySpec
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens.searchMatchTabs
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens.searchSummaryTabs
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens.searchTopicSort
import top.xihale.bangumi.mini.shared.ui.kts.HideInPreview
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.view.topic.TopicPageItem

private const val CONTENT_TYPE_SEARCH_TOPIC_ITEM = "SearchResultTopicItem"

/**
 * 按话题搜索分页参数获取或复用 [SearchResultTopicViewModel] 实例。
 *
 * @param param 话题分页查询参数。
 */
@Composable
fun koinSearchResultTopicViewModel(param: ListTopicParam): SearchResultTopicViewModel {
    return koinViewModel(
        key = param.uniqueKey,
        parameters = { parametersOf(param) },
    )
}

/**
 * 搜索结果页讨论话题分页列表 ViewModel。
 *
 * @param topicRepository 话题数据仓储。
 * @param param 话题分页查询参数。
 */
class SearchResultTopicViewModel(
    topicRepository: TopicRepository,
    param: ListTopicParam,
) : ViewModel() {
    val topics = topicRepository.fetchTopicPager(param).flow.cachedIn(viewModelScope)
}

/**
 * 解析话题搜索结果点击目标路由，仅在话题 ID 有效时返回 [Screen.TopicDetail]。
 *
 * @param item 话题数据。
 */
internal fun searchResultTopicDestination(item: ComposeTopicDetail): Screen.TopicDetail? {
    return item.id.takeIf { it > 0L }?.let { Screen.TopicDetail(it, item.topicType) }
}

/**
 * 解析话题作者点击目标路由，仅在用户名非空时返回 [Screen.UserDetail]。
 *
 * @param user 用户数据。
 */
internal fun searchResultTopicUserDestination(user: ComposeUser): Screen.UserDetail? {
    return user.username.takeIf { it.isNotBlank() }?.let { Screen.UserDetail(it) }
}

/**
 * 搜索结果页“讨论”标签内容，包含排序、匹配模式与简介显示筛选胶囊及分页列表。
 *
 * @param state 搜索结果状态。
 * @param onUiEvent 页面导航等 UI 事件回调。
 * @param onActionEvent 业务操作事件回调。
 */
@Composable
fun SearchResultTopic(
    state: SearchResultState,
    onUiEvent: (SearchResultEvent.UI) -> Unit,
    onActionEvent: (SearchResultEvent.Action) -> Unit,
) {
    val param = state.topicParam

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = ContentMarginHalf, horizontal = ContentMargin),
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            SearchResultDropdownPill(
                labelPrefix = stringResource(Res.string.global_sort),
                current = param.search.order,
                options = searchTopicSort,
                onOptionClick = {
                    onActionEvent(
                        SearchResultEvent.Action.OnUpdateSearchTopicParam(
                            body = param.search.copy(order = it.type),
                        )
                    )
                },
            )

            SearchResultDropdownPill(
                labelPrefix = stringResource(Res.string.global_match),
                current = param.search.exact,
                options = searchMatchTabs,
                onOptionClick = {
                    onActionEvent(
                        SearchResultEvent.Action.OnUpdateSearchTopicParam(
                            body = param.search.copy(exact = it.type),
                        )
                    )
                },
            )

            SearchResultDropdownPill(
                labelPrefix = stringResource(Res.string.global_summary),
                current = param.ui.showSummary,
                options = searchSummaryTabs,
                onOptionClick = {
                    onActionEvent(
                        SearchResultEvent.Action.OnUpdateLayout(
                            ui = param.ui.copy(showSummary = it.type),
                        )
                    )
                },
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            HideInPreview {
                val viewModel = koinSearchResultTopicViewModel(param)
                val topicPagingItems = viewModel.topics.collectAsLazyPagingItems()
                SearchResultTopicListContent(
                    param = param,
                    topicPagingItems = topicPagingItems,
                    onUiEvent = onUiEvent,
                )
            }
        }
    }
}

/**
 * 讨论话题搜索分页列表内容区域。
 *
 * @param param 当前话题分页参数，用于向 [TopicPageItem] 提供关键词高亮与简介开关。
 * @param topicPagingItems 话题分页数据。
 * @param onUiEvent 页面导航等 UI 事件回调。
 */
@Composable
private fun SearchResultTopicListContent(
    param: ListTopicParam,
    topicPagingItems: LazyPagingItems<ComposeTopicDetail>,
    onUiEvent: (SearchResultEvent.UI) -> Unit,
) {
    val onClickTopic = remember(onUiEvent) {
        { item: ComposeTopicDetail ->
            searchResultTopicDestination(item)?.let { destination ->
                onUiEvent(SearchResultEvent.UI.OnNavScreen(destination))
            }
            Unit
        }
    }
    val onClickUser = remember(onUiEvent) {
        { user: ComposeUser ->
            searchResultTopicUserDestination(user)?.let { destination ->
                onUiEvent(SearchResultEvent.UI.OnNavScreen(destination))
            }
            Unit
        }
    }

    CompositionLocalProvider(LocalListTopicParam provides param) {
        StateLazyColumn(
            modifier = Modifier.fillMaxSize(),
            pagingItems = topicPagingItems,
            state = rememberScrollUpLazyListState(),
            userScrollEnabled = true,
            contentPadding = PaddingValues(
                top = ContentMarginHalf,
                bottom = zenContentBottomPadding(),
            ),
            key = { item, _ -> item.id },
            contentType = { _ -> CONTENT_TYPE_SEARCH_TOPIC_ITEM },
            emptySpec = ZenEmptySpec(
                icon = Res.drawable.ic_action_topic,
                titleRes = Res.string.zen_empty_filtered_title,
                subtitleRes = Res.string.empty_search_subtitle,
                primaryAction = ZenEmptyAction.refresh(),
            ),
            loadLayout = { SearchResultTopicSkeleton() },
            itemContent = { item, _ ->
                TopicPageItem(
                    modifier = Modifier.fillMaxWidth(),
                    item = item,
                    showMenu = false,
                    onClick = onClickTopic,
                    onClickUser = onClickUser,
                )
            },
        )
    }
}

/**
 * 讨论话题搜索结果首屏静态骨架占位。
 */
@Composable
private fun SearchResultTopicSkeleton() {
    SkeletonList(
        count = 8,
        showDivider = false,
        showMedia = true,
        mediaSize = 44.dp,
        lineCount = 3,
    )
}
