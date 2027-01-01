package top.xihale.bangumi.mini.shared.ui.view.zen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.vectorResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.ic_action_done
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.LocalReducedMotion
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.tanh

private val ScrubRowHeight: Dp = 44.dp
private val ScrubRowGap: Dp = 4.dp
private val ScrubCardPadding: Dp = 6.dp
private val ScrubAnchorGap: Dp = 8.dp
private val ScrubMinCardWidth: Dp = 168.dp
private val ScrubMaxCardWidth: Dp = 248.dp
private val ScrubHorizontalSlop: Dp = 64.dp
private const val ScrubLongPressTimeoutMs: Long = 180L
private const val ScrubPullDownAngleRatio: Float = 0.7f
private const val ScrubCancelUpSlopFactor: Float = 1.5f
private const val ScrubCancelHorizontalSlopFactor: Float = 2f
private const val ScrubVerticalSlopRatio: Float = 0.25f
private const val ScrubExitDurationMs: Long = 220L

/**
 * 磁吸滑动快捷选择浮层的配置状态，缓存稳定的未缩放像素几何用于手势命中判定。
 *
 * @param rowHeightPx 单行固定高度（像素）。
 * @param rowGapPx 行间距（像素）。
 * @param cardPaddingPx 卡片上下内边距（像素）。
 * @param anchorGapPx 锚点与卡片间距（像素）。
 * @param horizontalSlopPx 左右容差（像素）。
 * @param cardWidthPx 卡片宽度（像素）。
 */
@Stable
private data class ZenScrubGeometry(
    val rowHeightPx: Float,
    val rowGapPx: Float,
    val cardPaddingPx: Float,
    val anchorGapPx: Float,
    val horizontalSlopPx: Float,
    val cardWidthPx: Float,
) {
    val rowStridePx: Float get() = rowHeightPx + rowGapPx

    /**
     * 基于固定几何计算给定索引在卡片内部的目标 Y 偏移（相对内容区顶部）。
     */
    fun pillTargetY(index: Int): Float = index * rowStridePx

    /**
     * 依据锚点局部坐标系中的手指位置命中目标索引。
     *
     * @param pointerPos 相对于锚点左上角的手指坐标。
     * @param anchorHeightPx 锚点高度（像素）。
     * @param cardOffsetXPx 卡片左缘相对锚点左缘的偏移（像素）。
     * @param itemCount 选项总数。
     * @return 命中的选项索引；越界时返回 `null`。
     */
    fun hitTest(
        pointerPos: Offset,
        anchorHeightPx: Float,
        cardOffsetXPx: Float,
        itemCount: Int,
    ): Int? {
        if (itemCount <= 0) return null
        val cardLeft = cardOffsetXPx
        val cardRight = cardLeft + cardWidthPx
        if (pointerPos.x < cardLeft - horizontalSlopPx || pointerPos.x > cardRight + horizontalSlopPx) {
            return null
        }
        val listTop = anchorHeightPx + anchorGapPx + cardPaddingPx
        val listHeight = itemCount * rowHeightPx + (itemCount - 1) * rowGapPx
        val verticalSlop = rowHeightPx * ScrubVerticalSlopRatio
        val localY = pointerPos.y - listTop
        if (localY < -verticalSlop || localY > listHeight + verticalSlop) {
            return null
        }
        val rawIndex = (localY / rowStridePx).toInt()
        return rawIndex.coerceIn(0, itemCount - 1)
    }
}

/**
 * 统一的一指「按下 → 下拉/长按唤起 → 单 Pill 磁吸滑动 → 抬手提交」快捷选择锚点容器。
 *
 * 复刻快速账号切换器的核心手感：
 * - 短按（`< min(180ms, systemLongPressTimeout)`）：执行 [onTap]，未传时以点击模式打开浮层。
 * - 快速下拉（`Δy > touchSlop && Δy >= |Δx| * 0.7f`）：无需等待长按超时，立刻弹出浮层并顺手滑动选择。
 * - 长按（`180ms`）：弹出浮层并进入滑动选择模式。
 * - 误触让位：上滑或横滑超过阈值立即放弃拦截，交还滚动/翻页手势。
 * - 单选磁吸高亮 Pill：全列表共享同一个 `primaryContainer` 高亮块，首次进入先 `snapTo` 再淡入放大，
 *   行间移动用 `fastSpatialSpec` 弹簧追踪并触发 `SegmentTick` 触觉刻度。
 * - 抬手提交：停在新选项时触发 `Confirm` 并回调 [onSelect]；停在当前项仅轻震不重复触发；越界取消。
 * - 橡皮筋微牵引：使用 `tanh` 阻尼驱动卡片 `graphicsLayer` 平移，零布局重算。
 * - 浮层卡片使用非拦截 `Box` 而非 Material3 `Surface`，避免退场动画吞噬下一次触摸。
 *
 * @param options 可选条目列表。
 * @param selected 当前已选中的值。
 * @param onSelect 确认选中新值回调。
 * @param modifier 外部修饰符。
 * @param enabled 是否启用快捷手势（选项数量 `<= 1` 时自动禁用浮层）。
 * @param cardWidth 悬浮卡片目标宽度，默认自动夹在 `168..248.dp`。
 * @param contentDescription 无障碍语义描述。
 * @param iconProvider 可选的行首图标提供器。
 * @param trailingTextProvider 可选的行尾等宽数字/提示文本提供器。
 * @param onTap 自定义短按行为（如视图按钮短按循环切换）；为 `null` 时短按打开点击式浮层。
 * @param alignEnd 浮层卡片是否优先与锚点右缘对齐。
 * @param anchor 锚点视觉内容插槽，提供 `pressed` 与 `expanded` 状态以驱动边框或色调反馈（锚点本身保持 `1f` 不缩放）。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <T> ZenQuickScrubPicker(
    options: ImmutableList<ComposeZenOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cardWidth: Dp = 196.dp,
    contentDescription: String = "",
    iconProvider: ((T) -> DrawableResource)? = null,
    trailingTextProvider: ((T) -> String)? = null,
    onTap: (() -> Unit)? = null,
    alignEnd: Boolean = false,
    anchor: @Composable (pressed: Boolean, expanded: Boolean) -> Unit,
) {
    val canScrub = enabled && options.size > 1
    val density = LocalDensity.current
    val viewConfig = LocalViewConfiguration.current
    val windowInfo = LocalWindowInfo.current
    val haptic = LocalHapticFeedback.current
    val reducedMotion = LocalReducedMotion.current
    val scope = rememberCoroutineScope()

    val effectiveCardWidth = remember(cardWidth) {
        cardWidth.coerceIn(ScrubMinCardWidth, ScrubMaxCardWidth)
    }
    val geometry = remember(density, effectiveCardWidth) {
        with(density) {
            ZenScrubGeometry(
                rowHeightPx = ScrubRowHeight.toPx(),
                rowGapPx = ScrubRowGap.toPx(),
                cardPaddingPx = ScrubCardPadding.toPx(),
                anchorGapPx = ScrubAnchorGap.toPx(),
                horizontalSlopPx = ScrubHorizontalSlop.toPx(),
                cardWidthPx = effectiveCardWidth.toPx(),
            )
        }
    }

    var isPressed by remember { mutableStateOf(false) }
    var isPopupVisible by remember { mutableStateOf(false) }
    var cardShown by remember { mutableStateOf(false) }
    var isScrubbing by remember { mutableStateOf(false) }
    var hoveredIndex by remember { mutableIntStateOf(-1) }
    var anchorSize by remember { mutableStateOf(IntSize.Zero) }
    var anchorPosInWindow by remember { mutableStateOf(Offset.Zero) }
    var popupOriginInWindow by remember { mutableStateOf(Offset.Zero) }
    var tetherTargetX by remember { mutableStateOf(0f) }
    var tetherTargetY by remember { mutableStateOf(0f) }
    var dismissJob by remember { mutableStateOf<Job?>(null) }

    // 手势长驻协程内始终通过 rememberUpdatedState 读取最新状态与回调
    val currentOptions by rememberUpdatedState(options)
    val currentSelected by rememberUpdatedState(selected)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentOnTap by rememberUpdatedState(onTap)
    val currentGeometry by rememberUpdatedState(geometry)
    val currentAnchorSize by rememberUpdatedState(anchorSize)
    val currentHaptic by rememberUpdatedState(haptic)
    val currentReducedMotion by rememberUpdatedState(reducedMotion)

    val marginPx = with(density) { ContentMargin.toPx() }
    val cardOffsetX = remember(anchorPosInWindow, anchorSize, geometry, windowInfo.containerSize.width, alignEnd, marginPx) {
        val windowW = windowInfo.containerSize.width.toFloat()
        if (windowW <= 0f) {
            0f
        } else {
            val preferredLeft = if (alignEnd) {
                anchorPosInWindow.x + anchorSize.width - geometry.cardWidthPx
            } else {
                anchorPosInWindow.x
            }
            val clampedLeft = preferredLeft.coerceIn(
                marginPx,
                (windowW - geometry.cardWidthPx - marginPx).coerceAtLeast(marginPx),
            )
            clampedLeft - anchorPosInWindow.x
        }
    }
    val currentCardOffsetX by rememberUpdatedState(cardOffsetX)

    val dismissPopup: () -> Unit = remember(scope) {
        {
            isScrubbing = false
            isPressed = false
            hoveredIndex = -1
            tetherTargetX = 0f
            tetherTargetY = 0f
            cardShown = false
            if (shouldDismissZenQuickScrubImmediately(currentReducedMotion)) {
                dismissJob?.cancel()
                dismissJob = null
                isPopupVisible = false
            } else if (isPopupVisible && dismissJob?.isActive != true) {
                dismissJob = scope.launch {
                    try {
                        delay(ScrubExitDurationMs)
                        isPopupVisible = false
                    } finally {
                        if (dismissJob === coroutineContext[Job]) {
                            dismissJob = null
                        }
                    }
                }
            }
        }
    }

    val openTapMode: () -> Unit = remember {
        {
            val tapHandler = currentOnTap
            if (tapHandler != null) {
                tapHandler()
            } else {
                dismissJob?.cancel()
                dismissJob = null
                isScrubbing = false
                hoveredIndex = currentOptions.indexOfFirst { it.value == currentSelected }
                if (isPopupVisible) {
                    cardShown = true
                } else {
                    cardShown = false
                    isPopupVisible = true
                }
            }
        }
    }

    val gestureModifier = if (canScrub) {
        Modifier.pointerInput(Unit) {
            val longPressMs = min(ScrubLongPressTimeoutMs, viewConfig.longPressTimeoutMillis)
            val touchSlop = viewConfig.touchSlop
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                isPressed = true
                var activated = false
                var canceled = false
                var lastPointerPos = down.position
                var lastHovered = -1

                // 第一阶段：在超时窗口内判定短按、快速下拉或误触取消
                val triggerResult = withTimeoutOrNull(longPressMs) {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            return@withTimeoutOrNull "tap"
                        }
                        lastPointerPos = change.position
                        val dx = change.position.x - down.position.x
                        val dy = change.position.y - down.position.y
                        if (dy < -touchSlop * ScrubCancelUpSlopFactor || abs(dx) > touchSlop * ScrubCancelHorizontalSlopFactor) {
                            return@withTimeoutOrNull "cancel"
                        }
                        if (dy > touchSlop && dy >= abs(dx) * ScrubPullDownAngleRatio) {
                            change.consume()
                            return@withTimeoutOrNull "pull"
                        }
                    }
                    @Suppress("UNREACHABLE_CODE")
                    "cancel"
                }

                when (triggerResult) {
                    "tap" -> {
                        isPressed = false
                        openTapMode()
                        return@awaitEachGesture
                    }

                    "cancel" -> {
                        isPressed = false
                        canceled = true
                    }

                    "pull", null -> {
                        activated = true
                    }
                }

                if (canceled || !activated) {
                    return@awaitEachGesture
                }

                // 进入一指磁吸滑动模式
                val geo = currentGeometry
                val opts = currentOptions
                val ancSize = currentAnchorSize
                val offsetX = currentCardOffsetX
                currentHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                dismissJob?.cancel()
                dismissJob = null
                isScrubbing = true
                if (isPopupVisible) {
                    cardShown = true
                } else {
                    cardShown = false
                    isPopupVisible = true
                }
                val initialHit = geo.hitTest(lastPointerPos, ancSize.height.toFloat(), offsetX, opts.size)
                lastHovered = initialHit ?: -1
                hoveredIndex = lastHovered

                // 第二阶段：持续追踪手指滑动，驱动单 Pill 与橡皮筋微牵引
                val maxTetherX = with(density) { 4.dp.toPx() }
                val maxTetherY = with(density) { 8.dp.toPx() }
                val overscrollRef = with(density) { 120.dp.toPx() }
                val cardCenterX = offsetX + geo.cardWidthPx * 0.5f
                val listTop = ancSize.height.toFloat() + geo.anchorGapPx + geo.cardPaddingPx
                val listBottom = listTop + opts.size * geo.rowHeightPx + (opts.size - 1) * geo.rowGapPx

                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id }
                    if (change == null || !change.pressed) {
                        break
                    }
                    change.consume()
                    val pos = change.position
                    lastPointerPos = pos

                    val nextHit = geo.hitTest(pos, ancSize.height.toFloat(), offsetX, opts.size) ?: -1
                    if (nextHit != lastHovered) {
                        lastHovered = nextHit
                        hoveredIndex = nextHit
                        if (nextHit >= 0) {
                            currentHaptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        }
                    }

                    if (currentReducedMotion) {
                        tetherTargetX = 0f
                        tetherTargetY = 0f
                    } else {
                        // tanh 阻尼微牵引
                        val dxFromCenter = pos.x - cardCenterX
                        tetherTargetX = tanh((dxFromCenter / (geo.cardWidthPx * 0.8f)).toDouble()).toFloat() * maxTetherX
                        val verticalOverscroll = when {
                            pos.y < listTop -> pos.y - listTop
                            pos.y > listBottom -> pos.y - listBottom
                            else -> 0f
                        }
                        tetherTargetY = if (verticalOverscroll == 0f) {
                            0f
                        } else {
                            tanh((verticalOverscroll / overscrollRef).toDouble()).toFloat() * maxTetherY
                        }
                    }
                }

                // 第三阶段：抬手提交
                val finalIndex = hoveredIndex
                if (finalIndex in opts.indices) {
                    val picked = opts[finalIndex]
                    if (picked.value != currentSelected) {
                        currentHaptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        currentOnSelect(picked.value)
                    } else {
                        currentHaptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    }
                }
                dismissPopup()
            }
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                anchorSize = coords.size
                anchorPosInWindow = coords.positionInWindow()
            }
            .semantics {
                role = Role.Button
                if (contentDescription.isNotBlank()) {
                    this.contentDescription = contentDescription
                }
                if (canScrub) {
                    onClick {
                        openTapMode()
                        true
                    }
                }
            }
            .then(gestureModifier),
        contentAlignment = Alignment.Center,
    ) {
        anchor(isPressed, isPopupVisible)

        // 将 Popup 收拢在单个根 Box 内，避免展开时向父级 Row(spacedBy) 注入多余布局节点导致后续按钮右移。
        if (isPopupVisible) {
            val originX = remember(cardOffsetX, anchorSize.width, geometry.cardWidthPx) {
                if (geometry.cardWidthPx <= 0f) 0.5f
                else ((anchorSize.width * 0.5f - cardOffsetX) / geometry.cardWidthPx).coerceIn(0.08f, 0.92f)
            }
            val positionProvider = remember(anchorSize.height, geometry.anchorGapPx, cardOffsetX) {
                object : PopupPositionProvider {
                    override fun calculatePosition(
                        anchorBounds: IntRect,
                        windowSize: IntSize,
                        layoutDirection: LayoutDirection,
                        popupContentSize: IntSize,
                    ): IntOffset {
                        return IntOffset(0, 0)
                    }
                }
            }
            val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
            val targetScrimAlpha = if (isDark) 0.36f else 0.14f
            val scrimAlpha by animateFloatAsState(
                targetValue = if (cardShown) targetScrimAlpha else 0f,
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "ZenScrubScrimAlpha",
            )

            val isPopupInteractive = resolveZenQuickScrubPopupInteractive(
                isScrubbing = isScrubbing,
                cardShown = cardShown,
            )

            Popup(
                popupPositionProvider = positionProvider,
                onDismissRequest = dismissPopup,
                properties = PopupProperties(
                    focusable = isPopupInteractive,
                    dismissOnBackPress = cardShown,
                    dismissOnClickOutside = isPopupInteractive,
                    clippingEnabled = false,
                ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onGloballyPositioned { coords ->
                            popupOriginInWindow = coords.positionInWindow()
                        }
                        .background(Color.Black.copy(alpha = scrimAlpha))
                        .then(
                            if (isPopupInteractive) {
                                Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = dismissPopup,
                                )
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    val cardTopPx = (anchorPosInWindow.y + anchorSize.height + geometry.anchorGapPx - popupOriginInWindow.y).roundToInt()
                    val cardLeftPx = (anchorPosInWindow.x + cardOffsetX - popupOriginInWindow.x).roundToInt()
                    val tetherX by animateFloatAsState(
                        targetValue = if (reducedMotion) 0f else tetherTargetX,
                        animationSpec = if (reducedMotion) snap() else MaterialTheme.motionScheme.fastSpatialSpec(),
                        label = "ZenScrubTetherX",
                    )
                    val tetherY by animateFloatAsState(
                        targetValue = if (reducedMotion) 0f else tetherTargetY,
                        animationSpec = if (reducedMotion) snap() else MaterialTheme.motionScheme.fastSpatialSpec(),
                        label = "ZenScrubTetherY",
                    )

                    LaunchedEffect(Unit) {
                        if (dismissJob == null) {
                            cardShown = true
                        }
                    }

                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                translationX = cardLeftPx + tetherX
                                translationY = cardTopPx + tetherY
                            },
                    ) {
                        val enterTransition = if (reducedMotion) {
                            fadeIn(
                                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                            )
                        } else {
                            scaleIn(
                                initialScale = 0.76f,
                                transformOrigin = TransformOrigin(originX, 0f),
                                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                            ) + slideInVertically(
                                initialOffsetY = { -it / 5 },
                                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                            ) + fadeIn(
                                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                            )
                        }
                        val exitTransition = if (reducedMotion) {
                            fadeOut(
                                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                            )
                        } else {
                            scaleOut(
                                targetScale = 0.88f,
                                transformOrigin = TransformOrigin(originX, 0f),
                                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                            ) + slideOutVertically(
                                targetOffsetY = { -it / 7 },
                                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                            ) + fadeOut(
                                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                            )
                        }

                        AnimatedVisibility(
                            visible = cardShown,
                            enter = enterTransition,
                            exit = exitTransition,
                        ) {
                            ZenQuickScrubCard(
                                options = options,
                                selected = selected,
                                hoveredIndex = hoveredIndex,
                                interactive = cardShown,
                                geometry = geometry,
                                cardWidth = effectiveCardWidth,
                                isDark = isDark,
                                iconProvider = iconProvider,
                                trailingTextProvider = trailingTextProvider,
                                onItemClick = { option ->
                                    if (cardShown) {
                                        if (option.value != selected) {
                                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                            onSelect(option.value)
                                        } else {
                                            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                        }
                                        dismissPopup()
                                    }
                                },
                                onItemHover = { idx ->
                                    if (!isScrubbing) hoveredIndex = idx
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 悬浮快捷选择卡片容器（使用非拦截 `Box` 避免 Material3 `Surface` 吞噬退场期间的触摸）。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun <T> ZenQuickScrubCard(
    options: ImmutableList<ComposeZenOption<T>>,
    selected: T,
    hoveredIndex: Int,
    interactive: Boolean,
    geometry: ZenScrubGeometry,
    cardWidth: Dp,
    isDark: Boolean,
    iconProvider: ((T) -> DrawableResource)?,
    trailingTextProvider: ((T) -> String)?,
    onItemClick: (ComposeZenOption<T>) -> Unit,
    onItemHover: (Int) -> Unit,
) {
    val reducedMotion = LocalReducedMotion.current
    val cardShape = ZenControlDefaults.menuShape()
    val cardBg = ZenControlDefaults.menuContainerColor()
    val cardShadow = if (isDark) 4.dp else 12.dp
    val borderColor = ZenControlDefaults.menuBorderColor()

    // 单选磁吸高亮 Pill：全列表共享同一个，首次进入先 snapTo 再淡入放大
    val pillOffsetY = remember { Animatable(0f) }
    val pillAlpha = remember { Animatable(0f) }
    val pillScale = remember { Animatable(if (reducedMotion) 1f else 0.95f) }
    var wasHovering by remember { mutableStateOf(false) }
    val spatialSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    LaunchedEffect(hoveredIndex, reducedMotion) {
        if (hoveredIndex in options.indices) {
            val targetY = geometry.pillTargetY(hoveredIndex)
            if (reducedMotion) {
                wasHovering = true
                pillOffsetY.snapTo(targetY)
                pillScale.snapTo(1f)
                launch { pillAlpha.animateTo(1f, effectsSpec) }
            } else if (!wasHovering) {
                wasHovering = true
                pillOffsetY.snapTo(targetY)
                launch { pillAlpha.animateTo(1f, effectsSpec) }
                launch { pillScale.animateTo(1f, spatialSpec) }
            } else {
                launch { pillOffsetY.animateTo(targetY, spatialSpec) }
                launch { pillAlpha.animateTo(1f, effectsSpec) }
                launch { pillScale.animateTo(1f, spatialSpec) }
            }
        } else {
            wasHovering = false
            launch { pillAlpha.animateTo(0f, effectsSpec) }
            if (reducedMotion) {
                pillScale.snapTo(1f)
            } else {
                launch { pillScale.animateTo(0.95f, spatialSpec) }
            }
        }
    }

    Box(
        modifier = Modifier
            .width(cardWidth)
            .shadow(elevation = cardShadow, shape = cardShape, clip = false)
            .clip(cardShape)
            .background(cardBg)
            .border(
                width = ZenControlDefaults.BorderWidth,
                color = borderColor,
                shape = cardShape,
            )
            .padding(ScrubCardPadding),
    ) {
        // 共享的磁吸单选 Pill 层（圆角与外层菜单减去内边距保持同心）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(ScrubRowHeight)
                .graphicsLayer {
                    translationY = pillOffsetY.value
                    alpha = pillAlpha.value
                    scaleX = pillScale.value
                    scaleY = pillScale.value
                }
                .clip(MaterialTheme.shapes.extraSmall)
                .background(MaterialTheme.colorScheme.primaryContainer),
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(ScrubRowGap),
        ) {
            options.forEachIndexed { index, option ->
                val isSelected = option.value == selected
                val isHovered = index == hoveredIndex
                ZenQuickScrubRow(
                    option = option,
                    index = index,
                    isSelected = isSelected,
                    isHovered = isHovered,
                    interactive = interactive,
                    icon = iconProvider?.invoke(option.value),
                    trailingText = trailingTextProvider?.invoke(option.value),
                    onClick = {
                        onItemHover(index)
                        onItemClick(option)
                    },
                )
            }
        }
    }
}

/**
 * 计算悬浮快捷选择行的错峰入场延迟毫秒数；启用减弱动态效果时直接返回 0。
 *
 * @param index 当前选项行在列表中的索引。
 * @param reducedMotion 当前系统是否启用减弱动态效果。
 */
internal fun resolveZenQuickScrubEnterDelayMs(
    index: Int,
    reducedMotion: Boolean,
): Long {
    if (reducedMotion) return 0L
    return (index * 12L).coerceIn(0L, 60L)
}

/**
 * 判断悬浮快捷选择浮层关闭时是否应跳过退场延迟并立即卸载 `Popup`。
 *
 * @param reducedMotion 当前系统是否启用减弱动态效果。
 */
internal fun shouldDismissZenQuickScrubImmediately(reducedMotion: Boolean): Boolean {
    return reducedMotion
}

/**
 * 判断悬浮快捷选择 `Popup` 及其背景遮罩当前是否应接收焦点与外部点击。
 * 退场动画期间（[cardShown] 为 `false`）立即返回 `false`，避免吞噬底层页面的后续触摸或返回键。
 *
 * @param isScrubbing 当前是否处于一指磁吸滑动选择态。
 * @param cardShown 悬浮卡片当前是否处于可见交互态。
 */
internal fun resolveZenQuickScrubPopupInteractive(
    isScrubbing: Boolean,
    cardShown: Boolean,
): Boolean {
    return !isScrubbing && cardShown
}

/**
 * 悬浮快捷选择卡片中的单个选项行，支持错峰入场与悬浮微放大。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun <T> ZenQuickScrubRow(
    option: ComposeZenOption<T>,
    index: Int,
    isSelected: Boolean,
    isHovered: Boolean,
    interactive: Boolean,
    icon: DrawableResource?,
    trailingText: String?,
    onClick: () -> Unit,
) {
    val reducedMotion = LocalReducedMotion.current
    var entered by remember(reducedMotion) { mutableStateOf(reducedMotion) }
    val enterDelayMs = remember(index, reducedMotion) {
        resolveZenQuickScrubEnterDelayMs(index = index, reducedMotion = reducedMotion)
    }
    LaunchedEffect(reducedMotion, enterDelayMs) {
        if (!entered) {
            if (enterDelayMs > 0L) delay(enterDelayMs)
            entered = true
        }
    }

    val enterAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "ZenScrubRowAlpha",
    )
    val enterOffsetY by animateFloatAsState(
        targetValue = if (reducedMotion || entered) 0f else -6f,
        animationSpec = if (reducedMotion) snap() else MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "ZenScrubRowOffset",
    )
    val rowScale by animateFloatAsState(
        targetValue = if (!reducedMotion && isHovered) 1.02f else 1f,
        animationSpec = if (reducedMotion) snap() else MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "ZenScrubRowScale",
    )
    val iconScale by animateFloatAsState(
        targetValue = if (!reducedMotion && isHovered) 1.08f else 1f,
        animationSpec = if (reducedMotion) snap() else MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "ZenScrubIconScale",
    )
    val density = LocalDensity.current
    val textColor = when {
        isHovered -> MaterialTheme.colorScheme.onPrimaryContainer
        isSelected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(ScrubRowHeight)
            .graphicsLayer {
                alpha = enterAlpha
                translationY = with(density) { enterOffsetY.dp.toPx() }
                scaleX = rowScale
                scaleY = rowScale
            }
            .clip(MaterialTheme.shapes.extraSmall)
            .then(
                if (interactive) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (icon != null) {
            Icon(
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    },
                imageVector = vectorResource(icon),
                contentDescription = null,
                tint = textColor,
            )
        }
        Text(
            modifier = Modifier.weight(1f),
            text = option.label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (isHovered || isSelected) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (isSelected) {
            Icon(
                modifier = Modifier.size(18.dp),
                imageVector = vectorResource(Res.drawable.ic_action_done),
                contentDescription = null,
                tint = if (isHovered) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
            )
        } else if (!trailingText.isNullOrBlank()) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
