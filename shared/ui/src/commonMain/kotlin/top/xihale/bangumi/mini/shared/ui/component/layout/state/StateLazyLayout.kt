@file:OptIn(ExperimentalFoundationApi::class)

package top.xihale.bangumi.mini.shared.ui.component.layout.state

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.ExperimentalFoundationApi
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

internal const val DEFAULT_PAGING_USER_SCROLL_ENABLED = true

internal const val LOAD_MORE = "LOAD_MORE"
internal const val REFRESH_LOADING = "REFRESH_LOADING"
internal const val REFRESH_EMPTY = "REFRESH_EMPTY"
internal const val REFRESH_ERROR = "REFRESH_ERROR"
internal const val REFRESH_ERROR_BANNER = "REFRESH_ERROR_BANNER"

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
    userScrollEnabled: Boolean = DEFAULT_PAGING_USER_SCROLL_ENABLED,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    header: LazyListScope.() -> Unit = {},
    footer: LazyListScope.() -> Unit = {},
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
    itemContent: @Composable (LazyItemScope.(T, Int) -> Unit),
) {
    StatePagingContainer(
        pagingItems = pagingItems,
        modifier = modifier,
        key = key,
        onRefresh = onRefresh,
    ) { refreshing, visibleRefreshError, displayedRefreshError, bannerTransitionState, onRetryRefresh, onDismissRefreshError, loadingFooter, resolvedKey ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = state,
            contentPadding = contentPadding,
            reverseLayout = reverseLayout,
            userScrollEnabled = userScrollEnabled,
            verticalArrangement = verticalArrangement,
            horizontalAlignment = horizontalAlignment,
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
                    item(key = itemKey, contentType = itemContentType) {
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
                showContentLoadingWhenRefresh = showContentLoadingWhenRefresh,
                showNoMoreFooter = true,
                onRetryAppend = { pagingItems.retry() },
                emptyLayout = emptyLayout,
                loadLayout = loadLayout,
                errorLayout = errorLayout,
                loadingFooter = loadingFooter,
                addItem = { itemKey, itemContentType, content ->
                    item(key = itemKey, contentType = itemContentType) {
                        Box(modifier = Modifier.fillMaxWidth().animateItem()) {
                            content()
                        }
                    }
                },
            )
        }
    }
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
    userScrollEnabled: Boolean = DEFAULT_PAGING_USER_SCROLL_ENABLED,
    verticalItemSpacing: Dp = 0.dp,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    header: LazyStaggeredGridScope.() -> Unit = {},
    footer: LazyStaggeredGridScope.() -> Unit = {},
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
    itemContent: @Composable (LazyStaggeredGridItemScope.(T, Int) -> Unit),
) {
    StatePagingContainer(
        pagingItems = pagingItems,
        modifier = modifier,
        key = key,
        onRefresh = onRefresh,
    ) { refreshing, visibleRefreshError, displayedRefreshError, bannerTransitionState, onRetryRefresh, onDismissRefreshError, loadingFooter, resolvedKey ->
        LazyVerticalStaggeredGrid(
            modifier = Modifier.fillMaxSize(),
            columns = columns,
            state = state,
            contentPadding = contentPadding,
            userScrollEnabled = userScrollEnabled,
            reverseLayout = reverseLayout,
            horizontalArrangement = horizontalArrangement,
            verticalItemSpacing = verticalItemSpacing,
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
                        span = StaggeredGridItemSpan.FullLine,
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
                        span = StaggeredGridItemSpan.FullLine,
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

/**
 * 分页懒加载容器公共外层，统一管理下拉刷新状态、顶部错误横幅状态、默认加载更多指示器与条目键值解析。
 *
 * @param T 分页数据条目类型。
 * @param pagingItems 分页数据集合。
 * @param modifier 应用于外层刷新容器的修饰符。
 * @param key 为每个数据条目生成唯一键值的可选函数。
 * @param onRefresh 触发刷新时的回调，参数表示是否为用户主动展示空态重试。
 * @param content 接收解析后刷新状态与辅助回调的内部懒加载布局内容。
 */
@Composable
internal fun <T : Any> StatePagingContainer(
    pagingItems: LazyPagingItems<T>,
    modifier: Modifier = Modifier,
    key: ((T, index: Int) -> Any)? = null,
    onRefresh: (Boolean) -> Unit,
    content: @Composable (
        refreshing: Boolean,
        visibleRefreshError: LoadState.Error?,
        displayedRefreshError: LoadState.Error?,
        bannerTransitionState: MutableTransitionState<Boolean>,
        onRetryRefresh: () -> Unit,
        onDismissRefreshError: (LoadState.Error) -> Unit,
        loadingFooter: @Composable () -> Unit,
        resolvedKey: ((Int) -> Any)?,
    ) -> Unit,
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
    val bannerTransitionState = remember { MutableTransitionState(visibleRefreshError != null) }
    var displayedRefreshError by remember { mutableStateOf(visibleRefreshError) }

    bannerTransitionState.targetState = visibleRefreshError != null
    displayedRefreshError = resolveDisplayedRefreshError(
        visibleError = visibleRefreshError,
        previousDisplayedError = displayedRefreshError,
    )

    LaunchedEffect(visibleRefreshError, bannerTransitionState.isIdle, bannerTransitionState.currentState) {
        if (visibleRefreshError == null && bannerTransitionState.isIdle && !bannerTransitionState.currentState) {
            displayedRefreshError = null
        }
    }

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

            content(
                refreshing,
                visibleRefreshError,
                displayedRefreshError,
                bannerTransitionState,
                triggerPullRefresh,
                { error -> dismissedRefreshError = error },
                loadingFooter,
                resolvedKey,
            )
        }
    }
}

/**
 * 判断懒加载分页容器是否应继续挂载刷新错误横幅条目，确保退场折叠动画播放完毕后再移除条目，
 * 既避免退场被截断，也避免空态常驻 0dp 条目产生多余列表间距。
 *
 * @param visibleRefreshError 当前需要展示的刷新错误状态。
 * @param displayedRefreshError 退场期间保留的最后一次非空错误负载。
 * @param isBannerVisibleOrAnimating 横幅当前是否仍处于可见或动画进行中状态。
 */
internal fun shouldEmitRefreshErrorBannerSlot(
    visibleRefreshError: LoadState.Error?,
    displayedRefreshError: LoadState.Error?,
    isBannerVisibleOrAnimating: Boolean,
): Boolean {
    if (visibleRefreshError != null) return true
    return displayedRefreshError != null && isBannerVisibleOrAnimating
}

/**
 * 当存在可展示或正在执行退场折叠动画的顶部刷新错误时，向懒加载容器发射全宽错误横幅条目。
 *
 * @param visibleRefreshError 当前需要展示的刷新错误状态，为 `null` 且无退场动画时不发射条目。
 * @param onRetry 点击重试时触发的回调。
 * @param onDismiss 点击关闭横幅时触发的回调，参数为当前展示的错误实例。
 * @param refreshErrorBanner 刷新错误横幅的可组合内容构建器。
 * @param addItem 向对应懒加载作用域添加全宽条目的回调。
 * @param displayedRefreshError 退场动画期间保留的最后一次非空错误负载。
 * @param bannerTransitionState 控制横幅原位展开/折叠的过渡状态；为空时按直接可见性发射。
 */
internal fun emitRefreshErrorBanner(
    visibleRefreshError: LoadState.Error?,
    onRetry: () -> Unit,
    onDismiss: (LoadState.Error) -> Unit,
    refreshErrorBanner: @Composable (
        error: LoadState.Error,
        onRetry: () -> Unit,
        onDismiss: () -> Unit,
    ) -> Unit,
    addItem: (key: String, contentType: String, content: @Composable () -> Unit) -> Unit,
    displayedRefreshError: LoadState.Error? = visibleRefreshError,
    bannerTransitionState: MutableTransitionState<Boolean>? = null,
) {
    val isBannerVisibleOrAnimating = bannerTransitionState != null &&
        (bannerTransitionState.currentState || !bannerTransitionState.isIdle)
    val shouldEmit = shouldEmitRefreshErrorBannerSlot(
        visibleRefreshError = visibleRefreshError,
        displayedRefreshError = displayedRefreshError,
        isBannerVisibleOrAnimating = isBannerVisibleOrAnimating,
    )
    val effectiveError = resolveDisplayedRefreshError(
        visibleError = visibleRefreshError,
        previousDisplayedError = displayedRefreshError,
    )
    if (shouldEmit && effectiveError != null) {
        addItem(REFRESH_ERROR_BANNER, REFRESH_ERROR_BANNER) {
            if (bannerTransitionState != null) {
                AnimatedRefreshErrorBannerContent(
                    visibleState = bannerTransitionState,
                    displayedError = effectiveError,
                ) { error ->
                    refreshErrorBanner(
                        error,
                        onRetry,
                        { onDismiss(error) },
                    )
                }
            } else {
                refreshErrorBanner(
                    effectiveError,
                    onRetry,
                    { onDismiss(effectiveError) },
                )
            }
        }
    }
}

/**
 * 根据分页的刷新和追加 [LoadState]，向懒加载容器发射全宽状态条目。
 *
 * @param refreshState 当前分页刷新状态。
 * @param appendState 当前分页追加加载状态。
 * @param itemCount 当前已加载的列表条目数量。
 * @param refreshing 当前下拉刷新指示器是否处于刷新中。
 * @param showContentLoadingWhenRefresh 刷新且已有数据时是否仍展示内容加载视图。
 * @param showNoMoreFooter 到达分页末尾且有数据时是否展示“没有更多”底部提示。
 * @param onRetryAppend 追加加载失败点击重试时的回调。
 * @param emptyLayout 列表为空时的可组合布局。
 * @param loadLayout 列表加载中时的可组合布局。
 * @param errorLayout 刷新失败且无数据时的可组合布局。
 * @param loadingFooter 追加加载中时的底部加载视图。
 * @param addItem 向对应懒加载作用域添加全宽条目的回调。
 */
internal fun emitPagingLoadStateItems(
    refreshState: LoadState,
    appendState: LoadState,
    itemCount: Int,
    refreshing: Boolean,
    showContentLoadingWhenRefresh: Boolean,
    showNoMoreFooter: Boolean = false,
    onRetryAppend: () -> Unit,
    emptyLayout: @Composable () -> Unit,
    loadLayout: @Composable () -> Unit,
    errorLayout: @Composable (LoadState.Error) -> Unit,
    loadingFooter: @Composable () -> Unit = {},
    addItem: (key: String, contentType: String, content: @Composable () -> Unit) -> Unit,
) {
    when {
        // Show loading view only when refreshing and no cached data
        refreshState is LoadState.Loading && !refreshing -> if (showContentLoadingWhenRefresh || itemCount == 0) {
            addItem(REFRESH_LOADING, REFRESH_LOADING) {
                loadLayout()
            }
        }
        // Refresh failed
        refreshState is LoadState.Error && itemCount == 0 -> addItem(REFRESH_ERROR, REFRESH_ERROR) {
            errorLayout(refreshState)
        }
        // Not loading and data count is 0
        refreshState is LoadState.NotLoading && itemCount == 0 -> addItem(REFRESH_EMPTY, REFRESH_EMPTY) {
            emptyLayout()
        }
    }

    when (appendState) {
        // Loading more
        is LoadState.Loading -> addItem(LOAD_MORE, LOAD_MORE) {
            loadingFooter()
        }
        // Load more failed
        is LoadState.Error -> addItem(LOAD_MORE, LOAD_MORE) {
            PagingAppendErrorLayout(
                throwable = appendState.error,
                onRetry = onRetryAppend,
            )
        }
        // No More
        is LoadState.NotLoading -> if (showNoMoreFooter && appendState.endOfPaginationReached && itemCount != 0) {
            addItem(LOAD_MORE, LOAD_MORE) {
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
        }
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
