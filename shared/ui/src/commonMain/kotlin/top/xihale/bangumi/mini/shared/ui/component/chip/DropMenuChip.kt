package top.xihale.bangumi.mini.shared.ui.component.chip

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ChipColors
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_more
import top.xihale.bangumi.mini.core_resource.resources.global_unselected
import top.xihale.bangumi.mini.core_resource.resources.ic_action_arrow_drop_down
import top.xihale.bangumi.mini.core_resource.resources.ic_action_done
import top.xihale.bangumi.mini.core_resource.resources.ic_action_more_vert
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenControlDefaults

/**
 * 带下拉菜单的操作图标按钮。
 *
 * @param options 菜单选项列表。
 * @param modifier 外部修饰符。
 * @param imageVector 默认图标矢量资源。
 * @param imageTint 图标着色。
 * @param iconPainter 可选的自定义图标 Painter，优先于 [imageVector]。
 * @param iconContentDescription 图标无障碍描述，默认使用 [Res.string.global_more]。
 * @param onOptionClick 点击菜单项后的回调。
 */
@Composable
fun <T : Any> DropMenuActionButton(
    options: SerializeList<ComposeTextTab<T>>,
    modifier: Modifier = Modifier,
    imageVector: ImageVector = vectorResource(Res.drawable.ic_action_more_vert),
    imageTint: Color = LocalContentColor.current,
    iconPainter: Painter? = null,
    iconContentDescription: String? = stringResource(Res.string.global_more),
    onOptionClick: (ComposeTextTab<T>) -> Unit = {},
) {
    Box {
        var expanded by remember { mutableStateOf(false) }

        IconButton(
            modifier = modifier,
            onClick = { expanded = true }
        ) {
            if (iconPainter != null) {
                Icon(painter = iconPainter, contentDescription = iconContentDescription, tint = imageTint)
            } else {
                Icon(imageVector = imageVector, contentDescription = iconContentDescription, tint = imageTint)
            }
        }

        if (expanded) {
            DropdownMenu(
                expanded = true,
                shape = ZenControlDefaults.menuShape(),
                containerColor = ZenControlDefaults.menuContainerColor(),
                border = BorderStroke(
                    width = ZenControlDefaults.BorderWidth,
                    color = ZenControlDefaults.menuBorderColor(),
                ),
                onDismissRequest = { expanded = false },
            ) {
                options.fastForEach {
                    DropdownMenuItem(
                        colors = MenuDefaults.itemColors(
                            textColor = if (it.contentColor != Color.Unspecified) it.contentColor else LocalContentColor.current
                        ),
                        text = { Text(text = it.displayText()) },
                        onClick = {
                            expanded = false
                            onOptionClick(it)
                        }
                    )
                }
            }
        }
    }
}

/**
 * 无边框色调风格的下拉筛选胶囊组件，默认提供旋转指示箭头并在展开菜单内高亮当前选中项。
 *
 * @param options 可选菜单项列表。
 * @param current 当前选中的选项值。
 * @param labelPrefix 显示在当前值之前的标签前缀。
 * @param modifier 外部修饰符。
 * @param isActive 是否处于激活/已筛选状态，激活时使用 `secondaryContainer` 色调高亮。
 * @param showDropdownIcon 未自定义 [trailingIcon] 时是否默认显示下拉箭头。
 * @param leadingIcon 可选的前置图标槽位。
 * @param trailingIcon 可选的后置图标槽位；为 null 且 [showDropdownIcon] 为 true 时自动展示箭头。
 * @param colors 胶囊配色，默认使用无边框 `surfaceContainerHigh` 或激活态 `secondaryContainer`。
 * @param border 边框描边，默认引用 [ZenControlDefaults.BorderWidth] 与 [ZenControlDefaults.borderColor]（激活态使用 [ZenControlDefaults.activeBorderColor]）。
 * @param onOptionClick 点击菜单项后的回调。
 */
@Composable
fun <T : Any> DropMenuChip(
    options: SerializeList<ComposeTextTab<T>>,
    current: T? = options.firstOrNull()?.type,
    labelPrefix: String? = null,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    showDropdownIcon: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    colors: ChipColors = AssistChipDefaults.assistChipColors(
        containerColor = if (isActive) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        labelColor = if (isActive) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        leadingIconContentColor = if (isActive) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        trailingIconContentColor = if (isActive) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
    ),
    border: BorderStroke? = BorderStroke(
        width = ZenControlDefaults.BorderWidth,
        color = if (isActive) {
            ZenControlDefaults.activeBorderColor()
        } else {
            ZenControlDefaults.borderColor()
        },
    ),
    onOptionClick: (ComposeTextTab<T>) -> Unit = {},
) {
    Box(modifier = modifier) {
        var expanded by remember { mutableStateOf(false) }
        val arrowRotation by animateFloatAsState(
            targetValue = if (expanded) 180f else 0f,
            label = "dropMenuChipArrow",
        )
        val resolvedTrailingIcon: (@Composable () -> Unit)? = trailingIcon ?: if (showDropdownIcon) {
            {
                Icon(
                    modifier = Modifier
                        .size(18.dp)
                        .rotate(arrowRotation),
                    imageVector = vectorResource(Res.drawable.ic_action_arrow_drop_down),
                    contentDescription = null,
                )
            }
        } else {
            null
        }

        Surface(
            onClick = { expanded = true },
            shape = ZenControlDefaults.shape(),
            color = colors.containerColor,
            contentColor = colors.labelColor,
            border = border,
        ) {
            Row(
                modifier = Modifier
                    .height(ZenControlDefaults.Height)
                    .padding(
                        start = if (leadingIcon != null) 10.dp else 12.dp,
                        end = if (resolvedTrailingIcon != null) ContentMarginHalf else 12.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (leadingIcon != null) {
                    CompositionLocalProvider(LocalContentColor provides colors.leadingIconContentColor) {
                        leadingIcon()
                    }
                }
                val target = options.find { it.type == current }
                Text(
                    text = buildString {
                        if (labelPrefix != null) append(labelPrefix)
                        if (target != null) {
                            if (labelPrefix != null) append(" ")
                            append(target.displayText())
                        } else {
                            append(stringResource(Res.string.global_unselected))
                        }
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (resolvedTrailingIcon != null) {
                    CompositionLocalProvider(LocalContentColor provides colors.trailingIconContentColor) {
                        resolvedTrailingIcon()
                    }
                }
            }
        }

        if (expanded) {
            DropdownMenu(
                expanded = true,
                shape = ZenControlDefaults.menuShape(),
                containerColor = ZenControlDefaults.menuContainerColor(),
                border = BorderStroke(
                    width = ZenControlDefaults.BorderWidth,
                    color = ZenControlDefaults.menuBorderColor(),
                ),
                onDismissRequest = { expanded = false },
            ) {
                options.fastForEach { option ->
                    val selected = option.type == current
                    DropdownMenuItem(
                        modifier = if (selected) {
                            Modifier.background(
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                            )
                        } else {
                            Modifier
                        },
                        colors = MenuDefaults.itemColors(
                            textColor = if (selected) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else if (option.contentColor != Color.Unspecified) {
                                option.contentColor
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            trailingIconColor = MaterialTheme.colorScheme.primary,
                        ),
                        text = {
                            Text(
                                text = option.displayText(),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                            )
                        },
                        trailingIcon = if (selected) {
                            {
                                Icon(
                                    modifier = Modifier.size(18.dp),
                                    imageVector = vectorResource(Res.drawable.ic_action_done),
                                    contentDescription = null,
                                )
                            }
                        } else {
                            null
                        },
                        onClick = {
                            expanded = false
                            onOptionClick(option)
                        }
                    )
                }
            }
        }
    }
}