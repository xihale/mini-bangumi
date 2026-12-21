package top.xihale.bangumi.mini.shared.ui.view.zen

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.stringResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.ic_action_arrow_back
import top.xihale.bangumi.mini.core_resource.resources.ic_action_arrow_drop_down
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_sort_asc
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_sort_desc
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums

private val ZenQuickChipTrailingFadeWidth = 16.dp
private const val ZenQuickSortArrowAscRotation = 90f
private const val ZenQuickSortArrowDescRotation = -90f

/**
 * 紧凑型外置方块下拉选择器，底层接入 [ZenQuickScrubPicker]：
 * 短按展开锚定浮层点选，长按或按下即下拉后滑选并抬手提交（带轻触觉反馈）。
 *
 * @param options 可选条目列表。
 * @param selected 当前选中的值。
 * @param onSelect 选中新值回调。
 * @param modifier 外部修饰符。
 * @param enabled 是否启用交互。
 * @param labelPrefix 可选的按钮展示前缀（如“类型”“职位”），仅作用于锚点文案，不影响浮层选项文案。
 * @param alignEnd 浮层卡片是否优先与锚点右缘对齐。
 * @param useTabularNums 是否启用等宽数字排版（适用于年份、数值选项）。
 * @param showChevron 是否在标签右侧展示向下指示箭头。
 * @param iconProvider 可选的行首图标提供器。
 */
@Composable
fun <T> ZenQuickDropdownPill(
    options: ImmutableList<ComposeZenOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    labelPrefix: String? = null,
    alignEnd: Boolean = false,
    useTabularNums: Boolean = false,
    showChevron: Boolean = true,
    iconProvider: ((T) -> DrawableResource)? = null,
) {
    val currentLabel = remember(options, selected) {
        options.firstOrNull { it.value == selected }?.label
            ?: options.firstOrNull()?.label.orEmpty()
    }
    val displayLabel = remember(labelPrefix, currentLabel) {
        when {
            labelPrefix.isNullOrBlank() -> currentLabel
            currentLabel.isNotBlank() -> "$labelPrefix · $currentLabel"
            else -> labelPrefix
        }
    }

    ZenQuickScrubPicker(
        modifier = modifier,
        options = options,
        selected = selected,
        onSelect = onSelect,
        enabled = enabled,
        contentDescription = displayLabel,
        alignEnd = alignEnd,
        iconProvider = iconProvider,
    ) { pressed, expanded ->
        ZenSelectorButton(
            label = displayLabel,
            active = expanded || pressed,
            useTabularNums = useTabularNums,
            trailingIcon = if (showChevron) Res.drawable.ic_action_arrow_drop_down else null,
        )
    }
}

/**
 * 带快捷升降序切换的描边排序下拉选择器，底层复用 [ZenSplitSelectorButton] 与 [ZenQuickScrubPicker]。
 *
 * 左侧文案区域用于切换排序字段，右侧独立固定槽位箭头点击即刻翻转升序/降序，
 * 保持整块高度、边框宽度、字重与槽位尺寸恒定，零布局抖动。
 *
 * @param options 可选排序字段列表。
 * @param selected 当前选中的排序值。
 * @param ascending 当前是否为升序排列。
 * @param onSelect 选中新排序字段回调。
 * @param onToggleDirection 点击方向箭头切换升降序回调。
 * @param modifier 外部修饰符。
 * @param alignEnd 浮层卡片是否优先与锚点右缘对齐。
 * @param useTabularNums 是否启用等宽数字排版。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <T> ZenQuickSortDropdownPill(
    options: ImmutableList<ComposeZenOption<T>>,
    selected: T,
    ascending: Boolean,
    onSelect: (T) -> Unit,
    onToggleDirection: () -> Unit,
    modifier: Modifier = Modifier,
    alignEnd: Boolean = false,
    useTabularNums: Boolean = false,
) {
    val currentLabel = remember(options, selected) {
        options.firstOrNull { it.value == selected }?.label
            ?: options.firstOrNull()?.label.orEmpty()
    }
    var pickerActive by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
    val arrowRotation by animateFloatAsState(
        targetValue = if (ascending) ZenQuickSortArrowAscRotation else ZenQuickSortArrowDescRotation,
        label = "ZenQuickSortArrowRotation",
    )
    val textStyle = if (useTabularNums) {
        MaterialTheme.typography.bodyMedium.tabularNums()
    } else {
        MaterialTheme.typography.bodyMedium
    }

    ZenSplitSelectorButton(
        modifier = modifier,
        active = pickerActive,
        trailingIcon = Res.drawable.ic_action_arrow_back,
        trailingContentDescription = stringResource(
            if (ascending) Res.string.zen_filter_sort_asc else Res.string.zen_filter_sort_desc
        ),
        trailingIconRotation = arrowRotation,
        onTrailingClick = {
            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            onToggleDirection()
        },
    ) {
        ZenQuickScrubPicker(
            options = options,
            selected = selected,
            onSelect = onSelect,
            contentDescription = currentLabel,
            alignEnd = alignEnd,
        ) { pressed, expanded ->
            val active = expanded || pressed
            LaunchedEffect(active) {
                pickerActive = active
            }
            val labelColor by animateColorAsState(
                targetValue = if (active) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = ZenControlDefaults.IdleContentAlpha)
                },
                animationSpec = effectsSpec,
                label = "ZenQuickSortDropdownLabel",
            )
            Box(
                modifier = Modifier
                    .height(ZenControlDefaults.Height)
                    .padding(start = ContentMargin, end = ContentMarginHalf),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = currentLabel,
                    style = textStyle.copy(fontWeight = FontWeight.Normal),
                    color = labelColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * 紧凑型外置胶囊快捷选项，底层复用全应用统一的 [ZenSelectablePill]。
 *
 * @param label 标签文案。
 * @param selected 当前是否选中。
 * @param onClick 点击回调。
 * @param modifier 外部修饰符。
 */
@Composable
fun ZenQuickScopeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ZenSelectablePill(
        label = label,
        selected = selected,
        onClick = onClick,
        modifier = modifier,
    )
}

/**
 * 可横向滚动的紧凑快捷胶囊选择条：
 * - 单击任意胶囊直接切换；
 * - 在任意胶囊上**下拉或长按**即可唤起 [ZenQuickScrubPicker] 单 Pill 磁吸浮层，一指滑选抬手提交，
 *   同时完整保留横向滚动而不与外层 `HorizontalPager` 冲突。
 *
 * @param options 选项列表。
 * @param selected 当前选中项。
 * @param onSelect 选中回调。
 * @param modifier 外部修饰符。
 */
@Composable
fun <T> ZenQuickChipRow(
    options: ImmutableList<ComposeZenOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val useScrollable = options.size > 6
    ZenSegmentedBar(
        modifier = modifier,
        height = ZenPillHeight,
        scrollable = useScrollable,
    ) {
        options.forEachIndexed { index, option ->
            if (index > 0) {
                ZenSegmentedDivider()
            }
            val isSelected = option.value == selected
            ZenQuickScrubPicker(
                modifier = if (useScrollable) Modifier else Modifier.weight(1f),
                options = options,
                selected = selected,
                onSelect = onSelect,
                contentDescription = option.label,
                onTap = {
                    if (!isSelected) {
                        onSelect(option.value)
                    }
                },
            ) { _, expanded ->
                ZenSegmentedItem(
                    modifier = if (useScrollable) Modifier else Modifier.fillMaxWidth(),
                    label = option.label,
                    selected = isSelected,
                    highlighted = !isSelected && expanded,
                    horizontalPadding = if (useScrollable) 12.dp else 4.dp,
                )
            }
        }
    }
}
