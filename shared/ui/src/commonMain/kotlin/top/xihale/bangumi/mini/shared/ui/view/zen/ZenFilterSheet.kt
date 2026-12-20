@file:OptIn(ExperimentalMaterial3Api::class)

package top.xihale.bangumi.mini.shared.ui.view.zen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.ic_action_arrow_drop_down
import top.xihale.bangumi.mini.core_resource.resources.ic_action_close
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
import top.xihale.bangumi.mini.shared.ui.component.divider.BgmHorizontalDivider
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf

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

/**
 * 可复用的无边框 OLED-Zen 底部筛选面板容器。
 *
 * 通过插槽组合分组胶囊、评分过滤、标签选择与显示开关，供收藏页、用户页、条目浏览器及搜索页统一复用。
 *
 * @param onDismissRequest 关闭面板回调。
 * @param modifier 外部修饰符。
 * @param title 面板标题，默认“筛选与排序”。
 * @param activeCount 当前激活的筛选条件数量，大于 0 时在标题旁显示提示。
 * @param onReset 点击“重置”按钮回调；为 null 时隐藏重置按钮。
 * @param onApply 点击“应用”按钮回调；为 null 时仅展示关闭交互。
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
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = ContentMarginHalf + 4.dp, bottom = ContentMarginHalf)
                    .size(width = 36.dp, height = 4.dp)
                    .background(
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.36f),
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ContentMargin)
                    .padding(bottom = ContentMarginHalf),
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
                        modifier = Modifier
                            .background(
                                MaterialTheme.colorScheme.secondaryContainer,
                                MaterialTheme.shapes.small,
                            )
                            .padding(horizontal = ContentMarginHalf, vertical = 2.dp),
                        text = stringResource(Res.string.zen_filter_active_count, activeCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                if (onReset != null && onApply == null) {
                    TextButton(onClick = onReset) {
                        Text(text = stringResource(Res.string.zen_filter_reset))
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = ContentMargin)
                    .padding(top = 4.dp, bottom = ContentMargin),
                verticalArrangement = Arrangement.spacedBy(ContentMargin + 2.dp),
                content = content,
            )

            if (onApply != null) {
                BgmHorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ContentMargin, vertical = ContentMarginHalf + 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onReset != null) {
                        TextButton(
                            onClick = onReset,
                            shape = MaterialTheme.shapes.medium,
                        ) {
                            Text(
                                text = stringResource(Res.string.zen_filter_reset),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    val effectiveApplyLabel = if (activeCount > 0) {
                        stringResource(Res.string.zen_filter_apply_count, activeCount)
                    } else {
                        applyLabel
                    }
                    Button(
                        modifier = Modifier.height(42.dp),
                        onClick = onApply,
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Text(
                            modifier = Modifier.padding(horizontal = ContentMarginHalf),
                            text = effectiveApplyLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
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
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.weight(1f))
            trailing?.invoke()
        }
        content()
    }
}

/**
 * 无边框色调风格的流式单选胶囊组。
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
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2),
    ) {
        options.fastForEach { option ->
            val isSelected = option.value == selected
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(option.value) },
                border = null,
                shape = MaterialTheme.shapes.small,
                colors = zenFilterChipColors(),
                label = {
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                    )
                },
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
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2),
        ) {
            FilterChip(
                selected = !unratedOnly && minRating <= 0,
                onClick = { onSelectMinRating(0) },
                border = null,
                shape = MaterialTheme.shapes.small,
                colors = zenFilterChipColors(),
                label = { Text(stringResource(Res.string.zen_filter_rating_all)) },
            )
            FilterChip(
                selected = unratedOnly,
                onClick = onToggleUnratedOnly,
                border = null,
                shape = MaterialTheme.shapes.small,
                colors = zenFilterChipColors(),
                label = { Text(stringResource(Res.string.zen_filter_rating_unrated)) },
            )
            thresholds.fastForEach { threshold ->
                val selected = !unratedOnly && minRating == threshold
                FilterChip(
                    selected = selected,
                    onClick = { onSelectMinRating(if (selected) 0 else threshold) },
                    border = null,
                    shape = MaterialTheme.shapes.small,
                    colors = zenFilterChipColors(),
                    label = { Text(stringResource(Res.string.zen_filter_rating_gte, threshold)) },
                )
            }
            if (onToggleHasCommentOnly != null) {
                FilterChip(
                    selected = hasCommentOnly,
                    onClick = onToggleHasCommentOnly,
                    border = null,
                    shape = MaterialTheme.shapes.small,
                    colors = zenFilterChipColors(),
                    label = { Text(stringResource(Res.string.zen_filter_has_comment)) },
                )
            }
        }
    }
}

/**
 * 可展开的多选标签筛选分组，支持显示标签计数。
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
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2),
        ) {
            visibleTags.forEach { tag ->
                val selected = tag.name in selectedTags
                FilterChip(
                    selected = selected,
                    onClick = { onToggleTag(tag.name) },
                    border = null,
                    shape = MaterialTheme.shapes.small,
                    colors = zenFilterChipColors(),
                    label = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = tag.name,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                            )
                            if (tag.count > 0) {
                                Text(
                                    text = tag.count.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.72f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }
                    },
                )
            }
        }
    }
}

/**
 * 筛选面板内的无边框色调开关行，用于切换“显示排名”、“显示吐槽”等元信息。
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
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = ContentMarginHalf + 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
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
    Row(
        modifier = modifier
            .height(38.dp)
            .clip(MaterialTheme.shapes.small)
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                }
            )
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            modifier = Modifier
                .size(16.dp)
                .rotate(if (ascendingArrow) 180f else 0f),
            imageVector = vectorResource(Res.drawable.ic_action_arrow_drop_down),
            contentDescription = null,
            tint = if (selected) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            color = if (selected) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

/**
 * 单行横向滑动的无边框色调胶囊选择组，避免 5~7 项在手机屏宽下孤立折行。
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
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.fastForEach { option ->
            val isSelected = option.value == selected
            Box(
                modifier = Modifier
                    .height(34.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(
                        if (isSelected) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                    )
                    .clickable { onSelect(option.value) }
                    .padding(horizontal = ContentMarginHalf + 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = option.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * 紧凑无边框分段单选条（适合 2~4 个互斥项，如标签类型切换）。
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
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(
                        if (isSelected) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                    )
                    .clickable { onSelect(option.value) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = option.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * 无边框圆角输入胶囊，替代厚重描边的 `OutlinedTextField`。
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
            .height(40.dp)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(start = ContentMarginHalf + 4.dp, end = ContentMarginHalf),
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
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
                    .size(26.dp)
                    .clip(MaterialTheme.shapes.extraLarge)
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
            Box(
                modifier = Modifier
                    .height(28.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(
                        if (value.isNotBlank()) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                    )
                    .clickable(enabled = value.isNotBlank(), onClick = onTrailingClick)
                    .padding(horizontal = ContentMarginHalf + 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = trailingLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (value.isNotBlank()) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * 可折叠的高级/显示设置分组区块，默认收起低频选项以保持筛选抽屉首屏清爽。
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

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable { expanded = !expanded }
                .padding(horizontal = ContentMarginHalf + 4.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            Text(
                modifier = Modifier.weight(1f),
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (summary.isNotBlank() && !expanded) {
                Text(
                    text = summary,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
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
                    .padding(top = 2.dp),
                verticalArrangement = Arrangement.spacedBy(ContentMargin),
                content = content,
            )
        }
    }
}

@Composable
private fun zenFilterChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    labelColor = MaterialTheme.colorScheme.onSurface,
    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
)
