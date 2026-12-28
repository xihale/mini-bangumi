package top.xihale.bangumi.mini.shared.ui.component.layout.state

import androidx.paging.LoadState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class PagingRefreshErrorStateTest {

    @Test
    fun resolvePagingRefreshingStateMatchesLoadingErrorAndNotLoading() {
        assertTrue(
            resolvePagingRefreshingState(
                refreshState = LoadState.Loading,
                itemCount = 5,
                currentRefreshing = false,
            )
        )
        assertFalse(
            resolvePagingRefreshingState(
                refreshState = LoadState.Loading,
                itemCount = 0,
                currentRefreshing = false,
            )
        )
        assertTrue(
            resolvePagingRefreshingState(
                refreshState = LoadState.Loading,
                itemCount = 0,
                currentRefreshing = true,
            )
        )
        assertFalse(
            resolvePagingRefreshingState(
                refreshState = LoadState.Error(IllegalStateException("network")),
                itemCount = 5,
                currentRefreshing = true,
            )
        )
        assertFalse(
            resolvePagingRefreshingState(
                refreshState = LoadState.NotLoading(endOfPaginationReached = false),
                itemCount = 5,
                currentRefreshing = true,
            )
        )
    }

    @Test
    fun resolveVisibleRefreshErrorHidesBannerOnEmptyList() {
        val error = LoadState.Error(RuntimeException("timeout"))
        assertNull(
            resolveVisibleRefreshError(
                refreshState = error,
                itemCount = 0,
                dismissedError = null,
            )
        )
    }

    @Test
    fun resolveVisibleRefreshErrorShowsBannerOnPopulatedListAndTracksDismissalPerInstance() {
        val firstError = LoadState.Error(RuntimeException("first failure"))
        val secondError = LoadState.Error(RuntimeException("second failure"))

        assertSame(
            firstError,
            resolveVisibleRefreshError(
                refreshState = firstError,
                itemCount = 10,
                dismissedError = null,
            )
        )

        // Dismissing hides the current error instance.
        assertNull(
            resolveVisibleRefreshError(
                refreshState = firstError,
                itemCount = 10,
                dismissedError = firstError,
            )
        )

        // A new error instance is displayed even if an earlier one was dismissed.
        assertSame(
            secondError,
            resolveVisibleRefreshError(
                refreshState = secondError,
                itemCount = 10,
                dismissedError = firstError,
            )
        )
    }

    @Test
    fun resolveDismissedRefreshErrorResetsWhenLeavingErrorState() {
        val sharedException = IllegalStateException("offline")
        val firstError = LoadState.Error(sharedException)

        assertSame(
            firstError,
            resolveDismissedRefreshError(
                refreshState = firstError,
                dismissedError = firstError,
            )
        )

        // Transitioning to Loading clears dismissal so a later failure shows the banner again.
        val afterLoading = resolveDismissedRefreshError(
            refreshState = LoadState.Loading,
            dismissedError = firstError,
        )
        assertNull(afterLoading)

        val afterNotLoading = resolveDismissedRefreshError(
            refreshState = LoadState.NotLoading(endOfPaginationReached = false),
            dismissedError = firstError,
        )
        assertNull(afterNotLoading)

        val retryError = LoadState.Error(sharedException)
        assertEquals(
            retryError,
            resolveVisibleRefreshError(
                refreshState = retryError,
                itemCount = 3,
                dismissedError = afterLoading,
            )
        )
    }
}
