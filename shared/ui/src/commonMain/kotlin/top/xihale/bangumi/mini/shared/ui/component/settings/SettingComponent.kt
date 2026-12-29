package top.xihale.bangumi.mini.shared.ui.component.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.vectorResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.ic_action_keyboard_arrow_right
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.AlertOptionDialog
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.BgmAlertInputDialog
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.rememberAlertDialogState
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.rememberAlertInputDialogState
import top.xihale.bangumi.mini.shared.ui.component.divider.BgmHorizontalDivider
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums

/**
 * 设置页无边框分组容器，统一使用 `MaterialTheme.shapes.large` 圆角与色阶分段节奏。
 *
 * @param modifier 外部修饰符。
 * @param verticalArrangement 纵向排布方式。
 * @param horizontalAlignment 横向对齐方式。
 * @param label 可选分组标题插槽。
 * @param content 分组内部设置项内容。
 */
@Composable
fun SettingContainer(
    modifier: Modifier = Modifier,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    label: @Composable (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(modifier),
        verticalArrangement = verticalArrangement,
        horizontalAlignment = horizontalAlignment
    ) {
        if (label != null) Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentMargin)
                .padding(top = ContentMargin, bottom = ContentMarginHalf),
            content = {
                CompositionLocalProvider(
                    value = LocalTextStyle provides MaterialTheme.typography.labelLarge
                        .copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                    content = label
                )
            }
        )
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentMargin),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = verticalArrangement,
                horizontalAlignment = horizontalAlignment,
                content = content
            )
        }
    }
}

/**
 * 单个分段设置行组件，采用 2dp 间隙替代分割线以契合无边框色阶语言。
 *
 * @param modifier 外部修饰符。
 * @param title 设置项标题。
 * @param shape 分段圆角形状配置。
 * @param icon 可选前置图标。
 * @param enabled 是否可交互。
 * @param leadingContent 前置内容插槽。
 * @param trailingContent 后置内容插槽。
 * @param supportingContent 副标题说明插槽。
 * @param divider 兼容保留参数，默认不绘制分割线。
 * @param colors 列表项颜色配置。
 * @param textStyle 标题文本样式。
 * @param onClick 点击回调。
 */
@Composable
fun SettingItem(
    modifier: Modifier = Modifier,
    title: String,
    shape: ListItemShapes,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    leadingContent: @Composable (() -> Unit)? = icon?.let {
        {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    },
    trailingContent: @Composable (() -> Unit)? = {
        SettingItemTrailing()
    },
    supportingContent: @Composable (() -> Unit)? = null,
    divider: Boolean = false,
    colors: ListItemColors = ListItemDefaults.segmentedColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ),
    textStyle: TextStyle = LocalTextStyle.current,
    onClick: () -> Unit = {},
) {
    SegmentedListItem(
        modifier = Modifier
            .padding(vertical = 1.dp)
            .fillMaxWidth()
            .then(modifier),
        onClick = onClick,
        shapes = shape,
        colors = colors,
        enabled = enabled,
        leadingContent = leadingContent,
        trailingContent = trailingContent,
        supportingContent = supportingContent,
        content = {
            Text(
                modifier = Modifier.fillMaxWidth(),
                text = title,
                style = textStyle,
            )
        },
    )
    if (divider) {
        BgmHorizontalDivider()
    }
}

/**
 * 选项型设置项，点击后弹出统一风格的单选列表弹窗。
 *
 * @param title 设置项标题。
 * @param shape 分段圆角形状配置。
 * @param description 可选弹窗描述文案。
 * @param value 当前选中值文案。
 * @param items 可选项列表。
 * @param enabled 是否可交互。
 * @param onClick 选中选项回调。
 */
@Composable
fun <T : Any> SettingOptionItem(
    title: String,
    shape: ListItemShapes,
    description: String? = null,
    value: String,
    items: SerializeList<ComposeTextTab<T>>,
    enabled: Boolean = true,
    onClick: (T) -> Unit,
) {
    val dialogState = rememberAlertDialogState()

    AlertOptionDialog(
        title = title,
        message = description,
        state = dialogState,
        items = items,
        onClick = { tab, _ ->
            onClick(tab.type)
        }
    )

    SettingItem(
        title = title,
        shape = shape,
        trailingContent = { SettingItemTrailing(text = value) },
        enabled = enabled,
        onClick = { dialogState.show() }
    )
}

/**
 * 开关型设置项。
 *
 * @param title 设置项标题。
 * @param shape 分段圆角形状配置。
 * @param description 可选副标题说明。
 * @param value 当前开关状态。
 * @param enabled 是否可交互。
 * @param onValueChange 状态变更回调。
 */
@Composable
fun SettingSwitchItem(
    title: String,
    shape: ListItemShapes,
    description: String? = null,
    value: Boolean,
    enabled: Boolean = true,
    onValueChange: (Boolean) -> Unit,
) {
    SettingItem(
        title = title,
        shape = shape,
        enabled = enabled,
        trailingContent = {
            Switch(
                checked = value,
                enabled = enabled,
                onCheckedChange = onValueChange
            )
        },
        supportingContent = if (description == null) null else {
            { Text(text = description) }
        },
        onClick = { onValueChange(!value) }
    )
}

/**
 * 文本输入型设置项，点击后弹出统一风格的文本输入弹窗并回传确认结果。
 *
 * @param title 设置项标题。
 * @param shape 分段圆角形状配置。
 * @param description 可选副标题说明文案。
 * @param value 当前实际文本值（用于编辑弹窗初始值）。
 * @param displayValue 列表中右侧展示的文本，默认与 [value] 一致；敏感信息可传入脱敏文本。
 * @param description 可选副标题说明。
 * @param onClick 确认输入回调。
 */
@Composable
fun SettingInputItem(
    title: String,
    shape: ListItemShapes,
    description: String? = null,
    value: String,
    displayValue: String = value,
    description: String? = null,
    onClick: (String) -> Unit,
) {
    val dialogState = rememberAlertInputDialogState()

    BgmAlertInputDialog(
        state = dialogState,
        onConfirm = {
            onClick(it.value)
        }
    )

    SettingItem(
        title = title,
        shape = shape,
        supportingContent = if (description == null) null else {
            { Text(text = description) }
        },
        trailingContent = { SettingItemTrailing(text = displayValue) },
        supportingContent = description?.let {
            { Text(text = it) }
        },
        onClick = { dialogState.show { it.copy(value = value, title = title) } }
    )
}

/**
 * 设置项右侧尾部文案与箭头指示器，自动对数值文本启用等宽排版。
 *
 * @param modifier 外部修饰符。
 * @param text 右侧摘要文本。
 * @param imageVector 右侧指示图标，默认为右箭头。
 */
@Composable
fun SettingItemTrailing(
    modifier: Modifier = Modifier,
    text: String? = null,
    imageVector: ImageVector? = vectorResource(Res.drawable.ic_action_keyboard_arrow_right),
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!text.isNullOrBlank()) {
            Text(
                modifier = Modifier.widthIn(max = 120.dp),
                text = text,
                style = MaterialTheme.typography.bodyMedium.tabularNums(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.MiddleEllipsis
            )
        }
        if (imageVector != null) {
            Icon(
                imageVector = imageVector,
                contentDescription = text.orEmpty(),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
            )
        }
    }
}
