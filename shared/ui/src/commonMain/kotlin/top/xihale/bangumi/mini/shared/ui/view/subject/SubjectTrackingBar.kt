package top.xihale.bangumi.mini.shared.ui.view.subject

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.ic_action_done
import top.xihale.bangumi.mini.core_resource.resources.ic_add
import top.xihale.bangumi.mini.core_resource.resources.subject_track_dialog_title
import top.xihale.bangumi.mini.core_resource.resources.subject_track_input_disable_tip
import top.xihale.bangumi.mini.core_resource.resources.tracking_aired_ep_count
import top.xihale.bangumi.mini.core_resource.resources.tracking_all_done_cd
import top.xihale.bangumi.mini.core_resource.resources.tracking_increase_ep_cd
import top.xihale.bangumi.mini.core_resource.resources.tracking_mark_done_cd
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.BgmAlertInputDialog
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.rememberAlertInputDialogState
import top.xihale.bangumi.mini.shared.ui.component.popup.LocalPopupTipState
import top.xihale.bangumi.mini.shared.ui.theme.BgmPillShape
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * 条目追番进度条与主操作胶囊按钮。
 *
 * 采用 Zen Editorial 风格：左侧为等宽数字进度文案与 `4dp` 圆角细进度条，
 * 右侧为实心珊瑚 `primary` 胶囊 `+1 话` 操作按钮。
 *
 * @param status 当前已完成进度。
 * @param total 总话数或章节数，`0` 表示未知。
 * @param button 操作按钮文案。
 * @param onClickIncrease 点击推进进度回调。
 * @param modifier 外部修饰符。
 * @param inputDisabledText 禁止手动输入进度时的提示文本。
 * @param onInputChangeConfirm 手动输入进度确认回调，为空时禁止编辑。
 * @param width 进度条容器最小宽度参考。
 * @param strokeWidth 整体操作区视觉高度参考。
 * @param horizontalArrangement 水平排布方式。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SubjectTrackingBar(
    status: Int,
    total: Int,
    button: String,
    onClickIncrease: () -> Unit,
    modifier: Modifier = Modifier,
    inputDisabledText: String = stringResource(Res.string.subject_track_input_disable_tip),
    onInputChangeConfirm: ((Int) -> Unit)? = null,
    width: Dp = 120.dp,
    strokeWidth: Dp = 32.dp,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(ContentMarginHalf),
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = horizontalArrangement,
    ) {
        val inputDialogState = rememberAlertInputDialogState()
        val popupTipState = LocalPopupTipState.current
        val haptic = LocalHapticFeedback.current
        val targetProgress = when {
            total > 0 -> (status / total.toFloat()).coerceIn(0f, 1f)
            status > 0 -> 1f
            else -> 0f
        }
        val animatedProgress by animateFloatAsState(
            targetValue = targetProgress,
            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
            label = "TrackingProgress",
        )

        BgmAlertInputDialog(
            state = inputDialogState,
            onConfirm = {
                onInputChangeConfirm?.invoke(it.value.toIntOrNull() ?: 0)
            }
        )

        val dialogTitle = stringResource(Res.string.subject_track_dialog_title)
        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(min = width)
                .clip(MaterialTheme.shapes.small)
                .clickable(onClick = {
                    if (onInputChangeConfirm != null) inputDialogState.show {
                        it.copy(
                            title = dialogTitle,
                            singleLine = true,
                            onlyNumber = true,
                            value = status.toString(),
                        )
                    } else {
                        popupTipState.showToast(inputDisabledText)
                    }
                })
                .padding(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${status}/${if (total == 0) "*" else total}",
                    style = MaterialTheme.typography.labelLarge.tabularNums().copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                if (total > 0) {
                    val percent = (targetProgress * 100).toInt()
                    Text(
                        text = "$percent%",
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(BgmPillShape),
                gapSize = 0.dp,
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                strokeCap = StrokeCap.Round,
                drawStopIndicator = {},
                progress = { animatedProgress },
            )
        }

        Surface(
            modifier = Modifier.height(strokeWidth.coerceAtLeast(32.dp)),
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClickIncrease()
            },
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = button,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.basicMarquee(
                        iterations = Int.MAX_VALUE,
                        spacing = MarqueeSpacing(ContentMarginHalf),
                    ),
                    style = MaterialTheme.typography.labelLarge.tabularNums(),
                )
            }
        }
    }
}

/**
 * 长按 `+` 按钮时展示的逆序选集项模型。
 *
 * @param value 业务侧用于识别目标进度的数值（如话数、卷数或待标记集数）。
 * @param label 悬浮选择器中展示的短文本（如 `"8"`、`"7"`、`"6"`）。
 */
@Immutable
data class ComposeTrackingStepOption(
    val value: Int,
    val label: String,
)

private val QuickAddButtonSize = 40.dp
private val SlidePopupItemWidth = 112.dp
private val SlidePopupItemHeight = 48.dp
private val SlidePopupCardPadding = 6.dp
private val SlidePopupDividerInset = 12.dp
private val SlidePopupAnchorGap = 10.dp
private val SlidePopupSideGap = 16.dp
private val SlidePopupScreenMargin = 16.dp
private val SlidePopupHorizontalTolerance = 56.dp
private val SlidePopupVerticalOvershoot = 16.dp
private const val SLIDE_LONG_PRESS_TIMEOUT_MS = 380L
private const val GESTURE_TAP = "tap"
private const val GESTURE_CANCEL = "cancel"
private const val BOOK_MAX_SLIDE_OPTIONS = 10
private const val BOOK_UNKNOWN_TOTAL_SLIDE_STEPS = 5

/**
 * 将手动输入的书籍章节或卷数进度限制在合法区间内。
 *
 * 当 [total] 大于 `0` 时限制在 `0..total`；当 [total] 为 `0`（未知或连载中）时限制为 `>= 0`。
 *
 * @param target 用户输入或目标进度值。
 * @param total 总章节数或卷数，`0` 表示未知。
 * @return 合法区间内的进度值。
 */
fun clampBookProgress(
    target: Int,
    total: Int,
): Int {
    return if (total > 0) target.coerceIn(0, total) else target.coerceAtLeast(0)
}

/**
 * 构建书籍章节或卷数长按滑出的逆序选项列表（最大值在顶部、下一话/卷在底部）。
 *
 * @param status 当前已完成进度。
 * @param total 总章节数或卷数，`0` 表示未知。
 * @param maxOptions 已知总数时的最大选项数，默认 `10`。
 * @param unknownTotalSteps 未知总数（`total == 0`）时生成的连续步进选项数，默认 `5`。
 * @return 逆序排列的步进选项列表。
 */
fun buildBookSlideOptions(
    status: Int,
    total: Int,
    maxOptions: Int = BOOK_MAX_SLIDE_OPTIONS,
    unknownTotalSteps: Int = BOOK_UNKNOWN_TOTAL_SLIDE_STEPS,
): ImmutableList<ComposeTrackingStepOption> {
    val safeStatus = status.coerceAtLeast(0)
    val count = if (total > 0) {
        (total - safeStatus).coerceIn(0, maxOptions)
    } else {
        unknownTotalSteps.coerceAtLeast(0)
    }
    if (count <= 0) return persistentListOf()
    return ((safeStatus + count) downTo (safeStatus + 1))
        .map { value -> ComposeTrackingStepOption(value = value, label = value.toString()) }
        .toImmutableList()
}

/**
 * 缓存悬浮弹窗相对锚点按钮的最终偏移与尺寸，避免在手势命中测试时触发多余重组。
 */
private class SlidePopupGeometryHolder {
    var offsetInAnchor: IntOffset? = null
    var size: IntSize = IntSize.Zero
}

/**
 * 极简追番进度条组件：左侧为等宽 `status / total` 文案与细进度条，
 * 右侧为无边框紧凑 `+` 按钮（支持轻点推进一集、长按单手势下滑逆序选择目标集数）；
 * 当全部完成时切换为勾号按钮，若提供 [onClickComplete] 则点击后执行完成操作。
 *
 * @param status 当前已完成进度。
 * @param total 总话数或章节数，`0` 表示未知。
 * @param slideOptions 长按滑出的逆序可选项列表（最大值在顶部、下一集在底部）。
 * @param onClickIncrease 轻点 `+` 推进一集的回调。
 * @param onSelectOption 长按滑动松开选中某个目标选项的回调。
 * @param modifier 外部修饰符。
 * @param airedCount 当前已放送主线话数，`0` 表示不展示已播轨道与文案提示（兼容书籍与其他页面）。
 * @param canIncrease 是否允许继续推进进度；为 `false` 时展示完成态勾号按钮。
 * @param onClickComplete 完成态下点击勾号按钮的回调；为空时禁用点击。
 * @param inputDisabledText 禁止手动输入进度时的提示文本。
 * @param onInputChangeConfirm 手动输入进度确认回调，为空时禁止编辑。
 * @param prefixLabel 进度数字前的可选简短前缀（如书籍的 `话` / `卷` 提示）。
 * @param increaseContentDescription `+` 按钮无障碍说明文本。
 * @param completedContentDescription 完成态勾号按钮无障碍说明文本。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SubjectQuickTrackingBar(
    status: Int,
    total: Int,
    slideOptions: ImmutableList<ComposeTrackingStepOption>,
    onClickIncrease: () -> Unit,
    onSelectOption: (ComposeTrackingStepOption) -> Unit,
    modifier: Modifier = Modifier,
    airedCount: Int = 0,
    canIncrease: Boolean = total == 0 || status < total,
    onClickComplete: (() -> Unit)? = null,
    inputDisabledText: String = stringResource(Res.string.subject_track_input_disable_tip),
    onInputChangeConfirm: ((Int) -> Unit)? = null,
    prefixLabel: String? = null,
    increaseContentDescription: String = stringResource(Res.string.tracking_increase_ep_cd),
    completedContentDescription: String = stringResource(
        if (onClickComplete != null) Res.string.tracking_mark_done_cd else Res.string.tracking_all_done_cd
    ),
) {
    val inputDialogState = rememberAlertInputDialogState()
    val popupTipState = LocalPopupTipState.current
    val safeAiredCount = airedCount.coerceAtLeast(0)
    val effectiveTotal = when {
        total > 0 -> total
        safeAiredCount > 0 -> max(safeAiredCount, status)
        else -> 0
    }
    val targetProgress = when {
        effectiveTotal > 0 -> (status / effectiveTotal.toFloat()).coerceIn(0f, 1f)
        status > 0 -> 1f
        else -> 0f
    }
    val targetAiredProgress = when {
        safeAiredCount <= 0 -> 0f
        effectiveTotal > 0 -> (safeAiredCount / effectiveTotal.toFloat()).coerceIn(0f, 1f)
        else -> 1f
    }
    val animatedProgressState = animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "QuickTrackingProgress",
    )
    val animatedAiredProgressState = animateFloatAsState(
        targetValue = targetAiredProgress,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "QuickTrackingAiredProgress",
    )
    val dialogTitle = stringResource(Res.string.subject_track_dialog_title)

    BgmAlertInputDialog(
        state = inputDialogState,
        onConfirm = {
            onInputChangeConfirm?.invoke(it.value.toIntOrNull() ?: 0)
        },
    )

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf + 4.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(MaterialTheme.shapes.small)
                .clickable(onClick = {
                    if (onInputChangeConfirm != null) {
                        inputDialogState.show {
                            it.copy(
                                title = dialogTitle,
                                singleLine = true,
                                onlyNumber = true,
                                value = status.toString(),
                            )
                        }
                    } else {
                        popupTipState.showToast(inputDisabledText)
                    }
                })
                .padding(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = buildString {
                        if (!prefixLabel.isNullOrBlank()) {
                            append(prefixLabel)
                            append(' ')
                        }
                        append(status)
                        append(" / ")
                        append(if (total == 0) "?" else total)
                    },
                    style = MaterialTheme.typography.labelMedium.tabularNums(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                if (safeAiredCount > 0) {
                    val hasUnwatchedAired = safeAiredCount > status
                    Text(
                        text = stringResource(Res.string.tracking_aired_ep_count, safeAiredCount),
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        color = if (hasUnwatchedAired) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                    )
                }
            }
            val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            val airedProgressColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
            val progressColor = MaterialTheme.colorScheme.primary
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(BgmPillShape)
                    .drawBehind {
                        drawRect(color = trackColor)
                        val cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                        val airedFraction = animatedAiredProgressState.value.coerceIn(0f, 1f)
                        if (airedFraction > 0f) {
                            drawRoundRect(
                                color = airedProgressColor,
                                size = size.copy(width = size.width * airedFraction),
                                cornerRadius = cornerRadius,
                            )
                        }
                        val watchedFraction = animatedProgressState.value.coerceIn(0f, 1f)
                        if (watchedFraction > 0f) {
                            drawRoundRect(
                                color = progressColor,
                                size = size.copy(width = size.width * watchedFraction),
                                cornerRadius = cornerRadius,
                            )
                        }
                    },
            )
        }

        QuickAddSlideButton(
            canIncrease = canIncrease,
            slideOptions = slideOptions,
            onClickIncrease = onClickIncrease,
            onSelectOption = onSelectOption,
            onClickComplete = onClickComplete,
            contentDescription = if (canIncrease) increaseContentDescription else completedContentDescription,
        )
    }
}

/**
 * 带单手势长按逆序滑动选择弹窗的极简 `+` 按钮。
 *
 * 按下后若在长按阈值内抬起则视为 `+1`；若移动超过滚动阈值则不消费事件，交还父列表滑动；
 * 若按住达到阈值则弹出逆序话数列表，持续追踪手指并消费拖拽事件，松开时提交高亮项。
 *
 * @param canIncrease 是否仍可继续推进进度。
 * @param slideOptions 长按滑出的逆序选项列表。
 * @param onClickIncrease 轻点 `+` 回调。
 * @param onSelectOption 滑动松开选中某项的回调。
 * @param onClickComplete 完成态下点击勾号按钮的回调；为空时禁用点击。
 * @param contentDescription 按钮无障碍描述。
 */
@Composable
private fun QuickAddSlideButton(
    canIncrease: Boolean,
    slideOptions: ImmutableList<ComposeTrackingStepOption>,
    onClickIncrease: () -> Unit,
    onSelectOption: (ComposeTrackingStepOption) -> Unit,
    onClickComplete: (() -> Unit)? = null,
    contentDescription: String,
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val currentOnClickIncrease by rememberUpdatedState(onClickIncrease)
    val currentOnSelectOption by rememberUpdatedState(onSelectOption)
    val currentOnClickComplete by rememberUpdatedState(onClickComplete)
    val currentSlideOptions by rememberUpdatedState(slideOptions)
    val currentHaptic by rememberUpdatedState(haptic)
    val isCompleteClickable = !canIncrease && onClickComplete != null

    var isPressed by remember { mutableStateOf(false) }
    var isPopupVisible by remember { mutableStateOf(false) }
    var hoveredIndex by remember { mutableIntStateOf(-1) }
    var anchorSize by remember { mutableStateOf(IntSize.Zero) }
    val geometryHolder = remember { SlidePopupGeometryHolder() }

    val itemWidthPx = with(density) { SlidePopupItemWidth.toPx() }
    val itemHeightPx = with(density) { SlidePopupItemHeight.toPx() }
    val cardPaddingPx = with(density) { SlidePopupCardPadding.toPx() }
    val anchorGapPx = with(density) { SlidePopupAnchorGap.roundToPx() }
    val sideGapPx = with(density) { SlidePopupSideGap.roundToPx() }
    val screenMarginPx = with(density) { SlidePopupScreenMargin.roundToPx() }
    val horizontalTolerancePx = with(density) { SlidePopupHorizontalTolerance.toPx() }
    val verticalOvershootPx = with(density) { SlidePopupVerticalOvershoot.toPx() }

    val containerColor by animateColorAsState(
        targetValue = when {
            !canIncrease && !isCompleteClickable -> MaterialTheme.colorScheme.surfaceContainerLow
            isPressed || isPopupVisible -> MaterialTheme.colorScheme.surfaceContainerHighest
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        label = "QuickAddContainerColor",
    )
    val iconTint = when {
        !canIncrease && !isCompleteClickable -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        isCompleteClickable -> MaterialTheme.colorScheme.primary
        isPopupVisible || isPressed -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val gestureModifier = if (canIncrease) {
        Modifier.pointerInput(canIncrease) {
            val longPressMs = min(SLIDE_LONG_PRESS_TIMEOUT_MS, viewConfiguration.longPressTimeoutMillis)
            val touchSlop = viewConfiguration.touchSlop
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                isPressed = true
                var lastPos = down.position
                var upChangeConsumed = false
                val triggerResult = withTimeoutOrNull(longPressMs) {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            change?.consume()
                            upChangeConsumed = true
                            return@withTimeoutOrNull GESTURE_TAP
                        }
                        lastPos = change.position
                        val dx = abs(change.position.x - down.position.x)
                        val dy = abs(change.position.y - down.position.y)
                        if (dx > touchSlop || dy > touchSlop) {
                            return@withTimeoutOrNull GESTURE_CANCEL
                        }
                    }
                    @Suppress("UNREACHABLE_CODE")
                    GESTURE_CANCEL
                }

                when (triggerResult) {
                    GESTURE_TAP -> {
                        isPressed = false
                        if (upChangeConsumed) {
                            currentHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentOnClickIncrease()
                        }
                        return@awaitEachGesture
                    }
                    GESTURE_CANCEL -> {
                        isPressed = false
                        return@awaitEachGesture
                    }
                    null -> Unit
                }

                val options = currentSlideOptions
                if (options.isEmpty()) {
                    isPressed = false
                    return@awaitEachGesture
                }

                geometryHolder.offsetInAnchor = null
                geometryHolder.size = IntSize.Zero
                currentHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                isPopupVisible = true
                var lastHovered = hitTestSlideOption(
                    pointerLocalPos = lastPos,
                    anchorWidthPx = anchorSize.width.toFloat(),
                    anchorHeightPx = anchorSize.height.toFloat(),
                    popupOffset = geometryHolder.offsetInAnchor,
                    popupSize = geometryHolder.size,
                    optionCount = options.size,
                    itemWidthPx = itemWidthPx,
                    itemHeightPx = itemHeightPx,
                    cardPaddingPx = cardPaddingPx,
                    anchorGapPx = anchorGapPx.toFloat(),
                    sideGapPx = sideGapPx.toFloat(),
                    horizontalTolerancePx = horizontalTolerancePx,
                    verticalOvershootPx = verticalOvershootPx,
                )
                hoveredIndex = lastHovered

                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id }
                    if (change == null || !change.pressed) {
                        change?.consume()
                        break
                    }
                    change.consume()
                    lastPos = change.position
                    val nextHit = hitTestSlideOption(
                        pointerLocalPos = lastPos,
                        anchorWidthPx = anchorSize.width.toFloat(),
                        anchorHeightPx = anchorSize.height.toFloat(),
                        popupOffset = geometryHolder.offsetInAnchor,
                        popupSize = geometryHolder.size,
                        optionCount = options.size,
                        itemWidthPx = itemWidthPx,
                        itemHeightPx = itemHeightPx,
                        cardPaddingPx = cardPaddingPx,
                        anchorGapPx = anchorGapPx.toFloat(),
                        sideGapPx = sideGapPx.toFloat(),
                        horizontalTolerancePx = horizontalTolerancePx,
                        verticalOvershootPx = verticalOvershootPx,
                    )
                    if (nextHit != lastHovered) {
                        lastHovered = nextHit
                        hoveredIndex = nextHit
                        if (nextHit >= 0) {
                            currentHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                }

                val finalIndex = hoveredIndex
                isPopupVisible = false
                isPressed = false
                hoveredIndex = -1
                if (finalIndex in options.indices) {
                    currentHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    currentOnSelectOption(options[finalIndex])
                }
            }
        }
    } else if (isCompleteClickable) {
        Modifier.clickable {
            currentHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            currentOnClickComplete?.invoke()
        }
    } else {
        Modifier
    }

    var cachedSlideOptions by remember { mutableStateOf(slideOptions) }
    if (slideOptions.isNotEmpty()) {
        cachedSlideOptions = slideOptions
    }
    val popupVisibleState = remember { MutableTransitionState(false) }
    popupVisibleState.targetState = isPopupVisible && slideOptions.isNotEmpty()

    Box(modifier = Modifier.size(QuickAddButtonSize)) {
        Surface(
            modifier = Modifier
                .size(QuickAddButtonSize)
                .clip(MaterialTheme.shapes.small)
                .onSizeChanged { anchorSize = it }
                .semantics {
                    role = Role.Button
                    this.contentDescription = contentDescription
                    if (canIncrease) {
                        onClick {
                            currentOnClickIncrease()
                            true
                        }
                    } else if (isCompleteClickable) {
                        onClick {
                            currentOnClickComplete?.invoke()
                            true
                        }
                    }
                }
                .then(gestureModifier),
            shape = MaterialTheme.shapes.small,
            color = containerColor,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = vectorResource(if (canIncrease) Res.drawable.ic_add else Res.drawable.ic_action_done),
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        if ((popupVisibleState.currentState || popupVisibleState.targetState) && cachedSlideOptions.isNotEmpty()) {
            val positionProvider = remember(anchorGapPx, sideGapPx, screenMarginPx, geometryHolder) {
                object : PopupPositionProvider {
                    override fun calculatePosition(
                        anchorBounds: IntRect,
                        windowSize: IntSize,
                        layoutDirection: LayoutDirection,
                        popupContentSize: IntSize,
                    ): IntOffset {
                        val maxX = (windowSize.width - popupContentSize.width - screenMarginPx).coerceAtLeast(screenMarginPx)
                        val leftX = anchorBounds.left - sideGapPx - popupContentSize.width
                        val rightX = anchorBounds.right + sideGapPx
                        val preferredX = if (leftX >= screenMarginPx) leftX else rightX
                        val clampedX = preferredX.coerceIn(screenMarginPx, maxX)

                        val belowY = anchorBounds.bottom + anchorGapPx
                        val aboveY = anchorBounds.top - anchorGapPx - popupContentSize.height
                        val maxY = (windowSize.height - popupContentSize.height - screenMarginPx).coerceAtLeast(screenMarginPx)
                        val preferredY = if (belowY + popupContentSize.height <= windowSize.height - screenMarginPx) {
                            belowY
                        } else {
                            aboveY
                        }
                        val clampedY = preferredY.coerceIn(screenMarginPx, maxY)

                        geometryHolder.offsetInAnchor = IntOffset(
                            x = clampedX - anchorBounds.left,
                            y = clampedY - anchorBounds.top,
                        )
                        geometryHolder.size = popupContentSize
                        return IntOffset(clampedX, clampedY)
                    }
                }
            }

            Popup(
                popupPositionProvider = positionProvider,
                onDismissRequest = {
                    isPopupVisible = false
                    isPressed = false
                    hoveredIndex = -1
                },
                properties = PopupProperties(
                    focusable = false,
                    dismissOnBackPress = true,
                    dismissOnClickOutside = false,
                    clippingEnabled = false,
                ),
            ) {
                AnimatedVisibility(
                    visibleState = popupVisibleState,
                    enter = fadeIn(tween(durationMillis = 120)) + scaleIn(
                        initialScale = 0.92f,
                        animationSpec = tween(durationMillis = 120),
                    ),
                    exit = fadeOut(tween(durationMillis = 100)) + scaleOut(
                        targetScale = 0.92f,
                        animationSpec = tween(durationMillis = 100),
                    ),
                ) {
                    TrackingSlideEpisodePopup(
                        options = cachedSlideOptions,
                        hoveredIndex = hoveredIndex,
                    )
                }
            }
        }
    }
}

/**
 * 悬浮在 `+` 按钮左下方（底部空间不足时自动翻转至上方）、避开拇指遮挡的 iOS 风格逆序选集面板。
 *
 * @param options 逆序排列的话数选项列表（最高话数在顶部）。
 * @param hoveredIndex 当前手指悬停高亮的选项索引，`-1` 表示未命中任何选项。
 */
@Composable
private fun TrackingSlideEpisodePopup(
    options: ImmutableList<ComposeTrackingStepOption>,
    hoveredIndex: Int,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
        shadowElevation = 18.dp,
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(SlidePopupCardPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            options.forEachIndexed { index, option ->
                val isHovered = index == hoveredIndex
                val showTopDivider = index > 0 && !isHovered && (index - 1) != hoveredIndex
                val bgColor by animateColorAsState(
                    targetValue = if (isHovered) {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0f)
                    },
                    label = "SlideOptionBg",
                )
                val textColor by animateColorAsState(
                    targetValue = if (isHovered) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                    },
                    label = "SlideOptionText",
                )
                val itemScale by animateFloatAsState(
                    targetValue = if (isHovered) 1.08f else 1f,
                    label = "SlideOptionScale",
                )

                Box(
                    modifier = Modifier
                        .widthIn(min = SlidePopupItemWidth)
                        .height(SlidePopupItemHeight)
                        .clip(MaterialTheme.shapes.medium)
                        .background(bgColor),
                    contentAlignment = Alignment.Center,
                ) {
                    if (showTopDivider) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .width(SlidePopupItemWidth - SlidePopupDividerInset * 2)
                                .height(0.5.dp)
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f)),
                        )
                    }
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.titleLarge.tabularNums().copy(
                            fontSize = 20.sp,
                            fontWeight = if (isHovered) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = textColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier
                            .padding(horizontal = ContentMargin)
                            .graphicsLayer {
                                scaleX = itemScale
                                scaleY = itemScale
                            },
                    )
                }
            }
        }
    }
}

/**
 * 将锚点本地坐标中的指针位置映射到逆序弹出面板的选项索引。
 *
 * 横向命中范围同时覆盖弹出面板本身与右侧锚点按钮滑动通道，确保拇指直下滑动时也能清晰选集且不遮挡数字。
 *
 * @param pointerLocalPos 当前手指相对锚点按钮左上角的坐标。
 * @param anchorWidthPx 锚点按钮宽度（px）。
 * @param anchorHeightPx 锚点按钮高度（px）。
 * @param popupOffset 弹窗相对锚点左上角的真实偏移（首帧尚未测量完成时为 `null`）。
 * @param popupSize 弹窗真实尺寸（px）。
 * @param optionCount 可选项数量。
 * @param itemWidthPx 单项宽度估算值（px）。
 * @param itemHeightPx 单项高度（px）。
 * @param cardPaddingPx 弹窗内边距（px）。
 * @param anchorGapPx 弹窗与锚点之间的纵向间距（px）。
 * @param sideGapPx 弹窗与锚点之间的横向偏移间距（px）。
 * @param horizontalTolerancePx 允许横向偏移的容差（px）。
 * @param verticalOvershootPx 首尾项允许的上下轻微越界容差（px）。
 */
private fun hitTestSlideOption(
    pointerLocalPos: Offset,
    anchorWidthPx: Float,
    anchorHeightPx: Float,
    popupOffset: IntOffset?,
    popupSize: IntSize,
    optionCount: Int,
    itemWidthPx: Float,
    itemHeightPx: Float,
    cardPaddingPx: Float,
    anchorGapPx: Float,
    sideGapPx: Float,
    horizontalTolerancePx: Float,
    verticalOvershootPx: Float,
): Int {
    if (optionCount <= 0) return -1
    val estWidth = cardPaddingPx * 2f + itemWidthPx
    val cardLeft = popupOffset?.x?.toFloat() ?: (-sideGapPx - estWidth)
    val cardTop = popupOffset?.y?.toFloat() ?: (anchorHeightPx + anchorGapPx)
    val cardWidth = if (popupSize.width > 0) popupSize.width.toFloat() else estWidth
    val cardRight = cardLeft + cardWidth

    val hitLeft = min(cardLeft, 0f) - horizontalTolerancePx
    val hitRight = max(cardRight, anchorWidthPx) + horizontalTolerancePx
    if (pointerLocalPos.x < hitLeft || pointerLocalPos.x > hitRight) {
        return -1
    }

    val listTop = cardTop + cardPaddingPx
    val listBottom = listTop + optionCount * itemHeightPx
    if (pointerLocalPos.y < listTop - verticalOvershootPx || pointerLocalPos.y > listBottom + verticalOvershootPx) {
        return -1
    }
    val rawIndex = ((pointerLocalPos.y - listTop) / itemHeightPx).toInt()
    return rawIndex.coerceIn(0, optionCount - 1)
}

@Preview
@Composable
private fun PreviewSubjectTrackingBar() {
    PreviewColumn {
        SubjectTrackingBar(
            modifier = Modifier.padding(16.dp),
            status = 5,
            total = 12,
            button = "看到 5",
            onClickIncrease = {}
        )
        SubjectQuickTrackingBar(
            modifier = Modifier.padding(16.dp),
            status = 5,
            total = 12,
            airedCount = 8,
            slideOptions = persistentListOf(
                ComposeTrackingStepOption(3, "8"),
                ComposeTrackingStepOption(2, "7"),
                ComposeTrackingStepOption(1, "6"),
            ),
            onClickIncrease = {},
            onSelectOption = {},
        )
        SubjectQuickTrackingBar(
            modifier = Modifier.padding(16.dp),
            status = 12,
            total = 12,
            slideOptions = persistentListOf(),
            onClickIncrease = {},
            onSelectOption = {},
        )
    }
}
