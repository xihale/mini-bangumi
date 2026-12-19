package top.xihale.bangumi.mini.shared.ui.component.tab

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import top.xihale.bangumi.mini.shared.core.types.ButtonType
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import kotlinx.collections.immutable.toPersistentList
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * [ComposeTextTab]
 *
 * @author why
 * @since 2025/1/13
 */
@Immutable
data class ComposeTextTab<T>(
    val type: T,
    val label: StringResource? = null,
    val labelText: String = "",
    val contentColor: Color = Color.Unspecified,
) {
    @Composable
    fun displayText(): String {
        return if (label != null) stringResource(label) else labelText
    }
}

fun ButtonType.toTextTab(colorScheme: ColorScheme): ComposeTextTab<ButtonType> {
    return ComposeTextTab(
        type = this,
        label = label,
        labelText = "",
        contentColor = contentColor(colorScheme)
    )
}

/**
 * 根据指定键缓存按钮菜单列表，避免调用处传入新 lambda 时每次重组都失效重建。
 *
 * @param key 决定菜单项集合是否变化的状态键。
 * @param builderAction 构建菜单项列表的回调。
 */
@Composable
fun rememberButtonTypeMenu(key: Any? = null, builderAction: MutableList<ButtonType>.() -> Unit): SerializeList<ComposeTextTab<ButtonType>> {
    val colorScheme = MaterialTheme.colorScheme
    return remember(colorScheme, key) {
        buildList(builderAction)
            .map { it.toTextTab(colorScheme) }
            .toPersistentList()
    }
}