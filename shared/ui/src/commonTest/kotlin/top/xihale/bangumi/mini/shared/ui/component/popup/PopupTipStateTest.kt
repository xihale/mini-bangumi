package top.xihale.bangumi.mini.shared.ui.component.popup

import androidx.compose.material3.SnackbarHostState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertSame

/**
 * [PopupTipState] 短时间窗口重复消息去重行为单元测试。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PopupTipStateTest {

    @Test
    fun showToastSuppressesIdenticalMessageWithinDedupWindow() = runTest {
        var now = 10_000L
        val hostState = SnackbarHostState()
        val tipScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        try {
            val tipState = PopupTipState(
                scope = tipScope,
                state = hostState,
                clock = { now },
                dedupWindowMillis = 1500L,
            )

            tipState.showToast("网络请求失败")
            advanceUntilIdle()
            val firstSnackbar = hostState.currentSnackbarData
            assertEquals("网络请求失败", firstSnackbar?.visuals?.message)

            now += 500L
            tipState.showToast("网络请求失败")
            advanceUntilIdle()

            // 相同消息在窗口内被忽略，不会销毁并重绘当前 Snackbar
            assertSame(firstSnackbar, hostState.currentSnackbarData)
        } finally {
            tipScope.cancel()
        }
    }

    @Test
    fun showToastDisplaysDistinctMessageAndRepeatsAfterWindowExpires() = runTest {
        var now = 10_000L
        val hostState = SnackbarHostState()
        val tipScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        try {
            val tipState = PopupTipState(
                scope = tipScope,
                state = hostState,
                clock = { now },
                dedupWindowMillis = 1500L,
            )

            tipState.showToast("错误 A")
            advanceUntilIdle()
            val firstSnackbar = hostState.currentSnackbarData
            assertEquals("错误 A", firstSnackbar?.visuals?.message)

            now += 200L
            tipState.showToast("错误 B")
            advanceUntilIdle()
            val secondSnackbar = hostState.currentSnackbarData
            assertEquals("错误 B", secondSnackbar?.visuals?.message)
            assertNotSame(firstSnackbar, secondSnackbar)

            now += 1500L
            tipState.showToast("错误 B")
            advanceUntilIdle()
            val thirdSnackbar = hostState.currentSnackbarData
            assertEquals("错误 B", thirdSnackbar?.visuals?.message)
            assertNotSame(secondSnackbar, thirdSnackbar)
        } finally {
            tipScope.cancel()
        }
    }

    @Test
    fun dismissResetsDedupStateSoIdenticalMessageCanShowAgain() = runTest {
        var now = 10_000L
        val hostState = SnackbarHostState()
        val tipScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        try {
            val tipState = PopupTipState(
                scope = tipScope,
                state = hostState,
                clock = { now },
                dedupWindowMillis = 1500L,
            )

            tipState.showToast("保存失败")
            advanceUntilIdle()
            val firstSnackbar = hostState.currentSnackbarData
            assertEquals("保存失败", firstSnackbar?.visuals?.message)

            tipState.dismiss()
            advanceUntilIdle()

            now += 100L
            tipState.showToast("保存失败")
            advanceUntilIdle()
            val secondSnackbar = hostState.currentSnackbarData
            assertEquals("保存失败", secondSnackbar?.visuals?.message)
            assertNotSame(firstSnackbar, secondSnackbar)
        } finally {
            tipScope.cancel()
        }
    }
}
