package top.xihale.bangumi.mini.shared.ui.component.layout.state

import androidx.compose.animation.core.MutableTransitionState
import androidx.paging.LoadState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PagingLoadStateEmitterTest {

    private data class EmittedItem(
        val key: String,
        val contentType: String,
    )

    private fun collectLoadStateItems(
        refreshState: LoadState = LoadState.NotLoading(endOfPaginationReached = false),
        appendState: LoadState = LoadState.NotLoading(endOfPaginationReached = false),
        itemCount: Int = 0,
        refreshing: Boolean = false,
        showContentLoadingWhenRefresh: Boolean = false,
        showNoMoreFooter: Boolean = false,
    ): List<EmittedItem> {
        val emitted = mutableListOf<EmittedItem>()
        emitPagingLoadStateItems(
            refreshState = refreshState,
            appendState = appendState,
            itemCount = itemCount,
            refreshing = refreshing,
            showContentLoadingWhenRefresh = showContentLoadingWhenRefresh,
            showNoMoreFooter = showNoMoreFooter,
            onRetryAppend = {},
            emptyLayout = {},
            loadLayout = {},
            errorLayout = {},
            loadingFooter = {},
            addItem = { key, contentType, _ ->
                emitted.add(EmittedItem(key = key, contentType = contentType))
            },
        )
        return emitted
    }

    @Test
    fun emitRefreshErrorBannerRespectsVisibility() {
        val hiddenItems = mutableListOf<EmittedItem>()
        emitRefreshErrorBanner(
            visibleRefreshError = null,
            onRetry = {},
            onDismiss = {},
            refreshErrorBanner = { _, _, _ -> },
            addItem = { key, contentType, _ ->
                hiddenItems.add(EmittedItem(key = key, contentType = contentType))
            },
        )
        assertEquals(emptyList(), hiddenItems)

        val shownItems = mutableListOf<EmittedItem>()
        emitRefreshErrorBanner(
            visibleRefreshError = LoadState.Error(IllegalStateException("refresh failed")),
            onRetry = {},
            onDismiss = {},
            refreshErrorBanner = { _, _, _ -> },
            addItem = { key, contentType, _ ->
                shownItems.add(EmittedItem(key = key, contentType = contentType))
            },
        )
        assertEquals(
            listOf(EmittedItem(key = REFRESH_ERROR_BANNER, contentType = REFRESH_ERROR_BANNER)),
            shownItems,
        )
    }

    @Test
    fun emitRefreshErrorBannerKeepsSlotMountedWhileExitingAndUnmountsWhenIdleHidden() {
        val error = LoadState.Error(IllegalStateException("refresh failed"))
        val exitingState = MutableTransitionState(true).apply {
            targetState = false
        }

        assertTrue(
            shouldEmitRefreshErrorBannerSlot(
                visibleRefreshError = null,
                displayedRefreshError = error,
                isBannerVisibleOrAnimating = true,
            ),
        )
        assertFalse(
            shouldEmitRefreshErrorBannerSlot(
                visibleRefreshError = null,
                displayedRefreshError = error,
                isBannerVisibleOrAnimating = false,
            ),
        )

        // While exit animation is running, banner slot stays mounted with retained error payload.
        val exitingItems = mutableListOf<EmittedItem>()
        emitRefreshErrorBanner(
            visibleRefreshError = null,
            displayedRefreshError = error,
            bannerTransitionState = exitingState,
            onRetry = {},
            onDismiss = {},
            refreshErrorBanner = { _, _, _ -> },
            addItem = { key, contentType, _ ->
                exitingItems.add(EmittedItem(key = key, contentType = contentType))
            },
        )
        assertEquals(
            listOf(EmittedItem(key = REFRESH_ERROR_BANNER, contentType = REFRESH_ERROR_BANNER)),
            exitingItems,
        )

        // Once transition settles to idle & hidden, banner slot unmounts cleanly.
        val hiddenIdleState = MutableTransitionState(false)
        val idleHiddenItems = mutableListOf<EmittedItem>()
        emitRefreshErrorBanner(
            visibleRefreshError = null,
            displayedRefreshError = error,
            bannerTransitionState = hiddenIdleState,
            onRetry = {},
            onDismiss = {},
            refreshErrorBanner = { _, _, _ -> },
            addItem = { key, contentType, _ ->
                idleHiddenItems.add(EmittedItem(key = key, contentType = contentType))
            },
        )
        assertEquals(emptyList(), idleHiddenItems)
    }

    @Test
    fun emitPagingLoadStateItemsEmitsRefreshLoadingBasedOnRefreshingAndItemCount() {
        // Initial load with empty list emits REFRESH_LOADING.
        assertEquals(
            listOf(EmittedItem(key = REFRESH_LOADING, contentType = REFRESH_LOADING)),
            collectLoadStateItems(
                refreshState = LoadState.Loading,
                itemCount = 0,
                refreshing = false,
                showContentLoadingWhenRefresh = false,
            ),
        )

        // Populated list hides content loading when showContentLoadingWhenRefresh is false.
        assertEquals(
            emptyList(),
            collectLoadStateItems(
                refreshState = LoadState.Loading,
                itemCount = 5,
                refreshing = false,
                showContentLoadingWhenRefresh = false,
            ),
        )

        // Populated list emits REFRESH_LOADING when showContentLoadingWhenRefresh is true.
        assertEquals(
            listOf(EmittedItem(key = REFRESH_LOADING, contentType = REFRESH_LOADING)),
            collectLoadStateItems(
                refreshState = LoadState.Loading,
                itemCount = 5,
                refreshing = false,
                showContentLoadingWhenRefresh = true,
            ),
        )

        // Pull-to-refresh indicator active suppresses content loading item.
        assertEquals(
            emptyList(),
            collectLoadStateItems(
                refreshState = LoadState.Loading,
                itemCount = 0,
                refreshing = true,
                showContentLoadingWhenRefresh = true,
            ),
        )
    }

    @Test
    fun emitPagingLoadStateItemsEmitsRefreshErrorOnlyWhenEmpty() {
        val error = LoadState.Error(RuntimeException("network"))
        assertEquals(
            listOf(EmittedItem(key = REFRESH_ERROR, contentType = REFRESH_ERROR)),
            collectLoadStateItems(
                refreshState = error,
                itemCount = 0,
            ),
        )
        assertEquals(
            emptyList(),
            collectLoadStateItems(
                refreshState = error,
                itemCount = 3,
            ),
        )
    }

    @Test
    fun emitPagingLoadStateItemsEmitsRefreshEmptyOnlyWhenEmpty() {
        assertEquals(
            listOf(EmittedItem(key = REFRESH_EMPTY, contentType = REFRESH_EMPTY)),
            collectLoadStateItems(
                refreshState = LoadState.NotLoading(endOfPaginationReached = false),
                itemCount = 0,
            ),
        )
        assertEquals(
            emptyList(),
            collectLoadStateItems(
                refreshState = LoadState.NotLoading(endOfPaginationReached = false),
                itemCount = 4,
            ),
        )
    }

    @Test
    fun emitPagingLoadStateItemsEmitsAppendLoadingAndAppendError() {
        assertEquals(
            listOf(EmittedItem(key = LOAD_MORE, contentType = LOAD_MORE)),
            collectLoadStateItems(
                appendState = LoadState.Loading,
                itemCount = 10,
            ),
        )
        assertEquals(
            listOf(EmittedItem(key = LOAD_MORE, contentType = LOAD_MORE)),
            collectLoadStateItems(
                appendState = LoadState.Error(IllegalStateException("append failed")),
                itemCount = 10,
            ),
        )
    }

    @Test
    fun emitPagingLoadStateItemsRespectsShowNoMoreFooterFlag() {
        val endReached = LoadState.NotLoading(endOfPaginationReached = true)
        val notEndReached = LoadState.NotLoading(endOfPaginationReached = false)

        // Emits LOAD_MORE when showNoMoreFooter is true, endOfPaginationReached is true, and itemCount > 0.
        assertEquals(
            listOf(EmittedItem(key = LOAD_MORE, contentType = LOAD_MORE)),
            collectLoadStateItems(
                appendState = endReached,
                itemCount = 6,
                showNoMoreFooter = true,
            ),
        )

        // Suppresses LOAD_MORE when showNoMoreFooter is false (grid layouts).
        assertEquals(
            emptyList(),
            collectLoadStateItems(
                appendState = endReached,
                itemCount = 6,
                showNoMoreFooter = false,
            ),
        )

        // Suppresses LOAD_MORE when pagination has not reached the end.
        assertEquals(
            emptyList(),
            collectLoadStateItems(
                appendState = notEndReached,
                itemCount = 6,
                showNoMoreFooter = true,
            ),
        )

        // Suppresses LOAD_MORE when itemCount is 0 (only emits REFRESH_EMPTY).
        assertEquals(
            listOf(EmittedItem(key = REFRESH_EMPTY, contentType = REFRESH_EMPTY)),
            collectLoadStateItems(
                refreshState = notEndReached,
                appendState = endReached,
                itemCount = 0,
                showNoMoreFooter = true,
            ),
        )
    }
}
