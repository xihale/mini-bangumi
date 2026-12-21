package top.xihale.bangumi.mini.shared.ui.view.zen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.ic_action_arrow_drop_down
import top.xihale.bangumi.mini.core_resource.resources.ic_action_article
import top.xihale.bangumi.mini.core_resource.resources.ic_action_close
import top.xihale.bangumi.mini.core_resource.resources.ic_action_grid_view
import top.xihale.bangumi.mini.core_resource.resources.ic_action_line_style
import top.xihale.bangumi.mini.core_resource.resources.ic_action_search
import top.xihale.bangumi.mini.core_resource.resources.ic_arrow_down
import top.xihale.bangumi.mini.core_resource.resources.ic_filter
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_button
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_clear_all
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_sort_asc
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_sort_desc
import top.xihale.bangumi.mini.core_resource.resources.zen_result_count
import top.xihale.bangumi.mini.core_resource.resources.zen_search_placeholder
import top.xihale.bangumi.mini.core_resource.resources.zen_view_mode_detailed
import top.xihale.bangumi.mini.core_resource.resources.zen_view_mode_grid
import top.xihale.bangumi.mini.core_resource.resources.zen_view_mode_minimal
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums

/**
 * 列表视图模式原始整型常量，用于与外部业务类型解耦并在组件层保持零魔法值。
 */
object ZenViewMode {
    /** 极简无边框列表（默认）。 */
    const val MINIMAL = 0

    /** 海报墙网格视图。 */
    const val GRID = 1

    /** 详细卡片列表视图。 */
    const val DETAILED = 2

    /**
     * 按 `极简 -> 海报 -> 详细 -> 极简` 顺序循环切换到下一个视图模式。
     *
     * @param current 当前视图模式值。
     */
    fun next(current: Int): Int = when (current) {
        MINIMAL -> GRID
        GRID -> DETAILED
        else -> MINIMAL
    }
}

/**
 * 筛选工具栏中当前已激活筛选条件的展示项模型。
 *
 * @param key 唯一标识，用于点击移除回调定位对应条件。
 * @param label 展示文案，例如“评分 ≥8 分”或“#原创”。
 */
@Immutable
data class ComposeZenActiveFilter(
    val key: String,
    val label: String,
)

private val ToolbarPillHeight = ZenControlDefaults.Height
private val ToolbarHairlineBorderWidth = 0.5.dp
private val ToolbarIconSize = 18.dp
private val ToolbarBadgeSize = 14.dp
private const val ToolbarActivePrimaryBorderAlpha = 0.35f
private const val ToolbarPlaceholderAlpha = 0.78f

/**
 * 无边框 OLED-Zen 风格的单行筛选工具栏。
 *
 * 收起态依次展示：列表内搜索按钮、带激活计数角的筛选按钮、排序文案 + 升降序箭头、视图切换按钮；
 * 展开搜索时平滑切换为全宽输入框，激活非默认筛选条件时在下方渐显可一键清除的胶囊条。
 *
 * @param viewMode 当前视图模式，取值见 [ZenViewMode]。
 * @param onViewModeChange 切换视图模式回调。
 * @param modifier 外部修饰符。
 * @param contentPadding 工具栏水平/垂直内边距。
 * @param searchQuery 当前搜索关键词。
 * @param onSearchQueryChange 搜索关键词变更回调。
 * @param searchPlaceholder 搜索输入框占位文案。
 * @param searchEnabled 是否显示列表内搜索入口。
 * @param activeFilterCount 当前已激活的筛选条件数量（大于 0 时高亮筛选按钮并显示角标）。
 * @param onFilterClick 点击筛选按钮回调，通常用于打开 [ZenFilterSheet]。
 * @param sortLabel 当前排序字段文案，为 blank 时隐藏排序胶囊。
 * @param sortAscending 当前是否为升序排列。
 * @param onSortClick 点击排序文案区域回调（如打开排序选择或筛选面板）。
 * @param onToggleSortDirection 点击排序箭头切换升降序回调；为 null 时隐藏箭头按钮。
 * @param activeFilters 下方活跃筛选胶囊条展示的数据，为空时不占高度。
 * @param onRemoveActiveFilter 移除单个活跃筛选条件回调。
 * @param onClearAllFilters 一键清除所有活跃筛选条件回调。
 * @param resultCount 可选的结果总数，显示在活跃筛选条最右侧或搜索态旁。
 * @param leadingContent 可选的前置扩展槽位（置于标准控件之前）。
 */
@Composable
fun ZenFilterToolbar(
    viewMode: Int,
    onViewModeChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(
        horizontal = ContentMargin,
        vertical = ContentMarginHalf,
    ),
    searchQuery: String = "",
    onSearchQueryChange: ((String) -> Unit)? = null,
    searchPlaceholder: String = stringResource(Res.string.zen_search_placeholder),
    searchEnabled: Boolean = onSearchQueryChange != null,
    activeFilterCount: Int = 0,
    onFilterClick: (() -> Unit)? = null,
    sortLabel: String = "",
    sortAscending: Boolean = false,
    onSortClick: (() -> Unit)? = null,
    onToggleSortDirection: (() -> Unit)? = null,
    sortMenuOptions: SerializeList<ComposeZenOption<String>> = persistentListOf(),
    selectedSortKey: String? = null,
    onSelectSortOption: ((String) -> Unit)? = null,
    activeFilters: SerializeList<ComposeZenActiveFilter> = persistentListOf(),
    onRemoveActiveFilter: ((String) -> Unit)? = null,
    onClearAllFilters: (() -> Unit)? = null,
    resultCount: Int? = null,
    leadingContent: (@Composable () -> Unit)? = null,
) {
    val showInlineSearch = searchEnabled && onSearchQueryChange != null

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        if (showInlineSearch) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                leadingContent?.invoke()

                ZenInlineSearchField(
                    modifier = Modifier.weight(1f),
                    query = searchQuery,
                    placeholder = searchPlaceholder,
                    onQueryChange = onSearchQueryChange,
                    onClear = { onSearchQueryChange("") },
                )

                if (sortLabel.isNotBlank()) {
                    ZenSortPill(
                        label = sortLabel,
                        ascending = sortAscending,
                        onLabelClick = onSortClick ?: onFilterClick,
                        onToggleDirection = onToggleSortDirection,
                        sortMenuOptions = sortMenuOptions,
                        selectedSortKey = selectedSortKey,
                        onSelectSortOption = onSelectSortOption,
                    )
                }

                if (onFilterClick != null) {
                    ZenToolbarFilterIconButton(
                        activeCount = activeFilterCount,
                        onClick = onFilterClick,
                    )
                }

                ZenViewModeToggle(
                    viewMode = viewMode,
                    onViewModeChange = onViewModeChange,
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    leadingContent?.invoke()

                    if (onFilterClick != null) {
                        ZenFilterTriggerPill(
                            activeCount = activeFilterCount,
                            onClick = onFilterClick,
                        )
                    }

                    if (sortLabel.isNotBlank()) {
                        ZenSortPill(
                            modifier = Modifier.weight(1f, fill = false),
                            label = sortLabel,
                            ascending = sortAscending,
                            onLabelClick = onSortClick ?: onFilterClick,
                            onToggleDirection = onToggleSortDirection,
                            sortMenuOptions = sortMenuOptions,
                            selectedSortKey = selectedSortKey,
                            onSelectSortOption = onSelectSortOption,
                        )
                    }
                }

                if (resultCount != null && activeFilters.isEmpty() && sortLabel.isBlank()) {
                    Text(
                        text = stringResource(Res.string.zen_result_count, resultCount),
                        style = MaterialTheme.typography.labelMedium.tabularNums(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }

                ZenViewModeToggle(
                    viewMode = viewMode,
                    onViewModeChange = onViewModeChange,
                )
            }
        }

        AnimatedVisibility(
            visible = activeFilters.isNotEmpty(),
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            ZenActiveFiltersStrip(
                activeFilters = activeFilters,
                resultCount = resultCount,
                onRemove = onRemoveActiveFilter,
                onClearAll = onClearAllFilters,
            )
        }
    }
}

/**
 * 视图模式循环切换胶囊按钮，按 `极简 -> 海报 -> 详细` 依次切换。
 *
 * @param viewMode 当前视图模式值，见 [ZenViewMode]。
 * @param onViewModeChange 切换后的回调，参数为目标视图模式值。
 * @param modifier 外部修饰符。
 * @param showLabel 是否在图标旁显示简短视图模式文案。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ZenViewModeToggle(
    viewMode: Int,
    onViewModeChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    showLabel: Boolean = false,
) {
    val icon = zenViewModeIcon(viewMode)
    val label = zenViewModeLabel(viewMode)
    val minimalLabel = zenViewModeLabel(ZenViewMode.MINIMAL)
    val gridLabel = zenViewModeLabel(ZenViewMode.GRID)
    val detailedLabel = zenViewModeLabel(ZenViewMode.DETAILED)
    val modeOptions = remember(minimalLabel, gridLabel, detailedLabel) {
        persistentListOf(
            ComposeZenOption(ZenViewMode.MINIMAL, minimalLabel),
            ComposeZenOption(ZenViewMode.GRID, gridLabel),
            ComposeZenOption(ZenViewMode.DETAILED, detailedLabel),
        )
    }
    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()

    ZenQuickScrubPicker(
        modifier = modifier,
        options = modeOptions,
        selected = viewMode,
        onSelect = onViewModeChange,
        contentDescription = label,
        alignEnd = true,
        cardWidth = 148.dp,
        iconProvider = { zenViewModeIcon(it) },
        onTap = { onViewModeChange(ZenViewMode.next(viewMode)) },
    ) { _, expanded ->
        val bgColor by animateColorAsState(
            targetValue = when {
                expanded -> MaterialTheme.colorScheme.surfaceContainerLow
                showLabel -> MaterialTheme.colorScheme.surfaceContainerLow
                else -> Color.Transparent
            },
            animationSpec = effectsSpec,
            label = "zenViewModeBg",
        )
        val borderColor by animateColorAsState(
            targetValue = when {
                expanded -> ZenControlDefaults.activeBorderColor()
                showLabel -> ZenControlDefaults.borderColor()
                else -> Color.Transparent
            },
            animationSpec = effectsSpec,
            label = "zenViewModeBorder",
        )
        val tintColor by animateColorAsState(
            targetValue = if (expanded) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            animationSpec = effectsSpec,
            label = "zenViewModeTint",
        )
        val controlShape = ZenControlDefaults.shape()
        Row(
            modifier = Modifier
                .height(ToolbarPillHeight)
                .clip(controlShape)
                .background(bgColor)
                .border(
                    width = ZenControlDefaults.BorderWidth,
                    color = borderColor,
                    shape = controlShape,
                )
                .padding(horizontal = if (showLabel) 12.dp else 0.dp)
                .defaultMinSize(minWidth = ToolbarPillHeight),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedContent(
                targetState = icon,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "zenViewModeIcon",
            ) { targetIcon ->
                Icon(
                    modifier = Modifier.size(ToolbarIconSize),
                    imageVector = vectorResource(targetIcon),
                    contentDescription = label,
                    tint = tintColor,
                )
            }
            if (showLabel) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
                    color = if (expanded) {
                        MaterialTheme.colorScheme.onSurface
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
 * 三段式视图模式选择器，适用于筛选面板或宽屏工具栏中直接点选 `极简 / 海报 / 详细`。
 *
 * @param viewMode 当前视图模式值，见 [ZenViewMode]。
 * @param onViewModeChange 选中某个视图模式时的回调。
 * @param modifier 外部修饰符。
 */
@Composable
fun ZenViewModeSegmentedPicker(
    viewMode: Int,
    onViewModeChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val modes = remember {
        listOf(ZenViewMode.MINIMAL, ZenViewMode.GRID, ZenViewMode.DETAILED)
    }

    val controlShape = ZenControlDefaults.shape()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(controlShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(
                width = ZenControlDefaults.BorderWidth,
                color = ZenControlDefaults.borderColor(),
                shape = controlShape,
            )
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        modes.fastForEach { mode ->
            val selected = mode == viewMode
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(
                        if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            Color.Transparent
                        }
                    )
                    .clickable { onViewModeChange(mode) },
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    modifier = Modifier.size(16.dp),
                    imageVector = vectorResource(zenViewModeIcon(mode)),
                    contentDescription = null,
                    tint = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                Text(
                    text = zenViewModeLabel(mode),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ZenInlineSearchField(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    var isFocused by remember { mutableStateOf(false) }
    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
    val borderColor by animateColorAsState(
        targetValue = if (isFocused || query.isNotBlank()) {
            ZenControlDefaults.activeBorderColor()
        } else {
            ZenControlDefaults.borderColor()
        },
        animationSpec = effectsSpec,
        label = "zenSearchBorder",
    )
    val clearAlpha by animateFloatAsState(
        targetValue = if (query.isNotEmpty()) 1f else 0f,
        label = "zenSearchClearAlpha",
    )
    val controlShape = ZenControlDefaults.shape()

    Row(
        modifier = modifier
            .height(ToolbarPillHeight)
            .clip(controlShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(
                width = ZenControlDefaults.BorderWidth,
                color = borderColor,
                shape = controlShape,
            )
            .padding(start = ContentMarginHalf + 2.dp, end = ContentMarginHalf / 2),
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            modifier = Modifier.size(16.dp),
            imageVector = vectorResource(Res.drawable.ic_action_search),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = ToolbarPlaceholderAlpha),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isFocused = it.isFocused },
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = { keyboardController?.hide() },
                ),
            )
        }
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .graphicsLayer { alpha = clearAlpha }
                .clickable(enabled = query.isNotEmpty(), onClick = onClear),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                modifier = Modifier.size(14.dp),
                imageVector = vectorResource(Res.drawable.ic_action_close),
                contentDescription = stringResource(Res.string.zen_filter_clear_all),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * 轻量无边框图标筛选按钮，与安静搜索框和视图切换按钮保持一致的视觉权重；
 * 激活计数徽标采用叠加定位，避免筛选数量变化触发布局偏移。
 *
 * @param activeCount 当前生效的筛选条件数量。
 * @param onClick 点击打开筛选面板回调。
 */
@Composable
private fun ZenToolbarFilterIconButton(
    activeCount: Int,
    onClick: () -> Unit,
) {
    val hasActive = activeCount > 0
    Box(
        modifier = Modifier
            .size(ToolbarPillHeight)
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            modifier = Modifier.size(ToolbarIconSize),
            imageVector = vectorResource(Res.drawable.ic_filter),
            contentDescription = stringResource(Res.string.zen_filter_button),
            tint = if (hasActive) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        if (hasActive) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 3.dp, end = 2.dp)
                    .defaultMinSize(minWidth = ToolbarBadgeSize, minHeight = ToolbarBadgeSize)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                    .padding(horizontal = 3.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = activeCount.toString(),
                    style = MaterialTheme.typography.labelSmall.tabularNums().copy(
                        fontWeight = FontWeight.Medium,
                    ),
                    color = MaterialTheme.colorScheme.onPrimary,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * 筛选抽屉触发按钮（用于未显示内联搜索框的工具栏场景），锁定恒定描边宽度与字重避免点击抖动。
 *
 * @param activeCount 当前生效的筛选条件数量。
 * @param onClick 点击打开筛选面板回调。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ZenFilterTriggerPill(
    activeCount: Int,
    onClick: () -> Unit,
) {
    val selected = activeCount > 0
    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = effectsSpec,
        label = "zenFilterTriggerBg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = effectsSpec,
        label = "zenFilterTriggerFg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = ToolbarActivePrimaryBorderAlpha)
        } else {
            ZenControlDefaults.borderColor()
        },
        animationSpec = effectsSpec,
        label = "zenFilterTriggerBorder",
    )
    val controlShape = ZenControlDefaults.shape()

    Row(
        modifier = Modifier
            .height(ToolbarPillHeight)
            .clip(controlShape)
            .background(bgColor)
            .border(
                width = ZenControlDefaults.BorderWidth,
                color = borderColor,
                shape = controlShape,
            )
            .clickable(onClick = onClick)
            .padding(
                start = ContentMarginHalf + 2.dp,
                end = if (selected) ContentMarginHalf else ContentMarginHalf + 4.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
    ) {
        Icon(
            modifier = Modifier.size(15.dp),
            imageVector = vectorResource(Res.drawable.ic_filter),
            contentDescription = null,
            tint = contentColor,
        )
        Text(
            text = stringResource(Res.string.zen_filter_button),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (selected) {
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = activeCount.toString(),
                    style = MaterialTheme.typography.labelSmall.tabularNums().copy(
                        fontWeight = FontWeight.Medium,
                    ),
                    color = MaterialTheme.colorScheme.onPrimary,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * 排序字段与升降序组合胶囊，清晰区分左侧排序字段切换与右侧方向翻转按钮。
 *
 * @param label 当前排序字段文案。
 * @param ascending 当前是否为升序。
 * @param onLabelClick 点击左侧排序字段文案的回调。
 * @param onToggleDirection 点击右侧升降序箭头按钮的回调；为 `null` 时仅展示下拉菜单指示。
 * @param sortMenuOptions 可选快捷磁吸排序选项列表。
 * @param selectedSortKey 当前选中的排序键。
 * @param onSelectSortOption 选中排序选项回调。
 * @param modifier 外部修饰符。
 */
@Composable
private fun ZenSortPill(
    label: String,
    ascending: Boolean,
    onLabelClick: (() -> Unit)?,
    onToggleDirection: (() -> Unit)?,
    sortMenuOptions: SerializeList<ComposeZenOption<String>> = persistentListOf(),
    selectedSortKey: String? = null,
    onSelectSortOption: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val hasQuickMenu = sortMenuOptions.isNotEmpty() && onSelectSortOption != null
    val rotation by animateFloatAsState(
        targetValue = if (ascending) 180f else 0f,
        label = "zenSortArrowRotation",
    )
    val showInlineDropdownArrow = onToggleDirection == null && (hasQuickMenu || onLabelClick != null)

    val controlShape = ZenControlDefaults.shape()

    Row(
        modifier = modifier
            .height(ToolbarPillHeight)
            .clip(controlShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(
                width = ZenControlDefaults.BorderWidth,
                color = ZenControlDefaults.borderColor(),
                shape = controlShape,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (hasQuickMenu && onSelectSortOption != null) {
            val immutableSortOptions = remember(sortMenuOptions) {
                kotlinx.collections.immutable.persistentListOf<ComposeZenOption<String>>().addAll(sortMenuOptions)
            }
            ZenQuickScrubPicker(
                modifier = Modifier.weight(1f, fill = false),
                options = immutableSortOptions,
                selected = selectedSortKey.orEmpty(),
                onSelect = onSelectSortOption,
                contentDescription = label,
                alignEnd = true,
                cardWidth = 176.dp,
            ) { _, expanded ->
                Row(
                    modifier = Modifier
                        .height(ToolbarPillHeight)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(
                            if (expanded) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                            else Color.Transparent
                        )
                        .padding(
                            start = 12.dp,
                            end = if (onToggleDirection != null) 6.dp else 10.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.tabularNums().copy(
                            fontWeight = FontWeight.Normal,
                        ),
                        color = if (expanded) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = ZenControlDefaults.IdleContentAlpha)
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (showInlineDropdownArrow) {
                        Icon(
                            modifier = Modifier.size(16.dp),
                            imageVector = vectorResource(Res.drawable.ic_action_arrow_drop_down),
                            contentDescription = null,
                            tint = if (expanded) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clickable(enabled = onLabelClick != null) { onLabelClick?.invoke() }
                    .padding(
                        start = 12.dp,
                        end = if (onToggleDirection != null) 6.dp else 10.dp,
                        top = 6.dp,
                        bottom = 6.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.tabularNums().copy(
                        fontWeight = FontWeight.Normal,
                    ),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = ZenControlDefaults.IdleContentAlpha),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (showInlineDropdownArrow) {
                    Icon(
                        modifier = Modifier.size(16.dp),
                        imageVector = vectorResource(Res.drawable.ic_action_arrow_drop_down),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (onToggleDirection != null) {
            Box(
                modifier = Modifier
                    .width(ZenControlDefaults.DividerWidth)
                    .height(ZenControlDefaults.DividerHeight)
                    .background(ZenControlDefaults.borderColor()),
            )
            Box(
                modifier = Modifier
                    .height(ToolbarPillHeight)
                    .width(ZenControlDefaults.TrailingActionWidth)
                    .clickable(onClick = onToggleDirection),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    modifier = Modifier
                        .size(15.dp)
                        .rotate(rotation),
                    imageVector = vectorResource(Res.drawable.ic_arrow_down),
                    contentDescription = stringResource(
                        if (ascending) Res.string.zen_filter_sort_asc else Res.string.zen_filter_sort_desc
                    ),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * 活跃筛选条件横向胶囊条，支持单条清除与一键重置，结果计数采用等宽数字防止抖动。
 *
 * @param activeFilters 已激活筛选条件列表。
 * @param resultCount 可选筛选结果总数。
 * @param onRemove 移除单个条件的回调。
 * @param onClearAll 一键清除所有条件的回调。
 */
@Composable
private fun ZenActiveFiltersStrip(
    activeFilters: SerializeList<ComposeZenActiveFilter>,
    resultCount: Int?,
    onRemove: ((String) -> Unit)?,
    onClearAll: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (resultCount != null) {
            Text(
                text = stringResource(Res.string.zen_result_count, resultCount),
                style = MaterialTheme.typography.labelSmall.tabularNums(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        activeFilters.fastForEach { filter ->
            Row(
                modifier = Modifier
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.58f))
                    .border(
                        width = ToolbarHairlineBorderWidth,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                        shape = MaterialTheme.shapes.extraSmall,
                    )
                    .clickable(enabled = onRemove != null) { onRemove?.invoke(filter.key) }
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = filter.label,
                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                )
                if (onRemove != null) {
                    Icon(
                        modifier = Modifier.size(12.dp),
                        imageVector = vectorResource(Res.drawable.ic_action_close),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
        if (onClearAll != null && activeFilters.size > 1) {
            Text(
                modifier = Modifier
                    .clip(MaterialTheme.shapes.extraSmall)
                    .clickable(onClick = onClearAll)
                    .padding(horizontal = ContentMarginHalf, vertical = 4.dp),
                text = stringResource(Res.string.zen_filter_clear_all),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

private fun zenViewModeIcon(viewMode: Int): DrawableResource = when (viewMode) {
    ZenViewMode.GRID -> Res.drawable.ic_action_grid_view
    ZenViewMode.DETAILED -> Res.drawable.ic_action_article
    else -> Res.drawable.ic_action_line_style
}

@Composable
private fun zenViewModeLabel(viewMode: Int): String = stringResource(
    when (viewMode) {
        ZenViewMode.GRID -> Res.string.zen_view_mode_grid
        ZenViewMode.DETAILED -> Res.string.zen_view_mode_detailed
        else -> Res.string.zen_view_mode_minimal
    }
)
