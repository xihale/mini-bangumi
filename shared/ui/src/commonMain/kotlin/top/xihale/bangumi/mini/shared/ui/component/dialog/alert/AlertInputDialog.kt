package top.xihale.bangumi.mini.shared.ui.component.dialog.alert

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import top.xihale.bangumi.mini.shared.ui.platform.component.dialog.HideDialogStatusBar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_cancel
import top.xihale.bangumi.mini.core_resource.resources.global_confirm
import top.xihale.bangumi.mini.shared.core.utils.digit
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import kotlin.time.Duration.Companion.milliseconds

/**
 * 统一风格的输入弹窗，采用无边框色阶输入框、`extraLarge` 圆角与胶囊操作按钮。
 *
 * @param modifier 外部修饰符。
 * @param confirm 确认按钮文案。
 * @param cancel 取消按钮文案，为空时不展示。
 * @param state 输入弹窗状态。
 * @param icon 可选顶部图标插槽。
 * @param onConfirm 点击确认回调。
 * @param onCancel 点击取消回调。
 */
@Composable
fun BgmAlertInputDialog(
    modifier: Modifier = Modifier,
    confirm: String = stringResource(Res.string.global_confirm),
    cancel: String? = stringResource(Res.string.global_cancel),
    state: AlertInputDialogState = rememberAlertInputDialogState(),
    icon: @Composable (() -> Unit)? = null,
    onConfirm: (AlertInputDialogState.Data) -> Unit = { },
    onCancel: () -> Unit = { },
) {
    val scope = rememberCoroutineScope()
    if (state.showing) {
        val focusRequester = remember { FocusRequester() }
        val data = state.data
        var text by remember(data) {
            mutableStateOf(TextFieldValue(data.value, TextRange(data.value.length)))
        }

        val submitConfirm = {
            state.dismiss()
            scope.launch {
                delay(200.milliseconds)
                onConfirm(data.copy(value = text.text.trim()))
            }
        }

        AlertDialog(
            modifier = modifier.padding(WindowInsets.ime.asPaddingValues()),
            onDismissRequest = { state.dismiss() },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            confirmButton = {
                HideDialogStatusBar()
                Button(
                    shape = MaterialTheme.shapes.small,
                    onClick = { submitConfirm() },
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
            title = data.title?.let { { Text(it, style = MaterialTheme.typography.titleLarge) } },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(ContentMargin)) {
                    if (!data.subtitle.isNullOrBlank()) {
                        Text(
                            text = data.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    TextField(
                        modifier = Modifier
                            .focusRequester(focusRequester)
                            .fillMaxWidth(),
                        value = text,
                        textStyle = if (data.onlyNumber) {
                            MaterialTheme.typography.bodyLarge.tabularNums()
                        } else {
                            MaterialTheme.typography.bodyLarge
                        },
                        shape = MaterialTheme.shapes.medium,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent,
                        ),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (data.onlyNumber) KeyboardType.Number else KeyboardType.Text,
                            imeAction = if (data.singleLine) ImeAction.Done else ImeAction.Default,
                        ),
                        keyboardActions = if (data.singleLine) {
                            KeyboardActions(onDone = { submitConfirm() })
                        } else {
                            KeyboardActions.Default
                        },
                        singleLine = data.singleLine,
                        minLines = data.minLines,
                        maxLines = data.maxLines,
                        onValueChange = { text = if (data.onlyNumber) it.digit(text) else it }
                    )
                }

                LaunchedEffect(Unit) {
                    focusRequester.requestFocus()
                }
            },
            properties = state.properties
        )
    }
}
