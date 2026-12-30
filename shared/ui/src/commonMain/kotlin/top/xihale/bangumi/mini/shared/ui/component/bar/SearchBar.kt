package top.xihale.bangumi.mini.shared.ui.component.bar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_clear
import top.xihale.bangumi.mini.core_resource.resources.ic_action_close
import top.xihale.bangumi.mini.core_resource.resources.ic_action_search
import top.xihale.bangumi.mini.shared.ui.component.text.BmgTextField
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf

/**
 * 胶囊样式搜索输入框，基于 [BmgTextField] 封装，支持键盘搜索动作、自动聚焦或外部焦点控制与清空按钮。
 *
 * @param query 当前输入文本与光标状态。
 * @param placeholder 输入框为空时的占位文案。
 * @param onQueryChange 文本与光标变更回调。
 * @param onSearch 键盘搜索动作提交回调。
 * @param onClear 点击清空按钮回调。
 * @param modifier 外部修饰符。
 * @param autoFocus 首次进入组合时是否自动请求焦点。
 * @param focusRequester 可选外部焦点控制器，默认在组件内部创建。
 * @param clearContentDescription 清空按钮的无障碍描述文案。
 */
@Composable
fun BgmSearchBar(
    query: TextFieldValue,
    placeholder: String,
    onQueryChange: (TextFieldValue) -> Unit,
    onSearch: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    autoFocus: Boolean = false,
    focusRequester: FocusRequester = remember { FocusRequester() },
    clearContentDescription: String = stringResource(Res.string.global_clear),
) {
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            modifier = Modifier
                .padding(start = ContentMarginHalf + 4.dp)
                .size(18.dp),
            imageVector = vectorResource(Res.drawable.ic_action_search),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        BmgTextField(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = ContentMarginHalf, vertical = 10.dp),
            value = query,
            onValueChange = onQueryChange,
            autoFocus = autoFocus,
            focusRequester = focusRequester,
            shape = MaterialTheme.shapes.medium,
            singleLine = true,
            keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch() }),
            placeholder = {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                errorIndicatorColor = Color.Transparent,
            ),
            textStyle = MaterialTheme.typography.bodyMedium,
        )
        if (query.text.isNotEmpty()) {
            IconButton(
                modifier = Modifier.size(36.dp),
                onClick = onClear,
            ) {
                Icon(
                    modifier = Modifier.size(16.dp),
                    imageVector = vectorResource(Res.drawable.ic_action_close),
                    contentDescription = clearContentDescription,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
