package top.xihale.bangumi.mini.shared.ui.component.popup

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.time.Clock

private const val DEFAULT_TOAST_DEDUP_WINDOW_MILLIS = 1500L

/**
 * 全局提示条（Snackbar）状态控制器，带短时间窗口重复消息去重保护。
 *
 * @param scope 用于触发提示条展示的协程作用域。
 * @param state Material 3 [SnackbarHostState] 实例。
 * @param clock 提供当前毫秒时间戳的时钟函数，便于单元测试注入可控时间源。
 * @param dedupWindowMillis 相同消息合并去重时间窗口（毫秒）。
 */
@Stable
class PopupTipState(
    private val scope: CoroutineScope,
    val state: SnackbarHostState,
    private val clock: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    private val dedupWindowMillis: Long = DEFAULT_TOAST_DEDUP_WINDOW_MILLIS,
) {
    private var lastToastMessage: String? = null
    private var lastToastActionLabel: String? = null
    private var lastToastTimestampMillis: Long = Long.MIN_VALUE

    /**
     * 立即关闭当前显示的提示条并重置去重记录。
     */
    fun dismiss() {
        lastToastMessage = null
        lastToastActionLabel = null
        lastToastTimestampMillis = Long.MIN_VALUE
        state.currentSnackbarData?.dismiss()
    }

    /**
     * 展示提示条；若在 [dedupWindowMillis] 短窗口内收到完全相同的消息与操作标签，
     * 则直接忽略以避免重复关闭并闪现同一提示。
     *
     * @param message 提示文本内容。
     * @param actionLabel 可选的操作按钮标签。
     * @param withDismissAction 是否显示关闭按钮。
     * @param duration 提示条展示时长。
     */
    fun showToast(
        message: String,
        actionLabel: String? = null,
        withDismissAction: Boolean = false,
        duration: SnackbarDuration = if (actionLabel == null) SnackbarDuration.Short else SnackbarDuration.Indefinite,
    ) {
        val now = clock()
        val elapsed = now - lastToastTimestampMillis
        val isDuplicateWithinWindow =
            dedupWindowMillis > 0L &&
                lastToastMessage == message &&
                lastToastActionLabel == actionLabel &&
                lastToastTimestampMillis != Long.MIN_VALUE &&
                elapsed in 0L until dedupWindowMillis
        if (isDuplicateWithinWindow) {
            return
        }

        lastToastMessage = message
        lastToastActionLabel = actionLabel
        lastToastTimestampMillis = now

        scope.launch {
            state.currentSnackbarData?.dismiss()
            state.showSnackbar(message, actionLabel, withDismissAction, duration)
        }
    }
}

@Composable
fun rememberPopupTipState(): PopupTipState {
    val hostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    return remember { PopupTipState(scope, hostState) }
}

val LocalPopupTipState = staticCompositionLocalOf {
    PopupTipState(CoroutineScope(Dispatchers.Main), SnackbarHostState())
}