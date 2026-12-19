package top.xihale.bangumi.mini.shared.ui.view.index

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_cancel
import top.xihale.bangumi.mini.core_resource.resources.global_confirm
import top.xihale.bangumi.mini.core_resource.resources.index_form_desc_hint
import top.xihale.bangumi.mini.core_resource.resources.index_form_desc_label
import top.xihale.bangumi.mini.core_resource.resources.index_form_private_label
import top.xihale.bangumi.mini.core_resource.resources.index_form_title_empty_tip
import top.xihale.bangumi.mini.core_resource.resources.index_form_title_hint
import top.xihale.bangumi.mini.core_resource.resources.index_form_title_label
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import org.jetbrains.compose.resources.stringResource

private const val MAX_INDEX_TITLE_LENGTH = 80

/**
 * 目录新建/编辑复用弹窗。
 *
 * @param dialogTitle 弹窗标题
 * @param initialTitle 初始目录标题
 * @param initialDesc 初始目录简介
 * @param initialPrivate 初始私密状态
 * @param onDismiss 关闭弹窗回调
 * @param onConfirm 提交回调，参数依次为标题、简介、是否仅自己可见
 */
@Composable
fun IndexEditDialog(
    dialogTitle: String,
    initialTitle: String = "",
    initialDesc: String = "",
    initialPrivate: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (title: String, desc: String, isPrivate: Boolean) -> Unit,
) {
    var title by remember(initialTitle) { mutableStateOf(initialTitle) }
    var desc by remember(initialDesc) { mutableStateOf(initialDesc) }
    var isPrivate by remember(initialPrivate) { mutableStateOf(initialPrivate) }
    var showTitleError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = dialogTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(ContentMarginHalf)) {
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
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
                    isError = showTitleError,
                    supportingText = if (showTitleError) {
                        { Text(stringResource(Res.string.index_form_title_empty_tip)) }
                    } else null,
                    shape = MaterialTheme.shapes.medium,
                )

                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text(stringResource(Res.string.index_form_desc_label)) },
                    placeholder = { Text(stringResource(Res.string.index_form_desc_hint)) },
                    minLines = 2,
                    maxLines = 5,
                    shape = MaterialTheme.shapes.medium,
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
                        onCheckedChange = { isPrivate = it },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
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
                onClick = onDismiss,
                content = { Text(stringResource(Res.string.global_cancel)) }
            )
        }
    )
}
