@file:OptIn(ExperimentalFoundationApi::class)

package top.xihale.bangumi.mini.shared.ui.component.layout.state

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridItemScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults.Indicator
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_no_more
import top.xihale.bangumi.mini.shared.ui.component.layout.BgmRefreshBox
import top.xihale.bangumi.mini.shared.ui.component.layout.LocalCollapsingPullRefresh
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyStaggeredGridState
import org.jetbrains.compose.resources.stringResource

private const val LOAD_MORE = "LOAD_MORE"
private const val REFRESH_LOADING = "REFRESH_LOADING"
private const val REFRESH_EMPTY = "REFRESH_EMPTY"
private const val REFRESH_ERROR = "REFRESH_ERROR"
private const val REFRESH_ERROR_BANNER = "REFRESH_ERROR_BANNER"

/**
 * A composable function that provides a lazy column with built-in support for paging, loading states, and error handling.
 *
 * @param T The type of the items in the list.
 * @param pagingItems The [LazyPagingItems] instance that provides the data for the list.
 * @param modifier The modifier to be applied to the layout.
 * @param key A function that provides a unique key for each item in the list.
 * @param state The state of the lazy list.
 * @param contentPadding The padding to be applied to the content of the list.
 * @param showContentLoadingWhenRefresh Whether to show the content loading indicator when refreshing.
 * @param reverseLayout Whether the layout should be reversed.
 * @param verticalArrangement The vertical arrangement of the items in the list.
 * @param horizontalAlignment The horizontal alignment of the items in the list.
 * @param header A composable function that defines the header of the list.
 * @param onRefresh A function that is called when the user refreshes the list.
 * @param emptyLayout A composable function that is displayed when the list is empty.
 * @param loadLayout A composable function that is displayed when the list is loading.
 * @param errorLayout A composable function that is displayed when an error occurs.
 * @param itemContent A composable function that defines the content of each item in the list.
 */
@Composable
fun <T : Any> StateLazyColumn(
    pagingItems: LazyPagingItems<T>,
    modifier: Modifier = Modifier,
    key: ((T, index: Int) -> Any)? = null,
    state: LazyListState = rememberScrollUpLazyListState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    showContentLoadingWhenRefresh: Boolean = false,
    reverseLayout: Boolean = false,
    userScrollEnabled: Boolean = pagingItems.itemCount > 0,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    header: LazyListScope.() -> Unit = {},
    footer: LazyListScope.() -> Unit = {},
    onRefresh: (Boolean) -> Unit = { pagingItems.refresh() },
    emptyLayout: @Composable () -> Unit = { StateEmptyLayout(onRefresh = { onRefresh(true) }) },
    loadLayout: @Composable () -> Unit = { StateLoadingLayout() },
    errorLayout: @Composable (LoadState.Error) -> Unit = {
        StateErrorLayout(
            throwable = it.error,
            onRefresh = onRefresh
        )
    },
    refreshErrorBanner: @Composable (
        error: LoadState.Error,
        onRetry: () -> Unit,
        onDismiss: () -> Unit,
    ) -> Unit = { error, onRetry, onDismiss ->
        PagingRefreshErrorBanner(
            throwable = error.error,
            onRetry = onRetry,
            onDismiss = onDismiss,
        )
    },
    contentType: (index: Int) -> Any? = { null },
    itemContent: @Composable (LazyItemScope.(T, Int) -> Unit),
) {
    StateLazyLayoutImpl(
        columns = null,
        pagingItems = pagingItems,
        modifier = modifier,
        key = key,
        state = state,
        contentPadding = contentPadding,
        showContentLoadingWhenRefresh = showContentLoadingWhenRefresh,
        userScrollEnabled = userScrollEnabled,
        reverseLayout = reverseLayout,
        listVerticalArrangement = verticalArrangement,
        listHorizontalAlignment = horizontalAlignment,
        listHeader = header,
        listFooter = footer,
        onRefresh = onRefresh,
        emptyLayout = emptyLayout,
        loadLayout = loadLayout,
        errorLayout = errorLayout,
        refreshErrorBanner = refreshErrorBanner,
        contentType = contentType,
        itemContent = { data, index ->
            with(this as LazyItemScope) {
                itemContent(data, index)
            }
        }
    )
}

/**
 * A composable function that displays a vertically staggered grid using LazyStaggeredGrid with paging support.
 * It handles loading, error, and empty states, and provides customization options for layout and content.
 *
 * @param T The type of items in the paging data.
 * @param columns The number of columns in the grid.
 * @param pagingItems The LazyPagingItems object representing the paging data.
 * @param modifier Modifier to be applied to the layout.
 * @param key A function to generate a unique key for each item in the grid.
 * @param state The state of the LazyStaggeredGrid.
 * @param contentPadding Padding to be applied to the content of the grid.
 * @param showContentLoadingWhenPullRefresh If true, shows a loading indicator while refreshing the data.
 * @param reverseLayout If true, the items are laid out in reverse order.
 * @param verticalItemSpacing The vertical spacing between items in the grid.
 * @param horizontalArrangement The horizontal arrangement of items in the grid.
 * @param header A composable function to display a header in the grid.
 * @param onRefresh A function to be called when the user refreshes the data.
 * @param emptyLayout A composable function to display when the data is empty.
 * @param loadLayout A composable function to display while the data is loading.
 * @param errorLayout A composable function to display when there is an error loading the data.
 * @param itemContent A composable function to display each item in the grid.
 */
@Composable
fun <T : Any> StateLazyVerticalStaggeredGrid(
    columns: StaggeredGridCells,
    pagingItems: LazyPagingItems<T>,
    modifier: Modifier = Modifier,
    key: ((T, index: Int) -> Any)? = null,
    state: LazyStaggeredGridState = rememberScrollUpLazyStaggeredGridState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    showContentLoadingWhenPullRefresh: Boolean = false,
    reverseLayout: Boolean = false,
    userScrollEnabled: Boolean = pagingItems.itemCount > 0,
    verticalItemSpacing: Dp = 0.dp,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    header: LazyStaggeredGridScope.() -> Unit = {},
    footer: LazyStaggeredGridScope.() -> Unit = {},
    onRefresh: (Boolean) -> Unit = { pagingItems.refresh() },
    emptyLayout: @Composable () -> Unit = { StateEmptyLayout(onRefresh = { onRefresh(true) }) },
    loadLayout: @Composable () -> Unit = { StateLoadingLayout() },
    errorLayout: @Composable (LoadState.Error) -> Unit = {
        StateErrorLayout(
            throwable = it.error,
            onRefresh = onRefresh
        )
    },
    refreshErrorBanner: @Composable (
        error: LoadState.Error,
        onRetry: () -> Unit,
        onDismiss: () -> Unit,
    ) -> Unit = { error, onRetry, onDismiss ->
        PagingRefreshErrorBanner(
            throwable = error.error,
            onRetry = onRetry,
            onDismiss = onDismiss,
        )
    },
    contentType: (index: Int) -> Any? = { null },
    itemContent: @Composable (LazyStaggeredGridItemScope.(T, Int) -> Unit),
) {
    StateLazyLayoutImpl(
        columns = columns,
        pagingItems = pagingItems,
        modifier = modifier,
        key = key,
        state = state,
        contentPadding = contentPadding,
        showContentLoadingWhenRefresh = showContentLoadingWhenPullRefresh,
        userScrollEnabled = userScrollEnabled,
        reverseLayout = reverseLayout,
        gridVerticalItemSpacing = verticalItemSpacing,
        gridHorizontalArrangement = horizontalArrangement,
        gridHeader = header,
        gridFooter = footer,
        onRefresh = onRefresh,
        emptyLayout = emptyLayout,
        loadLayout = loadLayout,
        errorLayout = errorLayout,
        refreshErrorBanner = refreshErrorBanner,
        contentType = contentType,
        itemContent = { data, index ->
            with(this as LazyStaggeredGridItemScope) {
                itemContent(data, index)
            }
        }
    )
}

/**
 * A composable function that displays a lazy layout (either LazyColumn or LazyVerticalStaggeredGrid)
 * based on the provided parameters. It handles loading states, empty states, and errors,
 * as well as provides pull-to-refresh functionality.
 *
 * @param T The type of items in the PagingData.
 * @param columns The number of columns for a StaggeredGrid layout. If null, a LazyColumn is used.
 * @param pagingItems The LazyPagingItems object containing the data to display.
 * @param modifier The modifier to apply to the layout.
 * @param key A function to generate a key for each item in the list.
 * @param state The ScrollableState object for the layout (either LazyListState or LazyStaggeredGridState).
 * @param contentPadding The padding values for the layout content.
 * @param showContentLoadingWhenRefresh Whether to show the loading layout when refreshing and there's cached data.
 * @param onRefresh A function to execute when the user performs a pull-to-refresh gesture.
 * @param emptyLayout A composable function to display when the data is empty.
 * @param loadLayout A composable function to display while the data is loading.
 * @param errorLayout A composable function to display when there's an error loading the data.
 * @param reverseLayout Whether the layout should be reversed.
 * @param listHeader A composable function to display as the header for a LazyColumn.
 * @param listVerticalArrangement The vertical arrangement of items in a LazyColumn.
 * @param listHorizontalAlignment The horizontal alignment of items in a LazyColumn.
 * @param gridHeader A composable function to display as the header for a LazyVerticalStaggeredGrid.
 * @param gridVerticalItemSpacing The vertical spacing between items in a LazyVerticalStaggeredGrid.
 * @param gridHorizontalArrangement The horizontal arrangement of items in a LazyVerticalStaggeredGrid.
 * @param itemContent A composable function to display each item in the list.
 */
@Composable
private fun <T : Any> StateLazyLayoutImpl(
    columns: StaggeredGridCells?,
    pagingItems: LazyPagingItems<T>,
    modifier: Modifier = Modifier,
    key: ((T, index: Int) -> Any)? = null,
    state: ScrollableState,
    contentPadding: PaddingValues,
    showContentLoadingWhenRefresh: Boolean,
    onRefresh: (Boolean) -> Unit,
    emptyLayout: @Composable () -> Unit,
    loadLayout: @Composable () -> Unit,
    errorLayout: @Composable (LoadState.Error) -> Unit,
    refreshErrorBanner: @Composable (
        error: LoadState.Error,
        onRetry: () -> Unit,
        onDismiss: () -> Unit,
    ) -> Unit,
    reverseLayout: Boolean,
    userScrollEnabled: Boolean,
    listHeader: LazyListScope.() -> Unit = {},
    listFooter: LazyListScope.() -> Unit = {},
    listVerticalArrangement: Arrangement.Vertical = Arrangement.Top,
    listHorizontalAlignment: Alignment.Horizontal = Alignment.Start,
    gridHeader: LazyStaggeredGridScope.() -> Unit = {},
    gridFooter: LazyStaggeredGridScope.() -> Unit = {},
    gridVerticalItemSpacing: Dp = 0.dp,
    gridHorizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    contentType: (index: Int) -> Any? = { null },
    itemContent: @Composable (Any.(T, Int) -> Unit),
) {
    var refreshing by rememberSaveable { mutableStateOf(false) }
    var dismissedRefreshError by remember { mutableStateOf<LoadState.Error?>(null) }
    val refreshPullState = rememberPullToRefreshState()

    val lazyRefreshState = pagingItems.loadState.refresh

    LaunchedEffect(lazyRefreshState) {
        refreshing = resolvePagingRefreshingState(
            refreshState = lazyRefreshState,
            itemCount = pagingItems.itemCount,
            currentRefreshing = refreshing,
        )
        dismissedRefreshError = resolveDismissedRefreshError(
            refreshState = lazyRefreshState,
            dismissedError = dismissedRefreshError,
        )
    }

    val visibleRefreshError = resolveVisibleRefreshError(
        refreshState = lazyRefreshState,
        itemCount = pagingItems.itemCount,
        dismissedError = dismissedRefreshError,
    )

    val triggerPullRefresh = {
        dismissedRefreshError = null
        refreshing = true
        onRefresh(false)
    }

    BgmRefreshBox(
        modifier = modifier,
        isRefreshing = refreshing,
        isRefreshEnabled = LocalCollapsingPullRefresh.current,
        state = refreshPullState,
        indicator = {
            Indicator(
                modifier = Modifier.align(Alignment.TopCenter),
                isRefreshing = refreshing,
                state = refreshPullState,
                color = MaterialTheme.colorScheme.primary
            )
        },
        onRefresh = triggerPullRefresh
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val loadingFooter = remember {
                @Composable {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        BgmProgressIndicator(
                            modifier = Modifier
                                .padding(16.dp)
                                .size(32.dp)
                        )
                    }
                }
            }

            val resolvedKey: ((Int) -> Any)? = remember(key, pagingItems) {
                if (key == null) null else {
                    { index ->
                        pagingItems.peek(index)?.let { item -> key(item, index) } ?: index
                    }
                }
            }

            if (columns == null) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    state = state as LazyListState,
                    contentPadding = contentPadding,
                    reverseLayout = reverseLayout,
                    userScrollEnabled = userScrollEnabled,
                    verticalArrangement = listVerticalArrangement,
                    horizontalAlignment = listHorizontalAlignment,
                ) {
                    listHeader()

                    if (visibleRefreshError != null) {
                        item(
                            key = REFRESH_ERROR_BANNER,
                            contentType = REFRESH_ERROR_BANNER,
                        ) {
                            refreshErrorBanner(
                                visibleRefreshError,
                                triggerPullRefresh,
                                { dismissedRefreshError = visibleRefreshError },
                            )
                        }
                    }

                    items(
                        count = pagingItems.itemCount,
                        key = resolvedKey,
                        contentType = contentType
                    ) { index ->
                        pagingItems[index]?.let { item ->
                            itemContent(item, index)
                        }
                    }

                    listFooter()

                    listStateLayout(
                        pagingItems = pagingItems,
                        refreshing = refreshing,
                        showContentLoadingWhenRefresh = showContentLoadingWhenRefresh,
                        emptyLayout = emptyLayout,
                        loadLayout = loadLayout,
                        errorLayout = errorLayout,
                        loadingFooter = loadingFooter
                    )
                }
            } else {
                LazyVerticalStaggeredGrid(
                    modifier = Modifier.fillMaxSize(),
                    columns = columns,
                    state = state as LazyStaggeredGridState,
                    contentPadding = contentPadding,
                    userScrollEnabled = userScrollEnabled,
                    reverseLayout = reverseLayout,
                    horizontalArrangement = gridHorizontalArrangement,
                    verticalItemSpacing = gridVerticalItemSpacing,
                ) {
                    gridHeader()

                    if (visibleRefreshError != null) {
                        item(
                            key = REFRESH_ERROR_BANNER,
                            contentType = REFRESH_ERROR_BANNER,
                            span = StaggeredGridItemSpan.FullLine,
                        ) {
                            refreshErrorBanner(
                                visibleRefreshError,
                                triggerPullRefresh,
                                { dismissedRefreshError = visibleRefreshError },
                            )
                        }
                    }

                    items(
                        count = pagingItems.itemCount,
                        key = resolvedKey,
                        contentType = contentType
                    ) { index ->
                        pagingItems[index]?.let { item ->
                            itemContent(item, index)
                        }
                    }

                    gridFooter()

                    gridStateLayout(
                        pagingItems = pagingItems,
                        refreshing = refreshing,
                        showContentLoadingWhenRefresh = showContentLoadingWhenRefresh,
                        emptyLayout = emptyLayout,
                        loadLayout = loadLayout,
                        errorLayout = errorLayout,
                        loadingFooter = loadingFooter
                    )
                }
            }
        }
    }
}

private fun <T : Any> LazyStaggeredGridScope.gridStateLayout(
    pagingItems: LazyPagingItems<T>,
    refreshing: Boolean,
    showContentLoadingWhenRefresh: Boolean,
    emptyLayout: @Composable () -> Unit,
    loadLayout: @Composable () -> Unit,
    errorLayout: @Composable (LoadState.Error) -> Unit,
    loadingFooter: @Composable () -> Unit = {},
) {
    val lazyRefreshState = pagingItems.loadState.refresh
    val lazyAppendState = pagingItems.loadState.append

    when {
        // Show loading view only when refreshing and no cached data
        lazyRefreshState is LoadState.Loading && !refreshing -> if (showContentLoadingWhenRefresh || pagingItems.itemCount == 0) {
            item(
                key = REFRESH_LOADING,
                contentType = REFRESH_LOADING,
                span = StaggeredGridItemSpan.FullLine,
                content = { loadLayout() }
            )
        }
        // Refresh failed
        lazyRefreshState is LoadState.Error && pagingItems.itemCount == 0 -> item(
            key = REFRESH_ERROR,
            contentType = REFRESH_ERROR,
            span = StaggeredGridItemSpan.FullLine,
            content = { errorLayout(lazyRefreshState) }
        )
        // Not loading and data count is 0
        lazyRefreshState is LoadState.NotLoading && pagingItems.itemCount == 0 -> item(
            key = REFRESH_EMPTY,
            contentType = REFRESH_EMPTY,
            span = StaggeredGridItemSpan.FullLine,
            content = { emptyLayout() }
        )
    }

    when (lazyAppendState) {
        // Loading more
        is LoadState.Loading -> item(
            key = LOAD_MORE,
            contentType = LOAD_MORE,
            span = StaggeredGridItemSpan.FullLine,
            content = { loadingFooter() }
        )
        // Load more failed
        is LoadState.Error -> item(
            key = LOAD_MORE,
            contentType = LOAD_MORE,
            span = StaggeredGridItemSpan.FullLine,
            content = {
                PagingAppendErrorLayout(
                    throwable = lazyAppendState.error,
                    onRetry = { pagingItems.retry() },
                )
            }
        )

        else -> Unit
    }
}


private fun <T : Any> LazyListScope.listStateLayout(
    pagingItems: LazyPagingItems<T>,
    refreshing: Boolean,
    showContentLoadingWhenRefresh: Boolean,
    emptyLayout: @Composable () -> Unit,
    loadLayout: @Composable () -> Unit,
    errorLayout: @Composable (LoadState.Error) -> Unit,
    loadingFooter: @Composable () -> Unit = {},
) {
    val lazyRefreshState = pagingItems.loadState.refresh
    val lazyAppendState = pagingItems.loadState.append

    // Show loading view only when refreshing and no cached data
    when (lazyRefreshState) {
        is LoadState.Loading if !refreshing -> {
            if (showContentLoadingWhenRefresh || pagingItems.itemCount == 0) {
                item(
                    key = REFRESH_LOADING,
                    contentType = REFRESH_LOADING,
                    content = {
                        loadLayout()
                    }
                )
            }
        }
        // Refresh failed
        is LoadState.Error if pagingItems.itemCount == 0 -> item(
            key = REFRESH_ERROR,
            contentType = REFRESH_ERROR,
            content = { errorLayout(lazyRefreshState) }
        )
        // Not loading and data count is 0
        is LoadState.NotLoading if pagingItems.itemCount == 0 -> item(
            key = REFRESH_EMPTY,
            contentType = REFRESH_EMPTY,
            content = { emptyLayout() }
        )

        else -> Unit
    }

    when (lazyAppendState) {
        // Loading more
        is LoadState.Loading -> item(
            key = LOAD_MORE,
            contentType = LOAD_MORE,
            content = { loadingFooter() }
        )

        // Load more failed
        is LoadState.Error -> item(
            key = LOAD_MORE,
            contentType = LOAD_MORE,
            content = {
                PagingAppendErrorLayout(
                    throwable = lazyAppendState.error,
                    onRetry = { pagingItems.retry() },
                )
            }
        )

        // No More
        is LoadState.NotLoading if lazyAppendState.endOfPaginationReached && pagingItems.itemCount != 0 -> item(
            key = LOAD_MORE,
            contentType = LOAD_MORE,
            content = {
                Text(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 24.dp),
                    text = stringResource(Res.string.global_no_more),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        )

        else -> Unit
    }
}


inline fun LazyListScope.itemKey(
    unique: String,
    visible: Boolean = true,
    crossinline content: @Composable LazyItemScope.() -> Unit,
) {
    if (visible) item(key = unique, contentType = unique) {
        content()
    }
}
