package top.xihale.bangumi.mini.features.subject.page

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import top.xihale.bangumi.mini.features.subject.page.business.SubjectPageEvent
import top.xihale.bangumi.mini.features.subject.page.business.SubjectPageSideEffect
import top.xihale.bangumi.mini.features.subject.page.business.SubjectPageState
import top.xihale.bangumi.mini.features.subject.page.business.SubjectPageViewModel
import top.xihale.bangumi.mini.features.subject.page.business.koinSubjectPageViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.utils.ignoreLazyGridContentPadding
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.ListSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.LocalListSubjectParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonSubjectGrid
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLazyColumn
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLazyVerticalGrid
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyGridState
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState
import top.xihale.bangumi.mini.shared.ui.kts.HideInPreview
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.kts.isExtraSmallScreen
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginGrid
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectCardItem
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectLineItem
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectLineSkeletonItem
import org.orbitmvi.orbit.compose.collectAsState

private const val ITEM_HEADER = "Header"
private const val CONTENT_TYPE_SUBJECT_CARD = "SubjectCard"
private const val CONTENT_TYPE_SUBJECT_LINE = "SubjectLine"

@Composable
fun SubjectPageRoute(
    param: ListSubjectParam,
    header: (@Composable () -> Unit)? = null,
    headerSticky: Boolean = false,
    onNavScreen: (Screen) -> Unit,
) = HideInPreview {
    val viewModel: SubjectPageViewModel = koinSubjectPageViewModel(param)
    val baseState by viewModel.collectAsState()
    val pagingItems = viewModel.subjects.collectAsLazyPagingItems()

    viewModel.collectBaseSideEffect { }

    val onUiEvent = remember(onNavScreen) {
        { event: SubjectPageEvent.UI ->
            when (event) {
                is SubjectPageEvent.UI.OnNavScreen -> onNavScreen(event.screen)
            }
        }
    }

    CompositionLocalProvider(LocalListSubjectParam provides param) {
        SubjectPageScreen(
            uiState = baseState,
            pagingItems = pagingItems,
            header = header,
            headerSticky = headerSticky,
            onActionEvent = viewModel::onEvent,
            onUiEvent = onUiEvent,
        )
    }
}

@Composable
private fun SubjectPageScreen(
    uiState: UiState<SubjectPageState>,
    pagingItems: LazyPagingItems<ComposeSubjectRelation>,
    header: (@Composable () -> Unit)? = null,
    headerSticky: Boolean = false,
    onUiEvent: (SubjectPageEvent.UI) -> Unit,
    onActionEvent: (SubjectPageEvent.Action) -> Unit,
) {
    val gridColumns = if (isExtraSmallScreen) 3 else 4
    StateLayout(
        modifier = Modifier.fillMaxSize(),
        onRefresh = { onActionEvent(SubjectPageEvent.Action.OnRefresh(it)) },
        uiState = uiState,
        loadingContent = {
            if (uiState.data.param.ui.gridLayout) {
                SkeletonSubjectGrid(
                    columns = gridColumns,
                    rows = 4,
                    contentPadding = PaddingValues(ContentMarginGrid),
                    horizontalSpacing = ContentMarginHalf,
                    verticalSpacing = ContentMarginHalf,
                )
            } else {
                SubjectLineSkeletonList()
            }
        },
    ) { state ->
        SubjectPageScreenContent(
            state = state,
            pagingItems = pagingItems,
            header = header,
            headerSticky = headerSticky,
            onUiEvent = onUiEvent,
            onActionEvent = onActionEvent
        )
    }
}


@Composable
private fun SubjectPageScreenContent(
    state: SubjectPageState,
    pagingItems: LazyPagingItems<ComposeSubjectRelation>,
    header: (@Composable () -> Unit)? = null,
    headerSticky: Boolean = false,
    onUiEvent: (SubjectPageEvent.UI) -> Unit,
    onActionEvent: (SubjectPageEvent.Action) -> Unit,
) {

    val isExtraSmall = isExtraSmallScreen
    if (state.param.ui.gridLayout) {
        val gridCells = if (isExtraSmall) GridCells.Fixed(3) else GridCells.Adaptive(100.dp)
        val skeletonColumns = if (isExtraSmall) 3 else 4

        StateLazyVerticalGrid(
            state = rememberScrollUpLazyGridState(),
            modifier = Modifier.fillMaxSize(),
            columns = gridCells,
            pagingItems = pagingItems,
            header = {
                if (header != null) {
                    if (headerSticky) stickyHeader(
                        key = ITEM_HEADER,
                        contentType = ITEM_HEADER,
                        content = { Box(modifier = Modifier.ignoreLazyGridContentPadding(12.dp)) { header() } }
                    )
                    else item(
                        key = ITEM_HEADER,
                        contentType = ITEM_HEADER,
                        content = { Box(modifier = Modifier.ignoreLazyGridContentPadding(12.dp)) { header() } }
                    )
                }
            },
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            contentPadding = PaddingValues(ContentMarginGrid),
            key = { item, index ->
                if (item.subject.id > 0L) "${item.subject.id}-$index" else "empty-$index"
            },
            contentType = { CONTENT_TYPE_SUBJECT_CARD },
            loadLayout = {
                SkeletonSubjectGrid(
                    columns = skeletonColumns,
                    rows = 4,
                    contentPadding = PaddingValues(0.dp),
                    horizontalSpacing = ContentMarginHalf,
                    verticalSpacing = ContentMarginHalf,
                )
            },
        ) { item, _ ->
            SubjectCardItem(
                modifier = Modifier.fillMaxWidth(),
                display = item,
                style = MaterialTheme.typography.bodyMedium,
                onClick = remember(item.subject.id, onUiEvent) {
                    { onUiEvent(SubjectPageEvent.UI.OnNavScreen(Screen.SubjectDetail(item.subject.id))) }
                }
            )
        }
    } else {
        val lazyListState = rememberScrollUpLazyListState()

        StateLazyColumn(
            state = lazyListState,
            pagingItems = pagingItems,
            header = {
                if (header != null) {
                    if (headerSticky) stickyHeader(key = ITEM_HEADER, contentType = ITEM_HEADER) { header() }
                    else item(key = ITEM_HEADER, contentType = ITEM_HEADER) { header() }
                }
            },
            modifier = Modifier.fillMaxSize(),
            key = { item, index ->
                if (item.subject.id > 0L) "${item.subject.id}-$index" else "empty-$index"
            },
            contentType = { CONTENT_TYPE_SUBJECT_LINE },
            loadLayout = { SubjectLineSkeletonList() },
        ) { item, _ ->
            SubjectLineItem(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(ContentMargin),
                display = item,
                onClick = remember(item.subject.id, onUiEvent) {
                    { onUiEvent(SubjectPageEvent.UI.OnNavScreen(Screen.SubjectDetail(item.subject.id))) }
                }
            )
            HorizontalDivider()
        }
    }
}

/**
 * 条目列表视图下的静态骨架占位列表，与 [SubjectLineItem] 行结构保持一致。
 *
 * @param count 渲染的骨架行数量
 */
@Composable
private fun SubjectLineSkeletonList(count: Int = 8) {
    Column(modifier = Modifier.fillMaxWidth()) {
        repeat(count) {
            SubjectLineSkeletonItem(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(ContentMargin),
            )
            HorizontalDivider()
        }
    }
}
