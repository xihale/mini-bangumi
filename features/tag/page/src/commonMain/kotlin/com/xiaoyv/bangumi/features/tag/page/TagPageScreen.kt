package com.xiaoyv.bangumi.features.tag.page

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import com.xiaoyv.bangumi.features.tag.page.business.TagPageEvent
import com.xiaoyv.bangumi.features.tag.page.business.TagPageState
import com.xiaoyv.bangumi.features.tag.page.business.TagPageViewModel
import com.xiaoyv.bangumi.features.tag.page.business.koinTagPageViewModel
import com.xiaoyv.bangumi.shared.core.mvi.UiState
import com.xiaoyv.bangumi.shared.core.types.SubjectSortBrowserType
import com.xiaoyv.bangumi.shared.core.utils.formatShort
import com.xiaoyv.bangumi.shared.core.utils.serialization.SerializeList
import com.xiaoyv.bangumi.shared.data.model.request.list.subject.SubjectBrowserBody
import com.xiaoyv.bangumi.shared.data.model.request.list.tag.ListTagParam
import com.xiaoyv.bangumi.shared.data.model.response.bgm.ComposeTag
import com.xiaoyv.bangumi.shared.ui.component.layout.state.StateLayout
import com.xiaoyv.bangumi.shared.ui.component.layout.state.StateLazyVerticalGrid
import com.xiaoyv.bangumi.shared.ui.component.navigation.Screen
import com.xiaoyv.bangumi.shared.ui.component.scroll.rememberScrollUpLazyGridState
import com.xiaoyv.bangumi.shared.ui.component.text.HighlightedText
import com.xiaoyv.bangumi.shared.ui.kts.HideInPreview
import com.xiaoyv.bangumi.shared.ui.kts.collectBaseSideEffect
import com.xiaoyv.bangumi.shared.ui.kts.isExtraSmallScreen
import com.xiaoyv.bangumi.shared.ui.theme.ContentMargin
import com.xiaoyv.bangumi.shared.ui.theme.ContentMarginGrid
import com.xiaoyv.bangumi.shared.ui.theme.ContentMarginHalf
import kotlinx.collections.immutable.persistentListOf
import org.orbitmvi.orbit.compose.collectAsState

private const val CONTENT_TAG_ITEM = "CONTENT_TAG_ITEM"
private const val TAG_KEY_PREFIX = "tag:"
private val TagHighlightColor = Color.Green.copy(green = 0.8f)
private val TagItemKey: (ComposeTag, Int) -> Any = { item, _ -> "$TAG_KEY_PREFIX${item.name}" }
private val TagItemContentType: (Int) -> Any = { CONTENT_TAG_ITEM }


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

    StateLayout(
        modifier = Modifier.fillMaxSize(),
        onRefresh = onRefresh,
        uiState = uiState,
    ) { state ->
        TagPageScreenContent(state, pagingItems, onUiEvent)
    }
}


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
    val gridArrangement = remember(gridSpacing) { Arrangement.spacedBy(gridSpacing) }
    val contentPadding = remember(contentMarginHalf, contentMargin) {
        PaddingValues(vertical = contentMarginHalf, horizontal = contentMargin)
    }
    val itemVerticalArrangement = remember(contentMarginHalf) {
        Arrangement.spacedBy(contentMarginHalf, Alignment.CenterVertically)
    }
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant
    val cardBorder = remember(outlineVariant) { BorderStroke(1.dp, outlineVariant) }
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
    ) { item, _ ->
        TagGridItem(
            item = item,
            highlights = highlights,
            cardBorder = cardBorder,
            verticalArrangement = itemVerticalArrangement,
            onTagClick = onTagClick,
        )
    }
}

/**
 * 单个标签网格卡片。
 *
 * 使用轻量 `Column` + `border` + `clickable` 替代 `OutlinedCard`，
 * 避免每个可见卡片创建额外的 `Surface` 层级与 `CompositionLocalProvider`，
 * 并在无搜索关键字时直接渲染纯文本 `Text` 以跳过 `AnnotatedString` 构建开销。
 *
 * @param item 标签数据模型
 * @param highlights 需要高亮的关键字列表，已在上层按关键字缓存
 * @param cardBorder 卡片边框样式，已在上层按主题颜色缓存
 * @param verticalArrangement 卡片内部垂直排列方式
 * @param onTagClick 点击标签时的回调，参数为标签名称
 */
@Composable
private fun TagGridItem(
    item: ComposeTag,
    highlights: SerializeList<String>,
    cardBorder: BorderStroke,
    verticalArrangement: Arrangement.Vertical,
    onTagClick: (String) -> Unit,
) {
    val onClick = remember(item.name, onTagClick) {
        { onTagClick(item.name) }
    }
    val countText = remember(item.count) {
        if (item.count > 0) item.count.formatShort(1) else null
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surface)
            .border(border = cardBorder, shape = MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick)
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
                highlightColor = TagHighlightColor,
            )
        }
        if (countText != null) {
            Text(
                text = countText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
