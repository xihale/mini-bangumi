package top.xihale.bangumi.mini.shared.ui.view.zen

import androidx.compose.animation.core.Animatable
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
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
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
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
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
import kotlin.math.ceil
import kotlin.math.floor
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
import top.xihale.bangumi.mini.shared.ui.theme.LocalReducedMotion

private val ZenDockMaxWidth = 420.dp
private val ZenDockShadowElevation = 8.dp
private val ZenLensRestingVerticalInset = 4.dp
private val ZenLensOverflowVertical = 5.dp
private val ZenLensActiveHorizontalExpand = 6.dp
private val ZenTabIconSize = 21.dp
private val ZenUnreadDotSize = 6.dp
private val ZenTapVerticalSlop = 24.dp
private const val ZenLiftThreshold = 0.06f
internal const val ZenLensFlickVelocityThreshold = 1.5f
private const val ZenLensVelocityProjectionSec = 0.12f
private const val ZenLensMaxInitialVelocity = 16f
private const val ZenLensDragPickupCatchUpTabs = 0.65f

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
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ZenFloatingBottomBar(
    items: ImmutableList<ComposeZenNavItem>,
    collapseFraction: () -> Float,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return

    val colorScheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val reducedMotion = LocalReducedMotion.current
    val lensPositionSpec = motionScheme.defaultSpatialSpec<Float>()
    val lensLiftSpec = motionScheme.fastSpatialSpec<Float>()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    val selectedIndex = items.indexOfFirst { it.selected }.coerceAtLeast(0)
    val latestItems = rememberUpdatedState(items)
    val latestSelectedIndex = rememberUpdatedState(selectedIndex)

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(selectedIndex.toFloat()) }
    var pendingTargetIndex by remember { mutableStateOf<Int?>(null) }
    var pendingInitialVelocity by remember { mutableFloatStateOf(0f) }
    val lensPosition = remember { Animatable(selectedIndex.toFloat()) }
    val lensLift = remember { Animatable(0f) }

    val effectiveTargetIndex = resolveZenLensEffectiveTargetIndex(
        selectedIndex = selectedIndex,
        pendingTargetIndex = pendingTargetIndex,
        itemCount = items.size,
    )
    val latestEffectiveTargetIndex = rememberUpdatedState(effectiveTargetIndex)

    LaunchedEffect(selectedIndex) {
        pendingTargetIndex = null
    }

    val liftTarget by remember(reducedMotion) {
        derivedStateOf {
            resolveZenLensLiftTarget(
                reducedMotion = reducedMotion,
                isDragging = isDragging,
                currentPosition = lensPosition.value,
                targetIndex = latestEffectiveTargetIndex.value,
            )
        }
    }

    LaunchedEffect(effectiveTargetIndex, isDragging, reducedMotion) {
        if (!isDragging) {
            val initialVelocity = pendingInitialVelocity
            pendingInitialVelocity = 0f
            if (reducedMotion) {
                lensPosition.snapTo(effectiveTargetIndex.toFloat())
            } else {
                lensPosition.animateTo(
                    targetValue = effectiveTargetIndex.toFloat(),
                    initialVelocity = initialVelocity,
                    animationSpec = lensPositionSpec,
                )
            }
            if (pendingTargetIndex != null && pendingTargetIndex != latestSelectedIndex.value) {
                pendingTargetIndex = null
            }
        }
    }

    LaunchedEffect(liftTarget, reducedMotion) {
        if (reducedMotion) {
            lensLift.snapTo(0f)
        } else {
            lensLift.animateTo(
                targetValue = liftTarget,
                animationSpec = lensLiftSpec,
            )
        }
    }

    val hideTravelPx = with(density) {
        (ZenFloatingBottomBarHeight + ZenFloatingBottomBarMarginBottom + 24.dp).toPx()
    }
    val horizontalPaddingPx = with(density) { ContentMarginHalf.toPx() }
    val restingVerticalInsetPx = with(density) { ZenLensRestingVerticalInset.toPx() }
    val overflowVerticalPx = with(density) { ZenLensOverflowVertical.toPx() }
    val activeHorizontalExpandPx = with(density) { ZenLensActiveHorizontalExpand.toPx() }
    val tapVerticalSlopPx = with(density) { ZenTapVerticalSlop.toPx() }

    val lensPathCache = remember {
        ZenLensPathCache(
            path = Path(),
            rebuild = Path::updateLensPath,
        )
    }
    val currentPosition: () -> Float = { if (isDragging) dragFraction else lensPosition.value }
    val obtainLensPath: (width: Float, height: Float) -> Path = { width, height ->
        lensPathCache.obtain(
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
                        val tabWidth = (contentWidth / items.size).coerceAtLeast(1f)
                        val velocityTracker = VelocityTracker().apply {
                            addPointerInputChange(down)
                        }

                        fun xToFraction(x: Float): Float =
                            ((x - horizontalPaddingPx) / tabWidth - 0.5f).coerceIn(0f, lastIndex.toFloat())

                        fun xToIndex(x: Float): Int =
                            ((x - horizontalPaddingPx) / tabWidth).toInt().coerceIn(0, lastIndex)

                        var gestureDragging = false
                        var released = false
                        var lastHapticIndex = lensPosition.value.roundToInt().coerceIn(0, lastIndex)
                        var latestX = down.position.x
                        var latestY = down.position.y
                        var previousX = down.position.x
                        var dragStartLensPosition = lensPosition.value
                        var dragStartPointerFraction = xToFraction(down.position.x)
                        var accumulatedDragPx = 0f

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            velocityTracker.addPointerInputChange(change)
                            latestX = change.position.x
                            latestY = change.position.y

                            if (!gestureDragging && abs(latestX - down.position.x) > viewConfiguration.touchSlop) {
                                gestureDragging = true
                                pendingTargetIndex = null
                                pendingInitialVelocity = 0f
                                dragStartLensPosition = lensPosition.value
                                dragStartPointerFraction = xToFraction(latestX)
                                previousX = latestX
                                accumulatedDragPx = 0f
                                dragFraction = dragStartLensPosition.coerceIn(0f, lastIndex.toFloat())
                                lastHapticIndex = dragFraction.roundToInt().coerceIn(0, lastIndex)
                                isDragging = true
                            }

                            if (gestureDragging) {
                                change.consume()
                                accumulatedDragPx += abs(latestX - previousX)
                                previousX = latestX
                                val nextFraction = resolveZenLensDragPickupFraction(
                                    startLensPosition = dragStartLensPosition,
                                    startPointerFraction = dragStartPointerFraction,
                                    pointerFraction = xToFraction(latestX),
                                    accumulatedDragPx = accumulatedDragPx,
                                    tabWidthPx = tabWidth,
                                    itemCount = items.size,
                                )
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
                                    val velocityFractionPerSec =
                                        (velocityTracker.calculateVelocity().x / tabWidth)
                                            .coerceIn(-ZenLensMaxInitialVelocity, ZenLensMaxInitialVelocity)
                                    val targetIndex = resolveZenLensReleaseTargetIndex(
                                        dragFraction = dragFraction,
                                        velocityFractionPerSec = velocityFractionPerSec,
                                        itemCount = items.size,
                                    )
                                    val releasePosition = dragFraction
                                    pendingInitialVelocity = velocityFractionPerSec
                                    if (targetIndex != latestSelectedIndex.value) {
                                        pendingTargetIndex = targetIndex
                                        latestItems.value.getOrNull(targetIndex)?.onClick?.invoke()
                                    } else {
                                        pendingTargetIndex = null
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
                                        pendingTargetIndex = null
                                        pendingInitialVelocity = 0f
                                        latestItems.value.getOrNull(tapIndex)?.onClick?.invoke()
                                    }
                                }
                                break
                            }
                        }

                        if (!released && gestureDragging) {
                            val cancelPosition = dragFraction
                            pendingTargetIndex = null
                            pendingInitialVelocity = 0f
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
                        val path = obtainLensPath(size.width, size.height)
                        drawPath(
                            path = path,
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
                        val path = obtainLensPath(size.width, size.height)
                        clipPath(path = path, clipOp = ClipOp.Difference) {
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
                        val path = obtainLensPath(size.width, size.height)
                        clipPath(path = path, clipOp = ClipOp.Intersect) {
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

/**
 * 计算拖拽拾取阶段的平滑透镜位置，避免在未选中标签上起拖时透镜瞬移到手指位置。
 *
 * 起拖瞬间偏移完全保留（返回 [startLensPosition]），随着水平拖拽累计距离增大，
 * 以三次缓出曲线平滑收敛到手指当前位置 [pointerFraction]。
 *
 * @param startLensPosition 进入拖拽态时透镜当前位置。
 * @param startPointerFraction 进入拖拽态时手指对应的标签位置。
 * @param pointerFraction 当前手指对应的标签位置。
 * @param accumulatedDragPx 自进入拖拽态以来的累计水平拖拽像素距离。
 * @param tabWidthPx 单个导航项宽度像素值。
 * @param itemCount 导航项总数。
 */
internal fun resolveZenLensDragPickupFraction(
    startLensPosition: Float,
    startPointerFraction: Float,
    pointerFraction: Float,
    accumulatedDragPx: Float,
    tabWidthPx: Float,
    itemCount: Int,
): Float {
    if (itemCount <= 1) return 0f
    val lastIndex = (itemCount - 1).toFloat()
    val catchUpDistancePx = (tabWidthPx * ZenLensDragPickupCatchUpTabs).coerceAtLeast(1f)
    val linearProgress = (accumulatedDragPx / catchUpDistancePx).coerceIn(0f, 1f)
    val inverse = 1f - linearProgress
    val easedProgress = 1f - inverse * inverse * inverse
    val pickupOffset = startLensPosition - startPointerFraction
    return (pointerFraction + pickupOffset * (1f - easedProgress)).coerceIn(0f, lastIndex)
}

/**
 * 结合松手位置与水平甩动速度（标签单位/秒）预测目标导航项索引。
 *
 * 当速度绝对值达到 [ZenLensFlickVelocityThreshold] 时，即使松手位置未过中点，
 * 也会按甩动方向至少切换至相邻导航项，并支持高速甩动跨多格预测。
 *
 * @param dragFraction 松手时透镜连续位置。
 * @param velocityFractionPerSec 松手时的水平速度（单位：标签格/秒，向右为正，向左为负）。
 * @param itemCount 导航项总数。
 */
internal fun resolveZenLensReleaseTargetIndex(
    dragFraction: Float,
    velocityFractionPerSec: Float,
    itemCount: Int,
): Int {
    if (itemCount <= 1) return 0
    val lastIndex = itemCount - 1
    val clampedDrag = dragFraction.coerceIn(0f, lastIndex.toFloat())
    val projectedIndex = (clampedDrag + velocityFractionPerSec * ZenLensVelocityProjectionSec)
        .roundToInt()
        .coerceIn(0, lastIndex)

    return when {
        velocityFractionPerSec >= ZenLensFlickVelocityThreshold -> {
            val adjacentRight = (floor(clampedDrag).toInt() + 1).coerceAtMost(lastIndex)
            maxOf(projectedIndex, adjacentRight).coerceIn(0, lastIndex)
        }
        velocityFractionPerSec <= -ZenLensFlickVelocityThreshold -> {
            val adjacentLeft = (ceil(clampedDrag).toInt() - 1).coerceAtLeast(0)
            minOf(projectedIndex, adjacentLeft).coerceIn(0, lastIndex)
        }
        else -> clampedDrag.roundToInt().coerceIn(0, lastIndex)
    }
}

/**
 * 协调外部传入的 [selectedIndex] 与拖拽松手后的 [pendingTargetIndex]，
 * 在状态回调完成前保持向目标标签前进，避免回弹至旧索引。
 *
 * @param selectedIndex 外部导航状态当前的选中索引。
 * @param pendingTargetIndex 拖拽松手后待状态确认的目标索引，无待确认目标时为 `null`。
 * @param itemCount 导航项总数。
 */
internal fun resolveZenLensEffectiveTargetIndex(
    selectedIndex: Int,
    pendingTargetIndex: Int?,
    itemCount: Int,
): Int {
    if (itemCount <= 1) return 0
    val lastIndex = itemCount - 1
    return (pendingTargetIndex ?: selectedIndex).coerceIn(0, lastIndex)
}

/**
 * 计算悬浮底栏滑动透镜的目标抬升进度；启用减弱动态效果时始终保持静止贴合态（`0f`）。
 *
 * @param reducedMotion 当前系统是否启用减弱动态效果。
 * @param isDragging 用户当前是否正在横向拖拽透镜。
 * @param currentPosition 当前透镜连续位置。
 * @param targetIndex 当前目标导航项索引。
 */
internal fun resolveZenLensLiftTarget(
    reducedMotion: Boolean,
    isDragging: Boolean,
    currentPosition: Float,
    targetIndex: Int,
): Float {
    if (reducedMotion) return 0f
    return if (isDragging || abs(currentPosition - targetIndex) > ZenLiftThreshold) {
        1f
    } else {
        0f
    }
}

/**
 * 单帧共享的透镜路径缓存容器。
 *
 * 仅当位置、抬升进度、尺寸或布局参数发生变化时才触发 [rebuild]，
 * 供透镜背景层与双层裁剪层在同一帧内复用同一 [path] 实例。
 *
 * @param P 缓存的路径对象类型。
 * @param path 复用的路径实例。
 * @param rebuild 当几何参数变化时用于原地重建路径的回调。
 */
internal class ZenLensPathCache<P>(
    val path: P,
    private val rebuild: P.(
        position: Float,
        itemCount: Int,
        barWidthPx: Float,
        barHeightPx: Float,
        horizontalPaddingPx: Float,
        restingVerticalInsetPx: Float,
        overflowVerticalPx: Float,
        activeHorizontalExpandPx: Float,
        liftProgress: Float,
    ) -> Unit,
) {
    private var initialized: Boolean = false
    private var cachedPosition: Float = Float.NaN
    private var cachedItemCount: Int = -1
    private var cachedBarWidthPx: Float = Float.NaN
    private var cachedBarHeightPx: Float = Float.NaN
    private var cachedHorizontalPaddingPx: Float = Float.NaN
    private var cachedRestingVerticalInsetPx: Float = Float.NaN
    private var cachedOverflowVerticalPx: Float = Float.NaN
    private var cachedActiveHorizontalExpandPx: Float = Float.NaN
    private var cachedLiftProgress: Float = Float.NaN

    /**
     * 累计路径重建次数，用于单测校验同帧复用与按需更新。
     */
    internal var rebuildCount: Int = 0
        private set

    /**
     * 获取最新透镜路径；若所有几何参数与上次一致则直接返回缓存实例。
     *
     * @param position 连续索引位置。
     * @param itemCount 导航项总数。
     * @param barWidthPx 底栏总宽度像素值。
     * @param barHeightPx 底栏总高度像素值。
     * @param horizontalPaddingPx 导航项左右内边距像素值。
     * @param restingVerticalInsetPx 静止态透镜上下内缩像素值。
     * @param overflowVerticalPx 过渡或拖拽态透镜纵向溢出像素值。
     * @param activeHorizontalExpandPx 过渡或拖拽态透镜横向外扩像素值。
     * @param liftProgress 抬升动画进度。
     */
    fun obtain(
        position: Float,
        itemCount: Int,
        barWidthPx: Float,
        barHeightPx: Float,
        horizontalPaddingPx: Float,
        restingVerticalInsetPx: Float,
        overflowVerticalPx: Float,
        activeHorizontalExpandPx: Float,
        liftProgress: Float,
    ): P {
        val unchanged = initialized &&
            cachedPosition == position &&
            cachedItemCount == itemCount &&
            cachedBarWidthPx == barWidthPx &&
            cachedBarHeightPx == barHeightPx &&
            cachedHorizontalPaddingPx == horizontalPaddingPx &&
            cachedRestingVerticalInsetPx == restingVerticalInsetPx &&
            cachedOverflowVerticalPx == overflowVerticalPx &&
            cachedActiveHorizontalExpandPx == activeHorizontalExpandPx &&
            cachedLiftProgress == liftProgress
        if (!unchanged) {
            path.rebuild(
                position,
                itemCount,
                barWidthPx,
                barHeightPx,
                horizontalPaddingPx,
                restingVerticalInsetPx,
                overflowVerticalPx,
                activeHorizontalExpandPx,
                liftProgress,
            )
            initialized = true
            cachedPosition = position
            cachedItemCount = itemCount
            cachedBarWidthPx = barWidthPx
            cachedBarHeightPx = barHeightPx
            cachedHorizontalPaddingPx = horizontalPaddingPx
            cachedRestingVerticalInsetPx = restingVerticalInsetPx
            cachedOverflowVerticalPx = overflowVerticalPx
            cachedActiveHorizontalExpandPx = activeHorizontalExpandPx
            cachedLiftProgress = liftProgress
            rebuildCount++
        }
        return path
    }
}
