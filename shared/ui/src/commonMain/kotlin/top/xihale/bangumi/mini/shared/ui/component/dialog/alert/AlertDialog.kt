package top.xihale.bangumi.mini.shared.ui.component.dialog.alert

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.shared.ui.platform.component.dialog.HideDialogStatusBar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_cancel
import top.xihale.bangumi.mini.core_resource.resources.global_confirm
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpScrollState as rememberScrollState
import kotlin.time.Duration.Companion.milliseconds

/**
 * 统一风格的通用确认弹窗，采用 `MaterialTheme.shapes.extraLarge` 圆角与色阶底色。
 *
 * @param confirm 确认按钮插槽。
 * @param modifier 外部修饰符。
 * @param state 弹窗显示状态。
 * @param cancel 可选取消按钮插槽。
 * @param icon 可选顶部图标插槽。
 * @param title 可选标题插槽。
 * @param text 可选正文插槽。
 */
@Composable
fun BgmAlertDialog(
    confirm: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    state: AlertDialogState = rememberAlertDialogState(),
    cancel: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
) {
    if (state.showing) {
        AlertDialog(
            modifier = modifier,
            onDismissRequest = { state.dismiss() },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            confirmButton = {
                HideDialogStatusBar()
                confirm()
            },
            dismissButton = cancel,
            icon = icon,
            title = title,
            text = text,
            properties = state.properties
        )
    }
}

/**
 * 统一风格的文本确认弹窗，使用胶囊形主确认按钮与取消按钮。
 *
 * @param text 弹窗正文内容。
 * @param confirm 确认按钮文案。
 * @param cancel 取消按钮文案，为空时不展示。
 * @param title 可选标题文案。
 * @param modifier 外部修饰符。
 * @param state 弹窗显示状态。
 * @param icon 可选顶部图标插槽。
 * @param onConfirm 点击确认回调。
 * @param onCancel 点击取消回调。
 */
@Composable
fun BgmAlertDialog(
    text: String,
    confirm: String = stringResource(Res.string.global_confirm),
    cancel: String? = stringResource(Res.string.global_cancel),
    title: String? = null,
    modifier: Modifier = Modifier,
    state: AlertDialogState = rememberAlertDialogState(),
    icon: @Composable (() -> Unit)? = null,
    onConfirm: () -> Unit = { },
    onCancel: () -> Unit = { },
) {
    val scope = rememberCoroutineScope()
    if (state.showing) {
        AlertDialog(
            modifier = modifier,
            onDismissRequest = { state.dismiss() },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            confirmButton = {
                HideDialogStatusBar()
                Button(
                    shape = MaterialTheme.shapes.small,
                    onClick = {
                        state.dismiss()
                        scope.launch {
                            delay(200.milliseconds)
                            onConfirm()
                        }
                    },
                    content = { Text(confirm) }
                )
            },
            dismissButton = cancel?.let {
                {
                    TextButton(
                        shape = MaterialTheme.shapes.small,
                        onClick = {
                            state.dismiss()
                            scope.launch {
                                delay(200.milliseconds)
                                onCancel()
                            }
                        },
                        content = { Text(cancel) }
                    )
                }
            },
            icon = icon,
            title = title?.let { { Text(it, style = MaterialTheme.typography.titleLarge) } },
            text = {
                Text(
                    modifier = Modifier
                        .heightIn(max = 400.dp)
                        .verticalScroll(rememberScrollState()),
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            properties = state.properties
        )
    }
}
