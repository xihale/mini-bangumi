package top.xihale.bangumi.mini.shared.ui.component.popup

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * [PopupLoadingScreen] 150ms 显示延迟防抖与取消逻辑单元测试。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PopupLoadingScreenTest {

    @Test
    fun showDelaysVisibilityUntilDebounceElapsed() = runTest {
        var visible = false
        val emissions = mutableListOf<Boolean>()

        val job = launch {
            syncPopupLoadingVisibility(show = true) { target ->
                visible = target
                emissions.add(target)
            }
        }

        advanceTimeBy(POPUP_LOADING_SHOW_DELAY_MS - 1)
        runCurrent()
        assertFalse(visible)
        assertTrue(emissions.isEmpty())

        advanceTimeBy(1)
        runCurrent()
        assertTrue(visible)
        assertEquals(listOf(true), emissions)
        job.cancel()
    }

    @Test
    fun cancelBeforeDelayPreventsDialogFromEverShowing() = runTest {
        var visible = false
        val emissions = mutableListOf<Boolean>()

        val showJob = launch {
            syncPopupLoadingVisibility(show = true) { target ->
                visible = target
                emissions.add(target)
            }
        }

        // 在 150ms 阈值前取消（模拟快速 show -> dismiss）
        advanceTimeBy(100L)
        runCurrent()
        showJob.cancel()

        syncPopupLoadingVisibility(show = false) { target ->
            visible = target
            emissions.add(target)
        }

        advanceTimeBy(200L)
        runCurrent()
        assertFalse(visible)
        assertEquals(listOf(false), emissions)
    }

    @Test
    fun dismissImmediatelyClearsVisibilityAfterShown() = runTest {
        var visible = false

        val showJob = launch {
            syncPopupLoadingVisibility(show = true) { target ->
                visible = target
            }
        }

        advanceTimeBy(POPUP_LOADING_SHOW_DELAY_MS)
        runCurrent()
        assertTrue(visible)
        showJob.cancel()

        syncPopupLoadingVisibility(show = false) { target ->
            visible = target
        }
        assertFalse(visible)
    }
}
