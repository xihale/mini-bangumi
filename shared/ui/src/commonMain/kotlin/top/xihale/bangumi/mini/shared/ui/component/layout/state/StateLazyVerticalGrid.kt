package top.xihale.bangumi.mini.shared.ui.component.layout.state

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyGridState

@Composable
fun <T : Any> StateLazyVerticalGrid(
    columns: GridCells,
    pagingItems: LazyPagingItems<T>,
    modifier: Modifier = Modifier,
    key: ((T, index: Int) -> Any)? = null,
    state: LazyGridState = rememberScrollUpLazyGridState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    showContentLoadingWhenPullRefresh: Boolean = false,
    reverseLayout: Boolean = false,
    userScrollEnabled: Boolean = DEFAULT_PAGING_USER_SCROLL_ENABLED,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    header: LazyGridScope.() -> Unit = {},
    footer: LazyGridScope.() -> Unit = {},
    onRefresh: (Boolean) -> Unit = { pagingItems.refresh() },
    emptySpec: ZenEmptySpec? = null,
    emptyLayout: @Composable () -> Unit = {
        StateEmptyLayout(
            onRefresh = { onRefresh(true) },
            emptySpec = emptySpec,
        )
    },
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
    itemContent: @Composable (LazyGridItemScope.(T, Int) -> Unit),
) {
    StatePagingContainer(
        pagingItems = pagingItems,
        modifier = modifier,
        key = key,
        onRefresh = onRefresh,
    ) { refreshing, visibleRefreshError, displayedRefreshError, bannerTransitionState, onRetryRefresh, onDismissRefreshError, loadingFooter, resolvedKey ->
        LazyVerticalGrid(
            modifier = Modifier.fillMaxSize(),
            columns = columns,
            state = state,
            userScrollEnabled = userScrollEnabled,
            contentPadding = contentPadding,
            reverseLayout = reverseLayout,
            verticalArrangement = verticalArrangement,
            horizontalArrangement = horizontalArrangement,
        ) {
            header()

            emitRefreshErrorBanner(
                visibleRefreshError = visibleRefreshError,
                displayedRefreshError = displayedRefreshError,
                bannerTransitionState = bannerTransitionState,
                onRetry = onRetryRefresh,
                onDismiss = onDismissRefreshError,
                refreshErrorBanner = refreshErrorBanner,
                addItem = { itemKey, itemContentType, content ->
                    item(
                        key = itemKey,
                        contentType = itemContentType,
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().animateItem()) {
                            content()
                        }
                    }
                },
            )

            items(
                count = pagingItems.itemCount,
                key = resolvedKey,
                contentType = contentType,
            ) { index ->
                pagingItems[index]?.let { item ->
                    itemContent(item, index)
                }
            }

            footer()

            emitPagingLoadStateItems(
                refreshState = pagingItems.loadState.refresh,
                appendState = pagingItems.loadState.append,
                itemCount = pagingItems.itemCount,
                refreshing = refreshing,
                showContentLoadingWhenRefresh = showContentLoadingWhenPullRefresh,
                showNoMoreFooter = false,
                onRetryAppend = { pagingItems.retry() },
                emptyLayout = emptyLayout,
                loadLayout = loadLayout,
                errorLayout = errorLayout,
                loadingFooter = loadingFooter,
                addItem = { itemKey, itemContentType, content ->
                    item(
                        key = itemKey,
                        contentType = itemContentType,
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().animateItem()) {
                            content()
                        }
                    }
                },
            )
        }
    }
}
