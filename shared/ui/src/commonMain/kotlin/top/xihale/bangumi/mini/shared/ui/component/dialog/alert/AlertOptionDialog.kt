package top.xihale.bangumi.mini.shared.ui.component.dialog.alert

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEachIndexed
import androidx.compose.ui.window.DialogProperties
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import top.xihale.bangumi.mini.shared.ui.theme.BgmAppTheme
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.platform.component.dialog.HideDialogStatusBar

/**
 * 统一风格的选项列表弹窗，采用 `MaterialTheme.shapes.extraLarge` 圆角与柔和色阶底色。
 *
 * @param state 弹窗显示状态。
 * @param title 可选标题文案。
 * @param message 可选副标题说明文案。
 * @param items 选项列表。
 * @param onClick 点击选项回调，参数为选项与索引。
 */
@Composable
fun <Key : Any> AlertOptionDialog(
    state: AlertDialogState,
    title: String?,
    message: String? = null,
    items: SerializeList<ComposeTextTab<Key>>,
    onClick: (ComposeTextTab<Key>, Int) -> Unit,
) {
    if (state.showing) BasicAlertDialog(onDismissRequest = { state.dismiss() }) {
        HideDialogStatusBar()
        BgmAppTheme(
            modifier = Modifier
                .height(IntrinsicSize.Min)
                .clip(MaterialTheme.shapes.extraLarge)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(top = ContentMargin, bottom = ContentMargin),
            containerColor = null
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (title != null) Text(
                    modifier = Modifier.padding(
                        vertical = ContentMarginHalf,
                        horizontal = 20.dp
                    ),
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                if (message != null) {
                    Text(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = ContentMarginHalf),
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                items.fastForEachIndexed { i, tab ->
                    Text(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = ContentMarginHalf)
                            .clip(MaterialTheme.shapes.medium)
                            .clickable {
                                onClick(tab, i)
                                state.dismiss()
                            }
                            .padding(horizontal = 12.dp, vertical = ContentMargin),
                        text = tab.displayText(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

/**
 * 统一风格的自定义内容弹窗容器。
 *
 * @param state 弹窗显示状态。
 * @param modifier 外部修饰符。
 * @param properties 弹窗窗口属性。
 * @param content 弹窗内部内容。
 */
@Composable
fun AlertContentDialog(
    state: AlertDialogState,
    modifier: Modifier = Modifier,
    properties: DialogProperties = DialogProperties(),
    content: @Composable () -> Unit,
) {
    if (state.showing) BasicAlertDialog(
        modifier = modifier,
        properties = properties,
        onDismissRequest = { state.dismiss() }
    ) {
        HideDialogStatusBar()
        BgmAppTheme(
            modifier = Modifier
                .clip(MaterialTheme.shapes.extraLarge)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            content()
        }
    }
}
