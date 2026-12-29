package top.xihale.bangumi.mini.shared.ui.component.dialog.sheet

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.shared.ui.platform.component.dialog.HideDialogStatusBar

/**
 * 统一风格的底部弹出面板，默认采用 `extraLarge` 顶部圆角与 `surfaceContainerLow` 色阶底色。
 *
 * @param modifier 外部修饰符。
 * @param state 底部弹窗状态。
 * @param sheetMaxWidth 面板最大宽度。
 * @param shape 面板圆角形状。
 * @param containerColor 面板背景色。
 * @param contentColor 面板前景内容色。
 * @param tonalElevation 色阶高度。
 * @param scrimColor 背景遮罩色。
 * @param sheetGesturesEnabled 是否允许手势拖拽关闭。
 * @param dragHandle 顶部拖拽手柄插槽。
 * @param contentWindowInsets 内容窗口内边距。
 * @param onDismissRequest 外部点击遮罩、返回键或手势关闭面板时的回调，默认直接调用 `state.dismiss()`。
 * @param content 面板主体内容。
 */
@Composable
fun BottomSheetDialog(
    modifier: Modifier = Modifier,
    state: BottomSheetDialogState = rememberSheetDialogState(),
    sheetMaxWidth: Dp = BottomSheetDefaults.SheetMaxWidth,
    shape: Shape = MaterialTheme.shapes.extraLarge.copy(
        bottomStart = CornerSize(0.dp),
        bottomEnd = CornerSize(0.dp),
    ),
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    contentColor: Color = contentColorFor(containerColor),
    tonalElevation: Dp = 0.dp,
    scrimColor: Color = BottomSheetDefaults.ScrimColor,
    sheetGesturesEnabled: Boolean = true,
    dragHandle: @Composable (() -> Unit)? = { BottomSheetDefaults.DragHandle() },
    contentWindowInsets: @Composable () -> WindowInsets = { BottomSheetDefaults.modalWindowInsets },
    onDismissRequest: () -> Unit = { state.dismiss() },
    content: @Composable ColumnScope.() -> Unit,
) {
    if (state.showing) {
        ModalBottomSheet(
            modifier = modifier.statusBarsPadding(),
            onDismissRequest = onDismissRequest,
            sheetState = state.sheetState,
            sheetGesturesEnabled = sheetGesturesEnabled,
            sheetMaxWidth = sheetMaxWidth,
            shape = shape,
            containerColor = containerColor,
            contentColor = contentColor,
            tonalElevation = tonalElevation,
            scrimColor = scrimColor,
            dragHandle = dragHandle,
            contentWindowInsets = contentWindowInsets,
            properties = ModalBottomSheetProperties(state.cancelable),
            content = {
                HideDialogStatusBar()
                content()
            }
        )
    }
}