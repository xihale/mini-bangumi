package top.xihale.bangumi.mini.shared.ui.component.dialog.sheet

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Composable
fun rememberSheetDialogState(
    cancelable: Boolean = true,
    dragCancelable: Boolean = true,
    skipPartiallyExpanded: Boolean = true,
): BottomSheetDialogState {
    val density = LocalDensity.current
    val ime = WindowInsets.ime
    val scope = rememberCoroutineScope()
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = if (skipPartiallyExpanded) setOf(SheetValue.Hidden, SheetValue.Expanded) else setOf(SheetValue.Hidden, SheetValue.PartiallyExpanded, SheetValue.Expanded),
        confirmValueChange = { if (dragCancelable && ime.getBottom(density) == 0) true else it != SheetValue.Hidden }
    )
    return remember(sheetState, cancelable, scope) {
        BottomSheetDialogState(
            sheetState = sheetState,
            cancelable = cancelable,
            scope = scope,
        )
    }
}

/**
 * 底部弹窗显示与隐藏状态控制器，统一管理退场动画与重入取消。
 *
 * @param sheetState Material3 底部面板状态。
 * @param cancelable 是否允许外部点击或返回键关闭。
 * @param scope 用于执行退场动画的协程作用域；为空时退化为同步关闭。
 */
@Stable
class BottomSheetDialogState internal constructor(
    val sheetState: SheetState,
    val cancelable: Boolean,
    private val scope: CoroutineScope? = null,
    private val hideSheet: suspend () -> Unit = { sheetState.hide() },
) {
    constructor(
        sheetState: SheetState,
        cancelable: Boolean,
        scope: CoroutineScope? = null,
    ) : this(
        sheetState = sheetState,
        cancelable = cancelable,
        scope = scope,
        hideSheet = { sheetState.hide() },
    )

    var showing by mutableStateOf(false)
        private set

    private var dismissJob: Job? = null

    fun show() {
        dismissJob?.cancel()
        dismissJob = null
        showing = true
    }

    fun dismiss() {
        if (!showing) return
        if (dismissJob?.isActive == true) return
        val dismissScope = scope
        if (dismissScope == null || !dismissScope.isActive || !sheetState.isVisible) {
            showing = false
            return
        }
        val job = dismissScope.launch {
            try {
                hideSheet()
            } finally {
                if (dismissJob === coroutineContext[Job]) {
                    dismissJob = null
                }
                if (coroutineContext.isActive) {
                    showing = false
                }
            }
        }
        if (job.isActive) {
            dismissJob = job
        }
    }

    suspend fun dismissNow() {
        dismissJob?.cancel()
        dismissJob = null
        try {
            if (sheetState.isVisible) {
                hideSheet()
            }
        } finally {
            if (currentCoroutineContext().isActive) {
                showing = false
            }
        }
    }
}