package top.xihale.bangumi.mini.shared.ui.view.subject

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.TextFieldValue
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import org.jetbrains.compose.resources.stringResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.subject_advance_highlight_and
import top.xihale.bangumi.mini.core_resource.resources.subject_advance_highlight_example
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.ui.component.text.HighlightedText
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf

/**
 * 高级筛选输入框组件，采用无边框色阶样式并高亮规则说明关键词。
 *
 * @param value 当前输入内容。
 * @param onValueChange 输入变化回调。
 * @param title 字段标题。
 * @param hint 占位提示文案。
 * @param description 规则说明文案。
 * @param modifier 外部修饰符。
 * @param keyboardOptions 键盘选项。
 * @param keyboardActions 键盘动作回调。
 * @param onFocusChanged 焦点变化回调。
 */
@Composable
fun SubjectAdvanceFilterTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    title: String,
    hint: String,
    description: String,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    onFocusChanged: (Boolean) -> Unit = {},
) {
    val textFieldColors = TextFieldDefaults.colors(
        unfocusedIndicatorColor = Color.Transparent,
        focusedIndicatorColor = Color.Transparent,
        disabledIndicatorColor = Color.Transparent,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    )
    val highlightAnd = stringResource(Res.string.subject_advance_highlight_and)
    val highlightExample = stringResource(Res.string.subject_advance_highlight_example)
    val highlights = remember(highlightAnd, highlightExample) {
        persistentListOf(highlightAnd, "YYYY-MM-DD", highlightExample)
    }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val resolvedKeyboardActions = remember(keyboardActions, focusManager, keyboardController) {
        if (keyboardActions == KeyboardActions.Default) {
            KeyboardActions(
                onNext = { focusManager.moveFocus(FocusDirection.Next) },
                onDone = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                },
            )
        } else {
            keyboardActions
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf)
    ) {
        TextField(
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { onFocusChanged(it.isFocused) },
            value = value,
            onValueChange = onValueChange,
            colors = textFieldColors,
            shape = MaterialTheme.shapes.medium,
            singleLine = true,
            keyboardOptions = keyboardOptions,
            keyboardActions = resolvedKeyboardActions,
            label = { Text(text = title) },
            placeholder = { Text(text = hint) }
        )

        HighlightedText(
            modifier = Modifier.padding(bottom = ContentMarginHalf),
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            highlightColor = MaterialTheme.colorScheme.primary,
            highlights = highlights,
        )
    }
}

private val whitespaceSplitRegex = Regex("\\s+")

/**
 * 将空白分隔的输入字符串拆分为非空关键词列表。
 */
fun String.splitValue(): SerializeList<String>? {
    return split(whitespaceSplitRegex)
        .filter { it.isNotBlank() }
        .toPersistentList()
        .takeIf { it.isNotEmpty() }
}
