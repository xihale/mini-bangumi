package top.xihale.bangumi.mini.shared.ui.view.zen

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImagePainter
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.vectorResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.ic_action_image
import top.xihale.bangumi.mini.core_resource.resources.ic_action_keyboard_arrow_right
import top.xihale.bangumi.mini.core_resource.resources.ic_action_star
import top.xihale.bangumi.mini.core_resource.resources.ic_person
import top.xihale.bangumi.mini.shared.data.manager.shared.currentSettings
import top.xihale.bangumi.mini.shared.ui.platform.component.image.BlurImage
import top.xihale.bangumi.mini.shared.ui.component.image.StateImage
import top.xihale.bangumi.mini.shared.ui.component.scroll.LocalZenChromeState
import top.xihale.bangumi.mini.shared.ui.component.scroll.ZenCollapsibleHeader
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberEffectiveZenChromeState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenScrollSource
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.semanticColors
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums

/**
 * 无边框色阶区分的编辑风内容卡片容器。
 *
 * @param modifier 外部修饰符。
 * @param shape 卡片圆角，默认使用 `MaterialTheme.shapes.large`（14dp）。
 * @param containerColor 卡片底色，默认使用 `surfaceContainerLow`。
 * @param onClick 可选点击回调。
 * @param content 卡片内部内容。
 */
@Composable
fun ZenEditorialCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (onClick != null) {
        Surface(
            modifier = modifier,
            onClick = onClick,
            shape = shape,
            color = containerColor,
        ) {
            androidx.compose.foundation.layout.Column(content = content)
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
        ) {
            androidx.compose.foundation.layout.Column(content = content)
        }
    }
}

/**
 * 无遮挡 3:4 海报封面组件，确保动漫原画零角标遮挡。
 *
 * 当封面链接为空或加载失败时，自动展示与主题一致的柔和色调占位底框与图标，避免出现纯黑/纯灰空白块。
 *
 * @param model 图片地址或资源模型。
 * @param contentDescription 无障碍描述。
 * @param modifier 外部修饰符。
 * @param aspectRatio 宽高比，默认 `3f / 4f`（当同时指定 [width] 与 [height] 时忽略）。
 * @param shape 圆角形状，默认 `MaterialTheme.shapes.medium`（10dp）。
 * @param width 可选固定宽度。
 * @param height 可选固定高度。
 * @param onClick 可选点击回调。
 * @param onLongClick 可选长按回调。
 */
@Composable
fun ZenUnobstructedCover(
    model: Any?,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    aspectRatio: Float = 3f / 4f,
    shape: Shape = MaterialTheme.shapes.medium,
    width: Dp? = null,
    height: Dp? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val hasModel = when (model) {
        null -> false
        is String -> model.isNotBlank()
        else -> true
    }
    val containerModifier = modifier
        .let { if (width != null) it.width(width) else it }
        .let { if (height != null) it.height(height) else it }
        .let { if (width == null || height == null) it.aspectRatio(aspectRatio) else it }
        .clip(shape)
        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        .let {
            if (onClick != null || onLongClick != null) {
                it.combinedClickable(
                    onClick = { onClick?.invoke() },
                    onLongClick = onLongClick,
                )
            } else {
                it
            }
        }

    Box(
        modifier = containerModifier,
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            modifier = Modifier.size(22.dp),
            imageVector = vectorResource(Res.drawable.ic_action_image),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.34f),
        )
        if (hasModel) {
            StateImage(
                modifier = Modifier.fillMaxSize(),
                model = model,
                contentDescription = contentDescription,
                shape = shape,
                containerColor = Color.Transparent,
            )
        }
    }
}

/**
 * 统一的 Zen 胶囊高度常量。
 */
val ZenPillHeight: Dp = 34.dp

/**
 * 全应用统一的 Zen 描边选择器按钮与弹出菜单基础设计原语令牌。
 *
 * 将触发器按钮与下拉浮层卡片的高度、圆角、描边宽度、边框色与底色集中收敛于此处，
 * 确保触发按钮与其弹出的选择框在边框色阶、描边粗细与形状层级上严格统一，杜绝各组件散落硬编码。
 */
object ZenControlDefaults {
    /**
     * 常规选择器按钮统一高度。
     */
    val Height: Dp = 38.dp

    /**
     * 常规选择器按钮与弹出菜单统一描边宽度。
     */
    val BorderWidth: Dp = 1.dp

    /**
     * 常规选择器按钮水平内边距。
     */
    val HorizontalPadding: Dp
        @Composable get() = ContentMargin

    /**
     * 常规选择器按钮标签与尾随图标间距。
     */
    val ContentSpacing: Dp
        @Composable get() = ContentMarginHalf

    /**
     * 分体选择器按钮内部分隔线宽度。
     */
    val DividerWidth: Dp = 0.5.dp

    /**
     * 分体选择器按钮内部分隔线高度。
     */
    val DividerHeight: Dp = 14.dp

    /**
     * 分体选择器按钮右侧独立动作槽位固定宽度。
     */
    val TrailingActionWidth: Dp = 32.dp

    /**
     * 常规选择器按钮常态文字透明度。
     */
    const val IdleContentAlpha: Float = 0.85f

    /**
     * 常规选择器按钮按压/展开态边框透明度。
     */
    const val ActiveBorderAlpha: Float = 0.24f

    /**
     * 常规选择器按钮圆角形状，统一引用 `MaterialTheme.shapes.small`（10dp）。
     */
    @Composable
    fun shape(): Shape = MaterialTheme.shapes.small

    /**
     * 常规选择器按钮常态边框颜色，统一引用 `MaterialTheme.colorScheme.outlineVariant`。
     */
    @Composable
    fun borderColor(): Color = MaterialTheme.colorScheme.outlineVariant

    /**
     * 常规选择器按钮按压/展开态边框颜色。
     */
    @Composable
    fun activeBorderColor(): Color = MaterialTheme.colorScheme.onSurface.copy(alpha = ActiveBorderAlpha)

    /**
     * 弹出菜单卡片圆角形状，统一引用 `MaterialTheme.shapes.medium`（12dp）。
     */
    @Composable
    fun menuShape(): Shape = MaterialTheme.shapes.medium

    /**
     * 弹出菜单卡片背景色，统一引用 `MaterialTheme.colorScheme.surfaceContainerHigh`。
     */
    @Composable
    fun menuContainerColor(): Color = MaterialTheme.colorScheme.surfaceContainerHigh

    /**
     * 弹出菜单卡片边框颜色，与触发器常态边框颜色 [borderColor] 严格一致。
     */
    @Composable
    fun menuBorderColor(): Color = borderColor()
}

/**
 * 全应用统一的 Zen 描边选择器按钮基础原语。
 *
 * 锁定高度（[ZenControlDefaults.Height]）、描边宽度（[ZenControlDefaults.BorderWidth]）、
 * 字重（`FontWeight.Normal`）与 `1f` 缩放比例，交互态仅平滑过渡边框与文字颜色，确保零布局抖动。
 * 当 [onClick] 为 `null` 时不拦截点击事件，便于嵌套在自定义手势容器（如 [ZenQuickScrubPicker]）内使用。
 *
 * @param label 按钮标签文案。
 * @param onClick 点击回调；为 `null` 时不挂载 clickable。
 * @param modifier 外部修饰符。
 * @param active 是否处于按压或浮层展开态。
 * @param useTabularNums 文字是否启用等宽数字排版。
 * @param trailingIcon 可选后置图标资源。
 * @param trailingIconSize 后置图标尺寸。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ZenSelectorButton(
    label: String,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    useTabularNums: Boolean = false,
    trailingIcon: DrawableResource? = null,
    trailingIconSize: Dp = 18.dp,
) {
    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
    val controlShape = ZenControlDefaults.shape()
    val borderColor by animateColorAsState(
        targetValue = if (active) {
            ZenControlDefaults.activeBorderColor()
        } else {
            ZenControlDefaults.borderColor()
        },
        animationSpec = effectsSpec,
        label = "ZenSelectorButtonBorder",
    )
    val contentColor by animateColorAsState(
        targetValue = if (active) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = ZenControlDefaults.IdleContentAlpha)
        },
        animationSpec = effectsSpec,
        label = "ZenSelectorButtonContent",
    )
    val textStyle = if (useTabularNums) {
        MaterialTheme.typography.bodyMedium.tabularNums()
    } else {
        MaterialTheme.typography.bodyMedium
    }

    Row(
        modifier = modifier
            .height(ZenControlDefaults.Height)
            .clip(controlShape)
            .border(
                width = ZenControlDefaults.BorderWidth,
                color = borderColor,
                shape = controlShape,
            )
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(horizontal = ZenControlDefaults.HorizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ZenControlDefaults.ContentSpacing),
    ) {
        Text(
            text = label,
            style = textStyle.copy(fontWeight = FontWeight.Normal),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (trailingIcon != null) {
            Icon(
                modifier = Modifier.size(trailingIconSize),
                imageVector = vectorResource(trailingIcon),
                contentDescription = null,
                tint = contentColor,
            )
        }
    }
}

/**
 * 全应用统一的 Zen 分体描边选择器按钮基础原语。
 *
 * 将左侧主选择内容插槽与右侧固定宽度独立动作区（如排序升降序箭头）置于同一个锁定高度与描边宽度的容器内，
 * 中间以 [ZenControlDefaults.DividerWidth] 细线分隔，交互态仅过渡边框色，保持零布局抖动。
 *
 * @param trailingIcon 右侧独立动作槽位图标资源。
 * @param onTrailingClick 右侧独立动作槽位点击回调。
 * @param modifier 外部修饰符。
 * @param active 左侧主选择区是否处于按压或浮层展开态。
 * @param trailingContentDescription 右侧独立动作槽位无障碍描述。
 * @param trailingIconRotation 右侧图标旋转角度。
 * @param trailingIconSize 右侧图标尺寸。
 * @param leadingContent 左侧主选择区内容插槽。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ZenSplitSelectorButton(
    trailingIcon: DrawableResource,
    onTrailingClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    trailingContentDescription: String? = null,
    trailingIconRotation: Float = 0f,
    trailingIconSize: Dp = 15.dp,
    leadingContent: @Composable () -> Unit,
) {
    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
    val controlShape = ZenControlDefaults.shape()
    val borderColor by animateColorAsState(
        targetValue = if (active) {
            ZenControlDefaults.activeBorderColor()
        } else {
            ZenControlDefaults.borderColor()
        },
        animationSpec = effectsSpec,
        label = "ZenSplitSelectorButtonBorder",
    )

    Row(
        modifier = modifier
            .height(ZenControlDefaults.Height)
            .clip(controlShape)
            .border(
                width = ZenControlDefaults.BorderWidth,
                color = borderColor,
                shape = controlShape,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leadingContent()
        Box(
            modifier = Modifier
                .width(ZenControlDefaults.DividerWidth)
                .height(ZenControlDefaults.DividerHeight)
                .background(ZenControlDefaults.borderColor()),
        )
        Box(
            modifier = Modifier
                .width(ZenControlDefaults.TrailingActionWidth)
                .height(ZenControlDefaults.Height)
                .clickable(onClick = onTrailingClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                modifier = Modifier
                    .size(trailingIconSize)
                    .graphicsLayer { rotationZ = trailingIconRotation },
                imageVector = vectorResource(trailingIcon),
                contentDescription = trailingContentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * 全应用统一的可选编辑风矩形标签组件。
 *
 * 采用 `MaterialTheme.shapes.extraSmall`（4dp）克制圆角，`primaryContainer` 填充配合 `1dp` `primary` 描边表示选中态，
 * 未选中态使用轻底色与 `0.5dp` `outlineVariant` 细边框，并通过 `motionScheme.fastEffectsSpec()` 驱动柔和变色。
 * 当 [onClick] 为 `null` 时不拦截点击事件，便于嵌套在自定义手势容器内使用。
 *
 * @param label 标签文字。
 * @param selected 当前是否处于选中状态。
 * @param onClick 点击回调；为 `null` 时不挂载 clickable。
 * @param modifier 外部修饰符。
 * @param highlighted 可选次级高亮状态（如手势展开或已激活筛选）。
 * @param showActiveRing 是否显示外圈描边强调（如磁吸浮层展开时）。
 * @param leadingIcon 可选前置图标资源。
 * @param trailingIcon 可选后置图标资源。
 * @param trailingIconRotation 后置图标旋转角度（如升降序箭头）。
 * @param badgeCount 可选计数徽标，大于 0 时展示等宽数字角标。
 * @param useTabularNums 文字是否启用等宽数字排版。
 * @param height 标签高度，默认 [ZenPillHeight]。
 * @param horizontalPadding 水平内边距。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ZenSelectablePill(
    label: String,
    selected: Boolean,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    showActiveRing: Boolean = false,
    leadingIcon: DrawableResource? = null,
    trailingIcon: DrawableResource? = null,
    trailingIconRotation: Float = 0f,
    badgeCount: Int = 0,
    useTabularNums: Boolean = false,
    height: Dp = ZenPillHeight,
    horizontalPadding: Dp = 12.dp,
) {
    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
    val itemShape = MaterialTheme.shapes.extraSmall
    val bgColor by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.primaryContainer
            highlighted -> MaterialTheme.colorScheme.secondaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = effectsSpec,
        label = "ZenSelectablePillBg",
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.onPrimaryContainer
            highlighted -> MaterialTheme.colorScheme.onSecondaryContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = effectsSpec,
        label = "ZenSelectablePillFg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (showActiveRing || selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = effectsSpec,
        label = "ZenSelectablePillBorder",
    )

    val textStyle = if (useTabularNums) {
        MaterialTheme.typography.labelMedium.tabularNums()
    } else {
        MaterialTheme.typography.labelMedium
    }

    Row(
        modifier = modifier
            .height(height)
            .clip(itemShape)
            .background(bgColor)
            .border(
                width = if (showActiveRing || selected) 1.dp else 0.5.dp,
                color = borderColor,
                shape = itemShape,
            )
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(
                start = if (leadingIcon != null) 10.dp else horizontalPadding,
                end = if (trailingIcon != null || badgeCount > 0) 8.dp else horizontalPadding,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
    ) {
        if (leadingIcon != null) {
            Icon(
                modifier = Modifier.size(15.dp),
                imageVector = vectorResource(leadingIcon),
                contentDescription = null,
                tint = contentColor,
            )
        }
        Text(
            text = label,
            style = textStyle.copy(
                fontWeight = if (selected || highlighted) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = badgeCount.toString(),
                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimary,
                    maxLines = 1,
                )
            }
        }
        if (trailingIcon != null) {
            Icon(
                modifier = Modifier
                    .size(16.dp)
                    .rotate(trailingIconRotation),
                imageVector = vectorResource(trailingIcon),
                contentDescription = null,
                tint = contentColor,
            )
        }
    }
}

/**
 * 统一的连体分段选择条容器，采用外圆角细边框 + 内部竖直分割线的紧凑造型，
 * 适用于一组紧挨在一起的同类互斥选项（如收藏状态、视图模式、分类维度、线程切换等）。
 *
 * @param modifier 外部修饰符。
 * @param height 整体高度，默认 `38.dp`。
 * @param shape 外容器圆角形状，默认 `MaterialTheme.shapes.small`。
 * @param scrollable 是否允许横向滚动；为 `true` 时保留固定外框并在右侧显示渐隐提示。
 * @param content 分段内容，子项之间建议放置 [ZenSegmentedDivider]。
 */
@Composable
fun ZenSegmentedBar(
    modifier: Modifier = Modifier,
    height: Dp = 38.dp,
    shape: Shape = MaterialTheme.shapes.small,
    scrollable: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    if (scrollable) {
        val scrollState = rememberScrollState()
        Box(
            modifier = modifier
                .height(height)
                .clip(shape)
                .border(0.5.dp, borderColor, shape),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .clipToBounds()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        if (scrollState.canScrollForward) {
                            val fadeWidthPx = 16.dp.toPx()
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(Color.Black, Color.Transparent),
                                    startX = (size.width - fadeWidthPx).coerceAtLeast(0f),
                                    endX = size.width,
                                ),
                                blendMode = BlendMode.DstIn,
                            )
                        }
                    }
                    .horizontalScroll(scrollState),
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    } else {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .height(height)
                .clip(shape)
                .border(0.5.dp, borderColor, shape),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/**
 * [ZenSegmentedBar] 内部相邻分段之间的竖直分割线。
 *
 * @param modifier 外部修饰符。
 */
@Composable
fun ZenSegmentedDivider(
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .width(0.5.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.outlineVariant),
    )
}

/**
 * [ZenSegmentedBar] 中的单个连体分段按钮，与相邻选项无缝衔接，无额外间距。
 *
 * @param label 文案内容。
 * @param selected 当前是否选中。
 * @param onClick 点击回调；为 null 时由外层容器（如手势浮层）处理点击。
 * @param modifier 外部修饰符，等宽布局时可传入 `Modifier.weight(1f)`。
 * @param highlighted 次级高亮态（如手势展开预览）。
 * @param leadingIcon 可选前置图标资源。
 * @param trailingIcon 可选后置图标资源。
 * @param trailingIconRotation 后置图标旋转角度。
 * @param useTabularNums 是否启用等宽数字排版。
 * @param horizontalPadding 水平内边距。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ZenSegmentedItem(
    label: String,
    selected: Boolean,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    leadingIcon: DrawableResource? = null,
    trailingIcon: DrawableResource? = null,
    trailingIconRotation: Float = 0f,
    useTabularNums: Boolean = false,
    horizontalPadding: Dp = 12.dp,
) {
    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
    val bgColor by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
            highlighted -> MaterialTheme.colorScheme.secondaryContainer
            else -> Color.Transparent
        },
        animationSpec = effectsSpec,
        label = "ZenSegmentedItemBg",
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.onPrimaryContainer
            highlighted -> MaterialTheme.colorScheme.onSecondaryContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = effectsSpec,
        label = "ZenSegmentedItemFg",
    )
    val textStyle = if (useTabularNums) {
        MaterialTheme.typography.labelLarge.tabularNums()
    } else {
        MaterialTheme.typography.labelLarge
    }

    Row(
        modifier = modifier
            .fillMaxHeight()
            .background(bgColor)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(horizontal = horizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Icon(
                modifier = Modifier.size(16.dp),
                imageVector = vectorResource(leadingIcon),
                contentDescription = null,
                tint = contentColor,
            )
        }
        Text(
            text = label,
            style = textStyle,
            fontWeight = if (selected || highlighted) FontWeight.Medium else FontWeight.Normal,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (trailingIcon != null) {
            Icon(
                modifier = Modifier
                    .size(16.dp)
                    .rotate(trailingIconRotation),
                imageVector = vectorResource(trailingIcon),
                contentDescription = null,
                tint = contentColor,
            )
        }
    }
}

/**
 * 统一的色调数据指标瓦片，用于替代高饱和静态彩虹色统计卡片。
 *
 * @param value 指标主数值文本（自动启用等宽数字）。
 * @param label 指标说明标签。
 * @param modifier 外部修饰符。
 * @param icon 可选前置语义图标。
 * @param accentColor 图标或主值强调色，默认 `MaterialTheme.colorScheme.primary`。
 * @param containerColor 卡片底色，默认 `MaterialTheme.colorScheme.surfaceContainerLow`。
 * @param onClick 可选点击回调。
 */
@Composable
fun ZenMetricTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    icon: DrawableResource? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    onClick: (() -> Unit)? = null,
) {
    ZenEditorialCard(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        containerColor = containerColor,
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentMargin, vertical = ContentMarginHalf + 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            ) {
                if (icon != null) {
                    Icon(
                        modifier = Modifier.size(16.dp),
                        imageVector = vectorResource(icon),
                        contentDescription = null,
                        tint = accentColor,
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.tabularNums().copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * 无边框色阶分组卡片，适用于设置页、详情页与个人空间区块容器。
 *
 * @param modifier 外部修饰符。
 * @param title 可选区块标题，不为空时自动渲染 [ZenSectionHeader]。
 * @param actionText 可选标题右侧操作文案。
 * @param onActionClick 可选标题右侧操作回调。
 * @param containerColor 卡片底色，默认 `MaterialTheme.colorScheme.surfaceContainerLow`。
 * @param contentPadding 卡片内容内边距。
 * @param content 卡片主体内容。
 */
@Composable
fun ZenSectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    contentPadding: PaddingValues = PaddingValues(ContentMargin),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        if (!title.isNullOrBlank()) {
            ZenSectionHeader(
                title = title,
                actionText = actionText,
                onActionClick = onActionClick,
                contentPadding = PaddingValues(0.dp),
            )
        }
        ZenEditorialCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = containerColor,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                content = content,
            )
        }
    }
}

/**
 * 个人中心与用户空间共用的紧凑编辑风头部横幅。
 *
 * 内置 `.matchParentSize()` 渐变暗化/底色融合遮罩，确保在任意高亮度或模糊背景图下
 * 前景文字、签名与指标都具备清晰对比度；头像为空或加载失败时展示统一色调占位图标。
 *
 * @param bannerModel 背景模糊横幅图片模型（为空时回退至主题渐变底色）。
 * @param avatarModel 用户头像图片模型。
 * @param title 主标题（通常为用户昵称）。
 * @param modifier 外部修饰符。
 * @param subtitle 副标题（通常为 `@username`）。
 * @param bio 可选个人签名，最多显示两行。
 * @param footerText 可选底部元信息（如地区与加入日期）。
 * @param contentPadding 外部安全区内边距（如状态栏与折叠顶栏占位）。
 * @param minHeight 头部最小高度，默认 `200.dp`。
 * @param avatarSize 头像直径，默认 `72.dp`。
 * @param onBannerImageState 背景图片状态回调，用于向 `ImageColorState` 同步取色。
 * @param onAvatarClick 可选头像点击回调。
 * @param avatarOverlay 可选头像角标插槽（如编辑按钮）。
 * @param actionSlot 可选标题行右侧扩展操作插槽。
 * @param metricsSlot 可选数据指标行插槽。
 */
@Composable
fun ZenProfileHeroHeader(
    bannerModel: Any?,
    avatarModel: Any?,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    bio: String? = null,
    footerText: String? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    minHeight: Dp = 200.dp,
    avatarSize: Dp = 72.dp,
    onBannerImageState: ((AsyncImagePainter.State) -> Unit)? = null,
    onAvatarClick: (() -> Unit)? = null,
    avatarOverlay: (@Composable BoxScope.() -> Unit)? = null,
    actionSlot: (@Composable RowScope.() -> Unit)? = null,
    metricsSlot: (@Composable () -> Unit)? = null,
) {
    val hasBanner = when (bannerModel) {
        null -> false
        is String -> bannerModel.isNotBlank()
        else -> true
    }
    val hasAvatar = when (avatarModel) {
        null -> false
        is String -> avatarModel.isNotBlank()
        else -> true
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        MaterialTheme.colorScheme.surface,
                    ),
                ),
            ),
    ) {
        if (hasBanner) {
            BlurImage(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = 0.52f },
                model = bannerModel,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                androidSampling = 5f,
                onState = onBannerImageState,
            )
        }

        // 覆盖整个头部高度的渐进遮罩，确保明亮/模糊背景上文字始终清晰可读
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.28f),
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                            MaterialTheme.colorScheme.surface,
                        ),
                    ),
                ),
        )

        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onSurface,
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(contentPadding)
                    .padding(horizontal = ContentMargin, vertical = ContentMarginHalf + 4.dp),
                verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ContentMargin),
                ) {
                    Box(
                        modifier = Modifier.let {
                            if (onAvatarClick != null) it.clickable(onClick = onAvatarClick) else it
                        },
                    ) {
                        Box(
                            modifier = Modifier
                                .size(avatarSize)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                modifier = Modifier.size(avatarSize * 0.44f),
                                imageVector = vectorResource(Res.drawable.ic_person),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            )
                            if (hasAvatar) {
                                StateImage(
                                    modifier = Modifier.fillMaxSize(),
                                    model = avatarModel,
                                    contentDescription = title,
                                    shape = CircleShape,
                                    containerColor = Color.Transparent,
                                )
                            }
                        }
                        avatarOverlay?.invoke(this)
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium.tabularNums(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (actionSlot != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                            content = actionSlot,
                        )
                    }
                }

                if (!bio.isNullOrBlank()) {
                    Text(
                        text = bio,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                metricsSlot?.invoke()

                if (!footerText.isNullOrBlank()) {
                    Text(
                        text = footerText,
                        style = MaterialTheme.typography.labelMedium.tabularNums(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * 轻量 Zen 沉浸式顶栏页面脚手架，封装 [rememberEffectiveZenChromeState]、
 * [LocalZenChromeState]、[Modifier.zenScrollSource] 与 [ZenCollapsibleHeader] 样板代码。
 *
 * @param topBar 顶栏内容插槽，默认随列表滚动平滑收起。
 * @param modifier 外部修饰符。
 * @param zenEnabled 是否启用沉浸式滚动收起，默认跟随用户设置。
 * @param preserveStatusBarInset 顶栏收起时是否保留状态栏遮罩，默认开启。
 * @param containerColor 页面背景色，默认 `MaterialTheme.colorScheme.surface`。
 * @param floatingActionButton 可选悬浮按钮插槽。
 * @param content 页面主体内容，接收 [PaddingValues]。
 */
@Composable
fun ZenHeaderScaffold(
    topBar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    zenEnabled: Boolean = currentSettings().ui.zenMode,
    preserveStatusBarInset: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    floatingActionButton: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val zenScope = rememberEffectiveZenChromeState(enabled = zenEnabled)
    CompositionLocalProvider(LocalZenChromeState provides zenScope.state) {
        Scaffold(
            modifier = modifier
                .fillMaxSize()
                .zenScrollSource(zenScope),
            containerColor = containerColor,
            topBar = {
                ZenCollapsibleHeader(preserveStatusBarInset = preserveStatusBarInset) {
                    topBar()
                }
            },
            floatingActionButton = floatingActionButton,
            content = content,
        )
    }
}

/**
 * 统一的评分标签徽章，采用扁平 `extraSmall` 暖金底色与等宽数字排版。
 *
 * @param scoreText 格式化后的评分文本（如 `9.1`）。
 * @param modifier 外部修饰符。
 */
@Composable
fun ZenScoreBadge(
    scoreText: String,
    modifier: Modifier = Modifier,
) {
    val semantic = MaterialTheme.semanticColors
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .background(semantic.starGoldContainer)
            .padding(horizontal = 5.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            modifier = Modifier.size(11.dp),
            imageVector = vectorResource(Res.drawable.ic_action_star),
            contentDescription = null,
            tint = semantic.starGold,
        )
        Text(
            text = scoreText,
            style = MaterialTheme.typography.labelMedium.tabularNums().copy(
                fontWeight = FontWeight.SemiBold,
            ),
            color = semantic.starGold,
            maxLines = 1,
        )
    }
}

/**
 * 统一的排名编辑风标签（如 `#2`），使用扁平 `extraSmall` 细描边样式。
 *
 * @param rankText 排名文本（不含 `#` 或已含 `#`）。
 * @param modifier 外部修饰符。
 */
@Composable
fun ZenRankPill(
    rankText: String,
    modifier: Modifier = Modifier,
) {
    val normalized = if (rankText.startsWith("#")) rankText else "#$rankText"
    val shape = MaterialTheme.shapes.extraSmall
    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(
                width = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = shape,
            )
            .padding(horizontal = 5.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = normalized,
            style = MaterialTheme.typography.labelMedium.tabularNums().copy(
                fontWeight = FontWeight.SemiBold,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

/**
 * 统一的语义状态扁平标签，采用 `extraSmall` 圆角。
 *
 * @param text 状态文字。
 * @param containerColor 背景容器色。
 * @param contentColor 文字颜色。
 * @param modifier 外部修饰符。
 */
@Composable
fun ZenStatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .background(containerColor)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.tabularNums().copy(
                fontWeight = FontWeight.SemiBold,
            ),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * 统一的剧集矩阵胶囊格；“下一话待看”固定采用实心珊瑚 `primary` 突出显示。
 *
 * @param label 剧集序号文本（如 `14`）。
 * @param isNextToWatch 是否为下一话待看剧集。
 * @param containerColor 非待看态的背景色。
 * @param contentColor 非待看态的文字色。
 * @param onClick 点击回调。
 * @param modifier 外部修饰符。
 * @param minWidth 最小宽度。
 * @param height 高度。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ZenEpisodePill(
    label: String,
    isNextToWatch: Boolean,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    minWidth: Dp = 36.dp,
    height: Dp = 30.dp,
) {
    val targetBg = if (isNextToWatch) MaterialTheme.colorScheme.primary else containerColor
    val targetFg = if (isNextToWatch) MaterialTheme.colorScheme.onPrimary else contentColor
    val animatedBg by animateColorAsState(
        targetValue = targetBg,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "ZenEpisodePillBg",
    )
    val animatedFg by animateColorAsState(
        targetValue = targetFg,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "ZenEpisodePillFg",
    )

    Box(
        modifier = modifier
            .height(height)
            .width(minWidth)
            .clip(MaterialTheme.shapes.small)
            .background(animatedBg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.tabularNums().copy(
                fontWeight = if (isNextToWatch) FontWeight.Bold else FontWeight.SemiBold,
            ),
            color = animatedFg,
            maxLines = 1,
        )
    }
}

/**
 * 统一的编辑风分节标题行，可选右侧轻量文字链接与箭头。
 *
 * @param title 分节主标题。
 * @param modifier 外部修饰符。
 * @param actionText 右侧操作文字，为空时不显示。
 * @param onActionClick 右侧操作点击回调。
 * @param contentPadding 内边距。
 */
@Composable
fun ZenSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = ContentMargin),
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.weight(1f))
        if (!actionText.isNullOrBlank() && onActionClick != null) {
            Row(
                modifier = Modifier
                    .clip(MaterialTheme.shapes.extraSmall)
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = actionText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Icon(
                    modifier = Modifier.size(14.dp),
                    imageVector = vectorResource(Res.drawable.ic_action_keyboard_arrow_right),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
