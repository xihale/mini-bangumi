package top.xihale.bangumi.mini.shared.ui.view.index

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.window.DialogProperties
import org.jetbrains.compose.resources.stringResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_cancel
import top.xihale.bangumi.mini.core_resource.resources.global_confirm
import top.xihale.bangumi.mini.core_resource.resources.index_form_desc_hint
import top.xihale.bangumi.mini.core_resource.resources.index_form_desc_label
import top.xihale.bangumi.mini.core_resource.resources.index_form_private_label
import top.xihale.bangumi.mini.core_resource.resources.index_form_title_empty_tip
import top.xihale.bangumi.mini.core_resource.resources.index_form_title_hint
import top.xihale.bangumi.mini.core_resource.resources.index_form_title_label
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.rememberUnsavedChangesDismissGuard
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.platform.component.dialog.HideDialogStatusBar

private const val MAX_INDEX_TITLE_LENGTH = 80

/**
 * 判断目录新建/编辑弹窗中的输入内容相对初始值是否存在未保存修改。
 *
 * @param initialTitle 初始目录标题。
 * @param initialDesc 初始目录简介。
 * @param initialPrivate 初始私密状态。
 * @param title 当前目录标题输入。
 * @param desc 当前目录简介输入。
 * @param isPrivate 当前私密状态开关值。
 * @return 若标题、简介或私密状态相对初始值发生变化则返回 `true`，否则返回 `false`。
 */
internal fun hasUnsavedIndexChanges(
    initialTitle: String,
    initialDesc: String,
    initialPrivate: Boolean,
    title: String,
    desc: String,
    isPrivate: Boolean,
): Boolean {
    return title != initialTitle || desc != initialDesc || isPrivate != initialPrivate
}

/**
 * 判断目录新建/编辑弹窗当前是否允许手动关闭。
 *
 * @param submitting 是否正在提交创建或更新请求。
 * @return 仅当未处于提交中状态时返回 `true`。
 */
internal fun canDismissIndexEditDialog(submitting: Boolean): Boolean = !submitting

/**
 * 目录新建/编辑复用弹窗。
 *
 * @param dialogTitle 弹窗标题。
 * @param initialTitle 初始目录标题。
 * @param initialDesc 初始目录简介。
 * @param initialPrivate 初始私密状态。
 * @param submitting 是否正在提交请求；提交中将禁用表单控件、确认按钮与关闭操作。
 * @param onDismiss 关闭弹窗回调。
 * @param onConfirm 提交回调，参数依次为标题、简介、是否仅自己可见。
 */
@Composable
fun IndexEditDialog(
    dialogTitle: String,
    initialTitle: String = "",
    initialDesc: String = "",
    initialPrivate: Boolean = false,
    submitting: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (title: String, desc: String, isPrivate: Boolean) -> Unit,
) {
    var title by remember(initialTitle) { mutableStateOf(initialTitle) }
    var desc by remember(initialDesc) { mutableStateOf(initialDesc) }
    var isPrivate by remember(initialPrivate) { mutableStateOf(initialPrivate) }
    var showTitleError by remember { mutableStateOf(false) }

    val hasUnsavedChanges = hasUnsavedIndexChanges(
        initialTitle = initialTitle,
        initialDesc = initialDesc,
        initialPrivate = initialPrivate,
        title = title,
        desc = desc,
        isPrivate = isPrivate,
    )
    val requestDismiss = rememberUnsavedChangesDismissGuard(
        hasUnsavedChanges = hasUnsavedChanges,
        onDiscard = onDismiss,
    )

    val tonalFieldColors = TextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        errorContainerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        errorIndicatorColor = Color.Transparent,
        disabledIndicatorColor = Color.Transparent,
    )

    val titleFocusRequester = remember { FocusRequester() }
    val descFocusRequester = remember { FocusRequester() }

    AlertDialog(
        modifier = Modifier.imePadding(),
        onDismissRequest = {
            if (canDismissIndexEditDialog(submitting)) {
                requestDismiss()
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = !submitting,
            dismissOnClickOutside = !submitting,
        ),
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            HideDialogStatusBar()
            Text(
                text = dialogTitle,
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(ContentMarginHalf)) {
                TextField(
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(titleFocusRequester),
                    enabled = !submitting,
                    value = title,
                    onValueChange = {
                        if (it.length <= MAX_INDEX_TITLE_LENGTH) {
                            title = it
                            if (showTitleError && it.isNotBlank()) {
                                showTitleError = false
                            }
                        }
                    },
                    label = { Text(stringResource(Res.string.index_form_title_label)) },
                    placeholder = { Text(stringResource(Res.string.index_form_title_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(
                        onNext = { descFocusRequester.requestFocus() },
                    ),
                    isError = showTitleError,
                    supportingText = if (showTitleError) {
                        { Text(stringResource(Res.string.index_form_title_empty_tip)) }
                    } else null,
                    shape = MaterialTheme.shapes.medium,
                    colors = tonalFieldColors,
                )

                TextField(
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(descFocusRequester),
                    enabled = !submitting,
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text(stringResource(Res.string.index_form_desc_label)) },
                    placeholder = { Text(stringResource(Res.string.index_form_desc_hint)) },
                    minLines = 2,
                    maxLines = 5,
                    shape = MaterialTheme.shapes.medium,
                    colors = tonalFieldColors,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ContentMargin),
                ) {
                    Text(
                        modifier = Modifier.weight(1f),
                        text = stringResource(Res.string.index_form_private_label),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Switch(
                        checked = isPrivate,
                        enabled = !submitting,
                        onCheckedChange = { isPrivate = it },
                    )
                }
            }

            LaunchedEffect(Unit) {
                titleFocusRequester.requestFocus()
            }
        },
        confirmButton = {
            Button(
                enabled = !submitting,
                shape = MaterialTheme.shapes.small,
                onClick = {
                    if (submitting) return@Button
                    val trimmedTitle = title.trim()
                    if (trimmedTitle.isEmpty()) {
                        showTitleError = true
                    } else {
                        onConfirm(trimmedTitle, desc.trim(), isPrivate)
                    }
                },
                content = { Text(stringResource(Res.string.global_confirm)) }
            )
        },
        dismissButton = {
            TextButton(
                enabled = !submitting,
                shape = MaterialTheme.shapes.small,
                onClick = {
                    if (canDismissIndexEditDialog(submitting)) {
                        requestDismiss()
                    }
                },
                content = { Text(stringResource(Res.string.global_cancel)) }
            )
        }
    )
}
