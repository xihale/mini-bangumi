package top.xihale.bangumi.mini.features.tag.page

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.collections.immutable.persistentListOf
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.empty_search_subtitle
import top.xihale.bangumi.mini.core_resource.resources.empty_tag_subtitle
import top.xihale.bangumi.mini.core_resource.resources.empty_tag_title
import top.xihale.bangumi.mini.core_resource.resources.ic_action_search
import top.xihale.bangumi.mini.core_resource.resources.ic_action_tag
import top.xihale.bangumi.mini.core_resource.resources.zen_empty_filtered_title
import top.xihale.bangumi.mini.features.tag.page.business.TagPageEvent
import top.xihale.bangumi.mini.features.tag.page.business.TagPageState
import top.xihale.bangumi.mini.features.tag.page.business.TagPageViewModel
import top.xihale.bangumi.mini.features.tag.page.business.koinTagPageViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.SubjectSortBrowserType
import top.xihale.bangumi.mini.shared.core.utils.formatShort
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectBrowserBody
import top.xihale.bangumi.mini.shared.data.model.request.list.tag.ListTagParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeTag
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonBox
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLazyVerticalGrid
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptyAction
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptySpec
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyGridState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.component.text.HighlightedText
import top.xihale.bangumi.mini.shared.ui.kts.HideInPreview
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.kts.isExtraSmallScreen
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginGrid
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenEditorialCard

private const val CONTENT_TAG_ITEM = "CONTENT_TAG_ITEM"
private const val TAG_KEY_PREFIX = "tag:"
private val TagItemKey: (ComposeTag, Int) -> Any = { item, _ -> "$TAG_KEY_PREFIX${item.name}" }
private val TagItemContentType: (Int) -> Any = { CONTENT_TAG_ITEM }

/**
 * 标签分页列表路由入口。
 *
 * @param param 标签分页查询参数。
 * @param onNavScreen 路由跳转回调。
 */
@Composable
fun TagPageRoute(
    param: ListTagParam,
    onNavScreen: (Screen) -> Unit,
) = HideInPreview {
    val viewModel: TagPageViewModel = koinTagPageViewModel(param)
    val baseState by viewModel.collectAsState()
    val pagingItems = viewModel.tags.collectAsLazyPagingItems()
    val onUiEvent = remember(onNavScreen) {
        { event: TagPageEvent.UI ->
            when (event) {
                is TagPageEvent.UI.OnNavScreen -> onNavScreen(event.screen)
            }
        }
    }

    viewModel.collectBaseSideEffect {

    }

    TagPageScreen(
        uiState = baseState,
        pagingItems = pagingItems,
        onActionEvent = viewModel::onEvent,
        onUiEvent = onUiEvent,
    )
}

/**
 * 标签分页页面容器。
 *
 * @param uiState 页面 UI 状态。
 * @param pagingItems 标签分页数据流。
 * @param onUiEvent UI 导航事件回调。
 * @param onActionEvent 业务操作事件回调。
 */
@Composable
private fun TagPageScreen(
    uiState: UiState<TagPageState>,
    pagingItems: LazyPagingItems<ComposeTag>,
    onUiEvent: (TagPageEvent.UI) -> Unit,
    onActionEvent: (TagPageEvent.Action) -> Unit,
) {
    val onRefresh = remember(onActionEvent) {
        { loading: Boolean -> onActionEvent(TagPageEvent.Action.OnRefresh(loading)) }
    }

    val skeletonColumns = if (isExtraSmallScreen) 4 else 5
    StateLayout(
        modifier = Modifier.fillMaxSize(),
        onRefresh = onRefresh,
        uiState = uiState,
        loadingContent = {
            TagGridSkeleton(
                columns = skeletonColumns,
                contentPadding = PaddingValues(vertical = ContentMarginHalf, horizontal = ContentMargin),
            )
        },
    ) { state ->
        TagPageScreenContent(state, pagingItems, onUiEvent)
    }
}

/**
 * 标签无边框色阶卡片网格列表。
 *
 * @param state 标签页状态。
 * @param pagingItems 标签分页数据流。
 * @param onUiEvent UI 导航事件回调。
 */
@Composable
private fun TagPageScreenContent(
    state: TagPageState,
    pagingItems: LazyPagingItems<ComposeTag>,
    onUiEvent: (TagPageEvent.UI) -> Unit,
) {
    val isExtraSmall = isExtraSmallScreen
    val columns = remember(isExtraSmall) {
        if (isExtraSmall) GridCells.Fixed(4) else GridCells.Adaptive(80.dp)
    }
    val gridSpacing = ContentMarginGrid
    val contentMargin = ContentMargin
    val contentMarginHalf = ContentMarginHalf
    val bottomPadding = zenContentBottomPadding()
    val gridArrangement = remember(gridSpacing) { Arrangement.spacedBy(gridSpacing) }
    val contentPadding = remember(contentMarginHalf, contentMargin, bottomPadding) {
        PaddingValues(
            start = contentMargin,
            end = contentMargin,
            top = contentMarginHalf,
            bottom = bottomPadding,
        )
    }
    val itemVerticalArrangement = remember(contentMarginHalf) {
        Arrangement.spacedBy(contentMarginHalf, Alignment.CenterVertically)
    }
    val highlights = remember(state.keyword) {
        if (state.keyword.isBlank()) persistentListOf() else persistentListOf(state.keyword)
    }
    val onTagClick = remember(onUiEvent, state.subjectType) {
        { tagName: String ->
            onUiEvent(
                TagPageEvent.UI.OnNavScreen(
                    Screen.SubjectBrowser(
                        body = SubjectBrowserBody(
                            subjectType = state.subjectType,
                            sort = SubjectSortBrowserType.COLLECTS,
                            tags = persistentListOf(tagName),
                        )
                    )
                )
            )
        }
    }

    val hasKeyword = state.keyword.isNotBlank()
    val emptySpec = remember(hasKeyword) {
        if (hasKeyword) {
            ZenEmptySpec(
                icon = Res.drawable.ic_action_search,
                titleRes = Res.string.zen_empty_filtered_title,
                subtitleRes = Res.string.empty_search_subtitle,
                primaryAction = null,
            )
        } else {
            ZenEmptySpec(
                icon = Res.drawable.ic_action_tag,
                titleRes = Res.string.empty_tag_title,
                subtitleRes = Res.string.empty_tag_subtitle,
                primaryAction = ZenEmptyAction.refresh(),
            )
        }
    }

    val skeletonColumns = if (isExtraSmall) 4 else 5
    StateLazyVerticalGrid(
        state = rememberScrollUpLazyGridState(),
        modifier = Modifier.fillMaxSize(),
        pagingItems = pagingItems,
        columns = columns,
        verticalArrangement = gridArrangement,
        horizontalArrangement = gridArrangement,
        contentPadding = contentPadding,
        contentType = TagItemContentType,
        key = TagItemKey,
        emptySpec = emptySpec,
        loadLayout = {
            TagGridSkeleton(
                columns = skeletonColumns,
                contentPadding = PaddingValues(0.dp),
            )
        },
    ) { item, _ ->
        TagGridItem(
            item = item,
            highlights = highlights,
            verticalArrangement = itemVerticalArrangement,
            onTagClick = onTagClick,
        )
    }
}

/**
 * 标签网格静态骨架占位，匹配方形标签卡片的列数与间距。
 *
 * @param columns 每行标签占位数量。
 * @param rows 渲染的行数。
 * @param contentPadding 外围内边距。
 */
@Composable
private fun TagGridSkeleton(
    columns: Int,
    rows: Int = 5,
    contentPadding: PaddingValues,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(ContentMarginGrid),
    ) {
        repeat(rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ContentMarginGrid),
            ) {
                repeat(columns.coerceAtLeast(1)) {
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

/**
 * 单个无边框色阶标签网格卡片。
 *
 * 使用 [ZenEditorialCard] 统一色阶质感，并在无搜索关键字时直接渲染纯文本跳过 `AnnotatedString` 开销。
 *
 * @param item 标签数据模型。
 * @param highlights 需要高亮的关键字列表，已在上层按关键字缓存。
 * @param verticalArrangement 卡片内部垂直排列方式。
 * @param onTagClick 点击标签时的回调，参数为标签名称。
 */
@Composable
private fun TagGridItem(
    item: ComposeTag,
    highlights: SerializeList<String>,
    verticalArrangement: Arrangement.Vertical,
    onTagClick: (String) -> Unit,
) {
    val onClick = remember(item.name, onTagClick) {
        { onTagClick(item.name) }
    }
    val countText = remember(item.count) {
        if (item.count > 0) item.count.formatShort(1) else null
    }

    ZenEditorialCard(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f),
        shape = MaterialTheme.shapes.medium,
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(ContentMarginHalf),
            verticalArrangement = verticalArrangement,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (highlights.isEmpty()) {
                Text(
                    text = item.name,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
            } else {
                HighlightedText(
                    text = item.name,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    highlights = highlights,
                    textAlign = TextAlign.Center,
                    highlightColor = MaterialTheme.colorScheme.primary,
                )
            }
            if (countText != null) {
                Text(
                    text = countText,
                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
