package top.xihale.bangumi.mini.shared.ui.view.zen

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import top.xihale.bangumi.mini.shared.ui.component.scroll.ZenFloatingBottomBarHeight
import top.xihale.bangumi.mini.shared.ui.component.scroll.ZenFloatingBottomBarMarginBottom
import top.xihale.bangumi.mini.shared.ui.theme.BgmPillShape
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf

private val ZenDockMaxWidth = 420.dp
private val ZenDockShadowElevation = 8.dp
private val ZenLensRestingVerticalInset = 4.dp
private val ZenLensOverflowVertical = 5.dp
private val ZenLensActiveHorizontalExpand = 6.dp
private val ZenTabIconSize = 21.dp
private val ZenUnreadDotSize = 6.dp
private val ZenTapVerticalSlop = 24.dp
private const val ZenLiftThreshold = 0.06f

private val ZenLensPositionSpring = spring<Float>(
    dampingRatio = 0.78f,
    stiffness = 380f,
)
private val ZenLensLiftSpring = spring<Float>(
    dampingRatio = 0.82f,
    stiffness = 420f,
)

/**
 * 悬浮底部导航栏单个导航项的数据模型。
 *
 * @param key 导航项唯一标识。
 * @param label 标签文字资源。
 * @param icon 图标矢量资源。
 * @param selected 当前是否处于选中状态。
 * @param hasUnreadBadge 是否显示未读提醒小红点。
 * @param onClick 点击导航项时触发的回调。
 */
@Immutable
data class ComposeZenNavItem(
    val key: String,
    val label: StringResource,
    val icon: DrawableResource,
    val selected: Boolean,
    val hasUnreadBadge: Boolean = false,
    val onClick: () -> Unit,
)

/**
 * 哑光双层裁剪滑动透镜悬浮底部导航栏。
 *
 * 外层使用 [BgmPillShape] 胶囊底座，背景、滑块与内容配色均取自 [MaterialTheme.colorScheme]，
 * 无高光描边或拟物渐变；选中滑块使用扁平哑光色调层级透镜，支持点击与横向拖拽滑动切换并在跨格时触发轻触反馈。
 * 底层与高亮层使用同一透镜路径执行 `ClipOp.Difference` 与 `ClipOp.Intersect` 双层裁剪，
 * 使图标与标签在滑动经过透镜边缘时实现像素级分色过渡。
 *
 * @param items 底部导航项列表。
 * @param collapseFraction 沉浸式折叠进度，`0f` 完全显示，`1f` 完全隐藏。
 * @param modifier 外部修饰符。
 */
@Composable
fun ZenFloatingBottomBar(
    items: ImmutableList<ComposeZenNavItem>,
    collapseFraction: () -> Float,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return

    val colorScheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    val selectedIndex = items.indexOfFirst { it.selected }.coerceAtLeast(0)
    val latestItems = rememberUpdatedState(items)
    val latestSelectedIndex = rememberUpdatedState(selectedIndex)

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(selectedIndex.toFloat()) }
    val lensPosition = remember { Animatable(selectedIndex.toFloat()) }
    val lensLift = remember { Animatable(0f) }

    val liftTarget by remember {
        derivedStateOf {
            if (isDragging || abs(lensPosition.value - latestSelectedIndex.value) > ZenLiftThreshold) {
                1f
            } else {
                0f
            }
        }
    }

    LaunchedEffect(selectedIndex, isDragging) {
        if (!isDragging) {
            lensPosition.animateTo(
                targetValue = selectedIndex.toFloat(),
                animationSpec = ZenLensPositionSpring,
            )
        }
    }

    LaunchedEffect(liftTarget) {
        lensLift.animateTo(
            targetValue = liftTarget,
            animationSpec = ZenLensLiftSpring,
        )
    }

    val hideTravelPx = with(density) {
        (ZenFloatingBottomBarHeight + ZenFloatingBottomBarMarginBottom + 24.dp).toPx()
    }
    val horizontalPaddingPx = with(density) { ContentMarginHalf.toPx() }
    val restingVerticalInsetPx = with(density) { ZenLensRestingVerticalInset.toPx() }
    val overflowVerticalPx = with(density) { ZenLensOverflowVertical.toPx() }
    val activeHorizontalExpandPx = with(density) { ZenLensActiveHorizontalExpand.toPx() }
    val tapVerticalSlopPx = with(density) { ZenTapVerticalSlop.toPx() }

    val lensPath = remember { Path() }
    val baseClipPath = remember { Path() }
    val activeClipPath = remember { Path() }
    val currentPosition: () -> Float = { if (isDragging) dragFraction else lensPosition.value }
    val updateLens: Path.(width: Float, height: Float) -> Unit = { width, height ->
        updateLensPath(
            position = currentPosition(),
            itemCount = items.size,
            barWidthPx = width,
            barHeightPx = height,
            horizontalPaddingPx = horizontalPaddingPx,
            restingVerticalInsetPx = restingVerticalInsetPx,
            overflowVerticalPx = overflowVerticalPx,
            activeHorizontalExpandPx = activeHorizontalExpandPx,
            liftProgress = lensLift.value,
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(
                start = ContentMargin,
                end = ContentMargin,
                bottom = ZenFloatingBottomBarMarginBottom,
            )
            .graphicsLayer {
                val progress = collapseFraction().coerceIn(0f, 1f)
                translationY = hideTravelPx * progress
                alpha = (1f - progress * 1.15f).coerceIn(0f, 1f)
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = ZenDockMaxWidth)
                .height(ZenFloatingBottomBarHeight)
                .pointerInput(items.size, horizontalPaddingPx, tapVerticalSlopPx) {
                    val lastIndex = (items.size - 1).coerceAtLeast(0)
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val pointerId = down.id
                        val contentWidth = (size.width - horizontalPaddingPx * 2f).coerceAtLeast(1f)
                        val tabWidth = contentWidth / items.size

                        fun xToFraction(x: Float): Float =
                            ((x - horizontalPaddingPx) / tabWidth - 0.5f).coerceIn(0f, lastIndex.toFloat())

                        fun xToIndex(x: Float): Int =
                            ((x - horizontalPaddingPx) / tabWidth).toInt().coerceIn(0, lastIndex)

                        var gestureDragging = false
                        var released = false
                        var lastHapticIndex = xToIndex(down.position.x)
                        var latestX = down.position.x
                        var latestY = down.position.y

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            latestX = change.position.x
                            latestY = change.position.y

                            if (!gestureDragging && abs(latestX - down.position.x) > viewConfiguration.touchSlop) {
                                gestureDragging = true
                                dragFraction = xToFraction(latestX)
                                lastHapticIndex = dragFraction.roundToInt().coerceIn(0, lastIndex)
                                isDragging = true
                            }

                            if (gestureDragging) {
                                change.consume()
                                val nextFraction = xToFraction(latestX)
                                dragFraction = nextFraction
                                val crossedIndex = nextFraction.roundToInt().coerceIn(0, lastIndex)
                                if (crossedIndex != lastHapticIndex) {
                                    lastHapticIndex = crossedIndex
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }

                            if (!change.pressed) {
                                released = true
                                if (gestureDragging) {
                                    val targetIndex = dragFraction.roundToInt().coerceIn(0, lastIndex)
                                    val releasePosition = dragFraction
                                    if (targetIndex != latestSelectedIndex.value) {
                                        latestItems.value.getOrNull(targetIndex)?.onClick?.invoke()
                                    }
                                    coroutineScope.launch {
                                        lensPosition.snapTo(releasePosition)
                                        isDragging = false
                                    }
                                } else {
                                    val insideX = latestX in 0f..size.width.toFloat()
                                    val insideY = latestY in -tapVerticalSlopPx..(size.height + tapVerticalSlopPx)
                                    if (insideX && insideY) {
                                        val tapIndex = xToIndex(latestX)
                                        latestItems.value.getOrNull(tapIndex)?.onClick?.invoke()
                                    }
                                }
                                break
                            }
                        }

                        if (!released && gestureDragging) {
                            val cancelPosition = dragFraction
                            coroutineScope.launch {
                                lensPosition.snapTo(cancelPosition)
                                isDragging = false
                            }
                        }
                    }
                },
        ) {
            // 外层哑光胶囊底座，独立绘制阴影并避免裁切滑动透镜的纵向微溢
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .shadow(
                        elevation = ZenDockShadowElevation,
                        shape = BgmPillShape,
                        clip = false,
                        ambientColor = colorScheme.scrim.copy(alpha = 0.28f),
                        spotColor = colorScheme.scrim.copy(alpha = 0.28f),
                    )
                    .clip(BgmPillShape)
                    .background(colorScheme.surfaceContainer.copy(alpha = 0.94f)),
            )

            // 扁平哑光滑动透镜，切换与拖拽时轻微向上下溢出
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawBehind {
                        lensPath.updateLens(size.width, size.height)
                        drawPath(
                            path = lensPath,
                            color = colorScheme.surfaceContainerHighest,
                        )
                    },
            )

            // 底层未选中内容：使用 ClipOp.Difference 排除透镜覆盖区域
            ZenDockTabRow(
                items = items,
                contentColor = colorScheme.onSurfaceVariant,
                badgeColor = colorScheme.primary,
                includeSemantics = true,
                modifier = Modifier
                    .matchParentSize()
                    .drawWithContent {
                        baseClipPath.updateLens(size.width, size.height)
                        clipPath(path = baseClipPath, clipOp = ClipOp.Difference) {
                            this@drawWithContent.drawContent()
                        }
                    }
                    .padding(horizontal = ContentMarginHalf),
            )

            // 顶层高亮内容：使用 ClipOp.Intersect 仅在透镜覆盖区域内显示主色调
            ZenDockTabRow(
                items = items,
                contentColor = colorScheme.primary,
                badgeColor = colorScheme.primary,
                includeSemantics = false,
                modifier = Modifier
                    .matchParentSize()
                    .clearAndSetSemantics {}
                    .drawWithContent {
                        activeClipPath.updateLens(size.width, size.height)
                        clipPath(path = activeClipPath, clipOp = ClipOp.Intersect) {
                            this@drawWithContent.drawContent()
                        }
                    }
                    .padding(horizontal = ContentMarginHalf),
            )
        }
    }
}

/**
 * 悬浮底栏内部等分排列的导航项行，供底层与高亮裁剪层复用以确保像素对齐。
 *
 * @param items 导航项列表。
 * @param contentColor 图标与标签文字颜色。
 * @param badgeColor 未读提醒圆点颜色。
 * @param includeSemantics 是否向无障碍树暴露标签语义。
 * @param modifier 外部修饰符。
 */
@Composable
private fun ZenDockTabRow(
    items: ImmutableList<ComposeZenNavItem>,
    contentColor: Color,
    badgeColor: Color,
    includeSemantics: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = if (includeSemantics) modifier.selectableGroup() else modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { item ->
            ZenDockTabItem(
                item = item,
                contentColor = contentColor,
                badgeColor = badgeColor,
                includeSemantics = includeSemantics,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }
    }
}

/**
 * 悬浮底栏单个导航项，固定使用 [FontWeight.Medium] 以避免双层裁剪时字形偏移。
 *
 * @param item 导航项数据与点击回调。
 * @param contentColor 图标与标签文字颜色。
 * @param badgeColor 未读提醒圆点颜色。
 * @param includeSemantics 是否向无障碍树暴露点击与选中语义。
 * @param modifier 外部修饰符。
 */
@Composable
private fun ZenDockTabItem(
    item: ComposeZenNavItem,
    contentColor: Color,
    badgeColor: Color,
    includeSemantics: Boolean,
    modifier: Modifier = Modifier,
) {
    val labelText = stringResource(item.label)
    val itemModifier = if (includeSemantics) {
        modifier.semantics(mergeDescendants = true) {
            selected = item.selected
            role = Role.Tab
            onClick {
                item.onClick()
                true
            }
        }
    } else {
        modifier
    }

    Box(
        modifier = itemModifier,
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                Icon(
                    modifier = Modifier.size(ZenTabIconSize),
                    painter = painterResource(item.icon),
                    contentDescription = if (includeSemantics) labelText else null,
                    tint = contentColor,
                )
                if (item.hasUnreadBadge) {
                    Box(
                        modifier = Modifier
                            .offset(x = 3.dp, y = (-2).dp)
                            .size(ZenUnreadDotSize)
                            .clip(CircleShape)
                            .background(badgeColor),
                    )
                }
            }
            Text(
                text = labelText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Medium,
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * 依据当前滑动位置与抬升进度原地更新透镜圆角胶囊路径。
 *
 * @param position 连续索引位置，范围为 `0f..(itemCount - 1)`。
 * @param itemCount 导航项总数。
 * @param barWidthPx 底栏总宽度像素值。
 * @param barHeightPx 底栏总高度像素值。
 * @param horizontalPaddingPx 导航项左右内边距像素值。
 * @param restingVerticalInsetPx 静止态透镜上下内缩像素值。
 * @param overflowVerticalPx 过渡或拖拽态透镜向上下溢出的像素值。
 * @param activeHorizontalExpandPx 过渡或拖拽态透镜左右轻微外扩像素值。
 * @param liftProgress 抬升动画进度，`0f` 为静止贴合态，`1f` 为滑动微溢态。
 */
private fun Path.updateLensPath(
    position: Float,
    itemCount: Int,
    barWidthPx: Float,
    barHeightPx: Float,
    horizontalPaddingPx: Float,
    restingVerticalInsetPx: Float,
    overflowVerticalPx: Float,
    activeHorizontalExpandPx: Float,
    liftProgress: Float,
) {
    reset()
    if (itemCount <= 0 || barWidthPx <= 0f || barHeightPx <= 0f) return
    val clampedPos = position.coerceIn(0f, (itemCount - 1).toFloat())
    val contentWidthPx = (barWidthPx - horizontalPaddingPx * 2f).coerceAtLeast(0f)
    val tabWidthPx = contentWidthPx / itemCount
    val horizontalExpand = activeHorizontalExpandPx * liftProgress
    val left = horizontalPaddingPx + clampedPos * tabWidthPx - horizontalExpand
    val right = left + tabWidthPx + horizontalExpand * 2f
    val top = lerp(restingVerticalInsetPx, -overflowVerticalPx, liftProgress)
    val bottom = lerp(
        barHeightPx - restingVerticalInsetPx,
        barHeightPx + overflowVerticalPx,
        liftProgress,
    )
    val cornerRadius = ((bottom - top) / 2f).coerceAtLeast(0f)
    addRoundRect(
        RoundRect(
            left = left,
            top = top,
            right = right,
            bottom = bottom,
            cornerRadius = CornerRadius(cornerRadius, cornerRadius),
        ),
    )
}
