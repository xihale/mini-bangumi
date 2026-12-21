@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package top.xihale.bangumi.mini.shared.ui.view.zen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.ic_action_arrow_drop_down
import top.xihale.bangumi.mini.core_resource.resources.ic_action_close
import top.xihale.bangumi.mini.core_resource.resources.ic_arrow_down
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_active_count
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_apply
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_apply_count
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_has_comment
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_rating
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_rating_all
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_rating_gte
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_rating_unrated
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_reset
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_sort_asc
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_sort_desc
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_sort_direction
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_tags
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_tags_less
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_tags_more
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_title
import top.xihale.bangumi.mini.core_resource.resources.zen_view_mode
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums

/**
 * 筛选面板通用分组选项模型。
 *
 * @param value 选项对应的业务值。
 * @param label 展示文案。
 */
@Immutable
data class ComposeZenOption<T>(
    val value: T,
    val label: String,
)

/**
 * 筛选面板中的标签选项模型。
 *
 * @param name 标签名称。
 * @param count 匹配该标签的条目数量；为 0 时不显示计数。
 */
@Immutable
data class ComposeZenTagOption(
    val name: String,
    val count: Int = 0,
)

private val DefaultRatingThresholds = persistentListOf(6, 7, 8, 9)
private val SheetActionButtonHeight = 46.dp
private val SheetBottomFadeHeight = 20.dp

/**
 * 可复用的无边框 Obsidian Editorial 底部筛选面板容器。
 *
 * 采用开放无卡片的垂直留白节奏（`24dp` 区块间距）与柔和 `22dp` 顶部圆角，
 * 通过插槽组合分组选项、评分滑块、标签选择与显示开关，供收藏页、条目浏览器及搜索页统一复用。
 *
 * @param onDismissRequest 关闭面板回调。
 * @param modifier 外部修饰符。
 * @param title 面板标题，默认“筛选与排序”。
 * @param activeCount 当前激活的筛选条件数量，大于 0 时在标题旁以克制的纯文字提示。
 * @param onReset 点击“重置”操作回调；为 null 时隐藏重置入口。
 * @param onApply 点击“应用”主按钮回调；为 null 时仅展示标题栏轻量重置与关闭交互。
 * @param applyLabel 主操作按钮文案，默认“应用”。
 * @param content 面板主体内容插槽，内部自动支持垂直滚动。
 */
@Composable
fun ZenFilterSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = stringResource(Res.string.zen_filter_title),
    activeCount: Int = 0,
    onReset: (() -> Unit)? = null,
    onApply: (() -> Unit)? = onDismissRequest,
    applyLabel: String = stringResource(Res.string.zen_filter_apply),
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        modifier = modifier,
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = MaterialTheme.shapes.extraLarge.copy(
            bottomStart = CornerSize(0.dp),
            bottomEnd = CornerSize(0.dp),
        ),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = ContentMarginHalf + 4.dp, bottom = ContentMarginHalf)
                    .size(width = 34.dp, height = 3.5.dp)
                    .background(
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f),
                        shape = MaterialTheme.shapes.extraLarge,
                    ),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            ZenFilterSheetHeader(
                title = title,
                activeCount = activeCount,
                onReset = if (onReset != null && onApply == null) onReset else null,
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = ContentMargin)
                        .padding(
                            top = ContentMarginHalf,
                            bottom = if (onApply != null) ContentMargin + SheetBottomFadeHeight else ContentMargin + ContentMarginHalf,
                        ),
                    verticalArrangement = Arrangement.spacedBy(ContentMargin + ContentMarginHalf),
                    content = content,
                )

                if (onApply != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(SheetBottomFadeHeight)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        MaterialTheme.colorScheme.surfaceContainerLow,
                                    ),
                                ),
                            ),
                    )
                }
            }

            if (onApply != null) {
                ZenFilterSheetFooter(
                    activeCount = activeCount,
                    applyLabel = applyLabel,
                    onReset = onReset,
                    onApply = onApply,
                )
            }
        }
    }
}

@Composable
private fun ZenFilterSheetHeader(
    title: String,
    activeCount: Int,
    onReset: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ContentMargin)
            .padding(top = 4.dp, bottom = ContentMargin),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (activeCount > 0) {
            Text(
                text = stringResource(Res.string.zen_filter_active_count, activeCount),
                style = MaterialTheme.typography.labelMedium.tabularNums(),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        if (onReset != null) {
            Text(
                modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .clickable(onClick = onReset)
                    .padding(horizontal = ContentMarginHalf, vertical = 4.dp),
                text = stringResource(Res.string.zen_filter_reset),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ZenFilterSheetFooter(
    activeCount: Int,
    applyLabel: String,
    onReset: (() -> Unit)?,
    onApply: () -> Unit,
) {
    val effectiveApplyLabel = if (activeCount > 0) {
        stringResource(Res.string.zen_filter_apply_count, activeCount)
    } else {
        applyLabel
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = ContentMargin)
            .padding(top = 4.dp, bottom = ContentMarginHalf + 4.dp),
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf + 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onReset != null) {
            OutlinedButton(
                modifier = Modifier
                    .widthIn(min = 92.dp)
                    .height(SheetActionButtonHeight),
                onClick = onReset,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                contentPadding = PaddingValues(horizontal = ContentMargin + 4.dp),
            ) {
                Text(
                    text = stringResource(Res.string.zen_filter_reset),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }
        Button(
            modifier = Modifier
                .weight(1f)
                .height(SheetActionButtonHeight),
            onClick = onApply,
            shape = MaterialTheme.shapes.medium,
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 0.dp,
                pressedElevation = 0.dp,
                focusedElevation = 0.dp,
                hoveredElevation = 0.dp,
            ),
        ) {
            Text(
                text = effectiveApplyLabel,
                style = MaterialTheme.typography.labelLarge.tabularNums(),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

/**
 * 筛选面板内的开放式选项胶囊，用于面板内部所有单选、多选、方向与预设按钮。
 *
 * 未选中采用无边框 `surfaceContainerHigh` 柔和底色，选中采用 `primaryContainer` 底色与 `primary` 文字，
 * 避免霓虹描边与字重变化导致的视觉噪点与宽度跳动。
 *
 * @param label 选项文案。
 * @param selected 当前是否处于选中状态。
 * @param onClick 点击回调。
 * @param modifier 外部修饰符。
 * @param secondaryLabel 可选次级等宽信息（如标签计数），以较低透明度展示。
 * @param trailingIcon 可选后置图标资源。
 * @param trailingIconRotation 后置图标旋转角度（如升降序箭头）。
 * @param useTabularNums 主文案是否启用等宽数字排版。
 * @param height 控件高度。
 * @param horizontalPadding 水平内边距。
 */
@Composable
internal fun ZenSheetOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    secondaryLabel: String? = null,
    trailingIcon: DrawableResource? = null,
    trailingIconRotation: Float = 0f,
    useTabularNums: Boolean = false,
    height: Dp = 36.dp,
    horizontalPadding: Dp = 14.dp,
) {
    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = effectsSpec,
        label = "ZenSheetOptionPillBg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = effectsSpec,
        label = "ZenSheetOptionPillFg",
    )
    val textStyle = if (useTabularNums) {
        MaterialTheme.typography.labelMedium.tabularNums()
    } else {
        MaterialTheme.typography.labelMedium
    }

    Row(
        modifier = modifier
            .height(height)
            .clip(MaterialTheme.shapes.small)
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(
                start = horizontalPadding,
                end = if (trailingIcon != null) horizontalPadding - 2.dp else horizontalPadding,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
    ) {
        Text(
            text = label,
            style = textStyle,
            fontWeight = FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (!secondaryLabel.isNullOrEmpty()) {
            Text(
                text = secondaryLabel,
                style = MaterialTheme.typography.labelSmall.tabularNums(),
                color = contentColor.copy(alpha = 0.64f),
                maxLines = 1,
            )
        }
        if (trailingIcon != null) {
            Icon(
                modifier = Modifier
                    .size(15.dp)
                    .rotate(trailingIconRotation),
                imageVector = vectorResource(trailingIcon),
                contentDescription = null,
                tint = contentColor,
            )
        }
    }
}

/**
 * 筛选面板内的分组区块，提供统一标题节奏和可选右侧操作位。
 *
 * @param title 分组标题文案。
 * @param modifier 外部修饰符。
 * @param trailing 标题行右侧可选插槽（如“展开更多”）。
 * @param content 分组内容。
 */
@Composable
fun ZenFilterSection(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf + 4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.weight(1f))
            trailing?.invoke()
        }
        content()
    }
}

/**
 * 无边框柔和色调的流式单选胶囊组。
 *
 * @param options 可选项列表。
 * @param selected 当前选中的值。
 * @param onSelect 点击选中回调。
 * @param modifier 外部修饰符。
 */
@Composable
fun <T> ZenFilterChipGroup(
    options: SerializeList<ComposeZenOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        options.fastForEach { option ->
            ZenSheetOptionPill(
                label = option.label,
                selected = option.value == selected,
                onClick = { onSelect(option.value) },
            )
        }
    }
}

/**
 * 视图模式选择分组，直接包装 [ZenViewModeSegmentedPicker]。
 *
 * @param viewMode 当前视图模式值，见 [ZenViewMode]。
 * @param onViewModeChange 切换视图模式回调。
 * @param modifier 外部修饰符。
 */
@Composable
fun ZenFilterViewModeSection(
    viewMode: Int,
    onViewModeChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    ZenFilterSection(
        title = stringResource(Res.string.zen_view_mode),
        modifier = modifier,
    ) {
        ZenViewModeSegmentedPicker(
            viewMode = viewMode,
            onViewModeChange = onViewModeChange,
        )
    }
}

/**
 * 排序方向双态选择分组（降序 / 升序）。
 *
 * @param isAscending 当前是否为升序。
 * @param onChangeAscending 切换方向回调，参数为目标是否升序。
 * @param modifier 外部修饰符。
 */
@Composable
fun ZenFilterSortDirectionSection(
    isAscending: Boolean,
    onChangeAscending: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    ZenFilterSection(
        title = stringResource(Res.string.zen_filter_sort_direction),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            ZenDirectionPill(
                modifier = Modifier.weight(1f),
                label = stringResource(Res.string.zen_filter_sort_desc),
                ascendingArrow = false,
                selected = !isAscending,
                onClick = { onChangeAscending(false) },
            )
            ZenDirectionPill(
                modifier = Modifier.weight(1f),
                label = stringResource(Res.string.zen_filter_sort_asc),
                ascendingArrow = true,
                selected = isAscending,
                onClick = { onChangeAscending(true) },
            )
        }
    }
}

/**
 * 评分与吐槽筛选分组，支持全部、未评分、最低分档位及“仅看有吐槽”。
 *
 * @param minRating 当前最低评分筛选值（0 表示不限）。
 * @param unratedOnly 是否仅看未评分条目。
 * @param hasCommentOnly 是否仅看有吐槽条目。
 * @param onSelectMinRating 选择最低评分阈值回调（点击“全部”传入 0）。
 * @param onToggleUnratedOnly 切换“未评分”回调。
 * @param onToggleHasCommentOnly 切换“仅看有吐槽”回调；为 null 时隐藏该胶囊。
 * @param modifier 外部修饰符。
 * @param thresholds 可选最低分阈值列表，默认 6/7/8/9。
 */
@Composable
fun ZenFilterRatingSection(
    minRating: Int,
    unratedOnly: Boolean,
    onSelectMinRating: (Int) -> Unit,
    onToggleUnratedOnly: () -> Unit,
    modifier: Modifier = Modifier,
    hasCommentOnly: Boolean = false,
    onToggleHasCommentOnly: (() -> Unit)? = null,
    thresholds: SerializeList<Int> = DefaultRatingThresholds,
) {
    ZenFilterSection(
        title = stringResource(Res.string.zen_filter_rating),
        modifier = modifier,
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            ZenSheetOptionPill(
                label = stringResource(Res.string.zen_filter_rating_all),
                selected = !unratedOnly && minRating <= 0,
                onClick = { onSelectMinRating(0) },
            )
            ZenSheetOptionPill(
                label = stringResource(Res.string.zen_filter_rating_unrated),
                selected = unratedOnly,
                onClick = onToggleUnratedOnly,
            )
            thresholds.fastForEach { threshold ->
                val selected = !unratedOnly && minRating == threshold
                ZenSheetOptionPill(
                    label = stringResource(Res.string.zen_filter_rating_gte, threshold),
                    selected = selected,
                    onClick = { onSelectMinRating(if (selected) 0 else threshold) },
                    useTabularNums = true,
                )
            }
            if (onToggleHasCommentOnly != null) {
                ZenSheetOptionPill(
                    label = stringResource(Res.string.zen_filter_has_comment),
                    selected = hasCommentOnly,
                    onClick = onToggleHasCommentOnly,
                )
            }
        }
    }
}

/**
 * 可展开的多选标签筛选分组，支持弱化展示标签计数。
 *
 * @param tags 可选标签列表。
 * @param selectedTags 当前已选中的标签名集合。
 * @param onToggleTag 点击切换标签选中状态回调。
 * @param modifier 外部修饰符。
 * @param initialVisibleCount 默认折叠态展示的标签数量上限。
 */
@Composable
fun ZenFilterTagSection(
    tags: SerializeList<ComposeZenTagOption>,
    selectedTags: Set<String>,
    onToggleTag: (String) -> Unit,
    modifier: Modifier = Modifier,
    initialVisibleCount: Int = 12,
) {
    if (tags.isEmpty()) return

    var expanded by remember { mutableStateOf(false) }
    val hasOverflow = tags.size > initialVisibleCount
    val visibleTags = remember(tags, expanded, initialVisibleCount) {
        if (expanded || !hasOverflow) tags else tags.take(initialVisibleCount)
    }

    ZenFilterSection(
        title = stringResource(Res.string.zen_filter_tags),
        modifier = modifier,
        trailing = if (hasOverflow) {
            {
                Text(
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .clickable { expanded = !expanded }
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    text = stringResource(
                        if (expanded) Res.string.zen_filter_tags_less else Res.string.zen_filter_tags_more
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        } else {
            null
        },
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            visibleTags.forEach { tag ->
                ZenSheetOptionPill(
                    label = tag.name,
                    secondaryLabel = tag.count.takeIf { it > 0 }?.toString(),
                    selected = tag.name in selectedTags,
                    onClick = { onToggleTag(tag.name) },
                )
            }
        }
    }
}

/**
 * 筛选面板内的开放式开关行，直接置于面板底色上避免嵌套卡片盒感。
 *
 * @param label 开关说明文案。
 * @param checked 当前开关状态。
 * @param onCheckedChange 状态变更回调。
 * @param modifier 外部修饰符。
 */
@Composable
fun ZenFilterToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        Text(
            modifier = Modifier.weight(1f),
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}

@Composable
private fun ZenDirectionPill(
    label: String,
    ascendingArrow: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ZenSheetOptionPill(
        label = label,
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        trailingIcon = Res.drawable.ic_arrow_down,
        trailingIconRotation = if (ascendingArrow) 180f else 0f,
        height = 40.dp,
    )
}

/**
 * 自适应折行的无边框色调选项组，使用 [FlowRow] 与 [ZenSheetOptionPill] 避免窄屏右缘裁切。
 *
 * @param options 可选项列表。
 * @param selected 当前选中的值。
 * @param onSelect 点击选中回调。
 * @param modifier 外部修饰符。
 */
@Composable
fun <T> ZenFilterScrollChipRow(
    options: SerializeList<ComposeZenOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        options.fastForEach { option ->
            ZenSheetOptionPill(
                label = option.label,
                selected = option.value == selected,
                onClick = { onSelect(option.value) },
            )
        }
    }
}

/**
 * 简洁无边框分段单选条（适合 2~4 个互斥项，如标签类型切换）。
 *
 * @param options 可选项列表。
 * @param selected 当前选中的值。
 * @param onSelect 选中回调。
 * @param modifier 外部修饰符。
 */
@Composable
fun <T> ZenFilterSegmentedChoiceRow(
    options: SerializeList<ComposeZenOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        options.fastForEach { option ->
            val isSelected = option.value == selected
            val segBg by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    Color.Transparent
                },
                animationSpec = effectsSpec,
                label = "ZenFilterSegmentBg",
            )
            val segFg by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = effectsSpec,
                label = "ZenFilterSegmentFg",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(segBg)
                    .clickable { onSelect(option.value) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = option.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = segFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * 无边框圆角输入条，替代厚重描边的 `OutlinedTextField`。
 *
 * @param value 当前输入文本。
 * @param onValueChange 文本变更回调。
 * @param placeholder 占位文案。
 * @param modifier 外部修饰符。
 * @param imeAction 软键盘动作类型。
 * @param onImeAction 软键盘动作回调。
 * @param trailingLabel 可选右侧内联操作文案（如“添加”）。
 * @param onTrailingClick 右侧内联操作点击回调。
 */
@Composable
fun ZenFilterTextPill(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: (() -> Unit)? = null,
    trailingLabel: String? = null,
    onTrailingClick: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(start = 14.dp, end = ContentMarginHalf),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                modifier = Modifier.fillMaxWidth(),
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = imeAction),
                keyboardActions = KeyboardActions(
                    onDone = { onImeAction?.invoke() },
                    onSearch = { onImeAction?.invoke() },
                ),
            )
        }
        if (value.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(MaterialTheme.shapes.small)
                    .clickable { onValueChange("") },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    modifier = Modifier.size(15.dp),
                    imageVector = vectorResource(Res.drawable.ic_action_close),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (!trailingLabel.isNullOrBlank() && onTrailingClick != null) {
            val enabled = value.isNotBlank()
            Box(
                modifier = Modifier
                    .height(30.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(
                        if (enabled) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            Color.Transparent
                        }
                    )
                    .clickable(enabled = enabled, onClick = onTrailingClick)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = trailingLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (enabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.52f)
                    },
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * 开放式可折叠高级/显示设置分组，去除卡片外壳并仅以细微顶部发丝线分隔。
 *
 * @param title 折叠区标题。
 * @param modifier 外部修饰符。
 * @param initiallyExpanded 初始是否展开。
 * @param summary 折叠态右侧简短状态提示（可选）。
 * @param content 展开后显示的内容。
 */
@Composable
fun ZenFilterCollapsibleSection(
    title: String,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false,
    summary: String = "",
    content: @Composable ColumnScope.() -> Unit,
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "zenCollapsibleArrow",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.small)
                .clickable { expanded = !expanded }
                .padding(top = ContentMarginHalf + 6.dp, bottom = ContentMarginHalf),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            Text(
                modifier = Modifier.weight(1f),
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (summary.isNotBlank() && !expanded) {
                Text(
                    text = summary,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                modifier = Modifier
                    .size(18.dp)
                    .rotate(arrowRotation),
                imageVector = vectorResource(Res.drawable.ic_action_arrow_drop_down),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = ContentMarginHalf),
                verticalArrangement = Arrangement.spacedBy(ContentMargin),
                content = content,
            )
        }
    }
}
