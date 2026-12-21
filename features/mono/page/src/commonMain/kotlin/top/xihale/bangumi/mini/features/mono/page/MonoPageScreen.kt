package top.xihale.bangumi.mini.features.mono.page

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import top.xihale.bangumi.mini.features.mono.page.business.MonoPageEvent
import top.xihale.bangumi.mini.features.mono.page.business.MonoPageState
import top.xihale.bangumi.mini.features.mono.page.business.MonoPageViewModel
import top.xihale.bangumi.mini.features.mono.page.business.koinMonoPageViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.utils.ignoreLazyGridContentPadding
import top.xihale.bangumi.mini.shared.data.model.request.list.mono.ListMonoParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoDisplay
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonList
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonSubjectGrid
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLazyColumn
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLazyVerticalGrid
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionKeys
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionOrigins
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedContainerBounds
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedCoverElement
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyGridState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginGrid
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.view.mono.MonoCardItem
import top.xihale.bangumi.mini.shared.ui.view.mono.MonoLineItem
import org.orbitmvi.orbit.compose.collectAsState

private const val CONTENT_TYPE_HEADER = "CONTENT_TYPE_HEADER"
private const val CONTENT_TYPE_MONO_ITEM = "CONTENT_TYPE_MONO_ITEM"

@Composable
fun MonoPageRoute(
    param: ListMonoParam,
    viewModel: MonoPageViewModel = koinMonoPageViewModel(param),
    headerSticky: Boolean = false,
    header: @Composable (() -> Unit)? = null,
    onNavUp: () -> Unit = {},
    onNavScreen: (Screen) -> Unit = {},
) {
    val baseState by viewModel.collectAsState()
    val pagingItems = viewModel.monos.collectAsLazyPagingItems()

    viewModel.collectBaseSideEffect {}

    val onUiEvent = remember(onNavUp, onNavScreen) {
        { event: MonoPageEvent.UI ->
            when (event) {
                is MonoPageEvent.UI.OnNavUp -> onNavUp()
                is MonoPageEvent.UI.OnNavScreen -> onNavScreen(event.screen)
            }
        }
    }

    MonoPageScreen(
        uiState = baseState,
        pagingItems = pagingItems,
        headerSticky = headerSticky,
        header = header,
        onActionEvent = viewModel::onEvent,
        onUiEvent = onUiEvent,
    )
}

@Composable
private fun MonoPageScreen(
    uiState: UiState<MonoPageState>,
    pagingItems: LazyPagingItems<ComposeMonoDisplay>,
    onUiEvent: (MonoPageEvent.UI) -> Unit,
    onActionEvent: (MonoPageEvent.Action) -> Unit,
    headerSticky: Boolean = false,
    header: @Composable (() -> Unit)? = null,
) {
    StateLayout(
        modifier = Modifier.fillMaxSize(),
        onRefresh = { onActionEvent(MonoPageEvent.Action.OnRefresh(it)) },
        uiState = uiState,
        loadingContent = {
            if (uiState.data.param.ui.gridLayout) {
                SkeletonSubjectGrid(
                    columns = 3,
                    rows = 4,
                    aspectRatio = 1f,
                    contentPadding = PaddingValues(horizontal = ContentMarginGrid, vertical = ContentMarginHalf),
                    horizontalSpacing = ContentMarginHalf,
                    verticalSpacing = ContentMarginHalf,
                )
            } else {
                SkeletonList(
                    count = 8,
                    showDivider = true,
                    showMedia = true,
                    mediaSize = 56.dp,
                    mediaShape = MaterialTheme.shapes.small,
                    lineCount = 3,
                )
            }
        },
    ) { state ->
        if (state.param.ui.gridLayout) {
            MonoPageGridLayout(pagingItems, header, headerSticky, onUiEvent)
        } else {
            MonoPageLineLayout(pagingItems, header, headerSticky, onUiEvent)
        }
    }
}

/**
 * 列表布局
 */
@Composable
private fun MonoPageLineLayout(
    pagingItems: LazyPagingItems<ComposeMonoDisplay>,
    header: @Composable (() -> Unit)?,
    headerSticky: Boolean,
    onUiEvent: (MonoPageEvent.UI) -> Unit,
) {
    val onItemClick: (Long, Int) -> Unit = remember(onUiEvent) {
        { id, type ->
            onUiEvent(MonoPageEvent.UI.OnNavScreen(Screen.MonoDetail(id, type)))
        }
    }

    StateLazyColumn(
        state = top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState(),
        modifier = Modifier.fillMaxSize(),
        pagingItems = pagingItems,
        contentPadding = PaddingValues(bottom = zenContentBottomPadding()),
        header = {
            if (header != null) {
                if (headerSticky) {
                    stickyHeader(
                        key = CONTENT_TYPE_HEADER,
                        contentType = CONTENT_TYPE_HEADER,
                        content = { header() }
                    )
                } else {
                    item(
                        key = CONTENT_TYPE_HEADER,
                        contentType = CONTENT_TYPE_HEADER,
                        content = { header() }
                    )
                }
            }
        },
        key = { item, index -> "${item.key}-$index" },
        contentType = { CONTENT_TYPE_MONO_ITEM },
        loadLayout = {
            SkeletonList(
                count = 8,
                showDivider = true,
                showMedia = true,
                mediaSize = 56.dp,
                mediaShape = MaterialTheme.shapes.small,
                lineCount = 3,
            )
        },
    ) { item, index ->
        MonoLineItem(
            modifier = Modifier
                .fillMaxWidth()
                .sharedContainerBounds(
                    key = SharedTransitionKeys.monoCard(item.id, item.type.toString(), "mono_line_$index"),
                    shape = MaterialTheme.shapes.small,
                    enabled = item.id > 0L,
                ),
            avatarModifier = Modifier.sharedCoverElement(
                key = SharedTransitionKeys.monoAvatar(item.id, item.type.toString(), "mono_line_$index"),
                enabled = item.id > 0L,
            ),
            item = item,
            onClick = { id, type ->
                SharedTransitionOrigins.selectMono(id, type.toString(), "mono_line_$index")
                onItemClick(id, type)
            }
        )
    }
}

/**
 * 网格布局
 */
@Composable
private fun MonoPageGridLayout(
    pagingItems: LazyPagingItems<ComposeMonoDisplay>,
    header: @Composable (() -> Unit)?,
    headerSticky: Boolean,
    onUiEvent: (MonoPageEvent.UI) -> Unit,
) {
    val onItemClick: (Long, Int) -> Unit = remember(onUiEvent) {
        { id, type ->
            onUiEvent(MonoPageEvent.UI.OnNavScreen(Screen.MonoDetail(id, type)))
        }
    }

    StateLazyVerticalGrid(
        state = rememberScrollUpLazyGridState(),
        modifier = Modifier.fillMaxSize(),
        pagingItems = pagingItems,
        columns = GridCells.Adaptive(100.dp),
        contentPadding = PaddingValues(
            start = 12.dp,
            end = 12.dp,
            top = ContentMarginHalf,
            bottom = zenContentBottomPadding(),
        ),
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        header = {
            if (header != null) {
                if (headerSticky) stickyHeader(
                    key = CONTENT_TYPE_HEADER,
                    contentType = CONTENT_TYPE_HEADER,
                    content = { Box(modifier = Modifier.ignoreLazyGridContentPadding(12.dp)) { header() } }
                ) else item(
                    key = CONTENT_TYPE_HEADER,
                    contentType = CONTENT_TYPE_HEADER,
                    span = { GridItemSpan(maxLineSpan) },
                    content = { Box(modifier = Modifier.ignoreLazyGridContentPadding(12.dp)) { header() } }
                )
            }
        },
        key = { item, index -> "${item.key}-$index" },
        contentType = { CONTENT_TYPE_MONO_ITEM },
        loadLayout = {
            SkeletonSubjectGrid(
                columns = 3,
                rows = 4,
                aspectRatio = 1f,
                contentPadding = PaddingValues(0.dp),
                horizontalSpacing = ContentMarginHalf,
                verticalSpacing = ContentMarginHalf,
            )
        },
    ) { item, index ->
        MonoCardItem(
            modifier = Modifier
                .fillMaxWidth()
                .sharedContainerBounds(
                    key = SharedTransitionKeys.monoCard(item.id, item.type.toString(), "mono_grid_$index"),
                    shape = MaterialTheme.shapes.small,
                    enabled = item.id > 0L,
                ),
            avatarModifier = Modifier.sharedCoverElement(
                key = SharedTransitionKeys.monoAvatar(item.id, item.type.toString(), "mono_grid_$index"),
                enabled = item.id > 0L,
            ),
            item = item,
            onClick = { id, type ->
                SharedTransitionOrigins.selectMono(id, type.toString(), "mono_grid_$index")
                onItemClick(id, type)
            }
        )
    }
}
