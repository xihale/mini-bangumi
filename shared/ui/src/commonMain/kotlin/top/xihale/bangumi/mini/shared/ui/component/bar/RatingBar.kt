package top.xihale.bangumi.mini.shared.ui.component.bar

import androidx.annotation.FloatRange
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.ic_action_star
import top.xihale.bangumi.mini.core_resource.resources.ic_action_star_border
import top.xihale.bangumi.mini.core_resource.resources.ic_action_star_half
import top.xihale.bangumi.mini.shared.ui.theme.semanticColors
import org.jetbrains.compose.resources.vectorResource
import kotlin.math.roundToInt

@Immutable
private data class HalfCutoutShape(private val ratio: Float) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        return Outline.Rectangle(Rect(Offset.Zero, Size((size.width * ratio), size.height)))
    }
}

@Composable
fun RatingBar(
    @FloatRange(from = 0.0, to = 10.0) value: Double,
    modifier: Modifier = Modifier,
    activeColor: Color = MaterialTheme.semanticColors.starGold,
    inactiveColor: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
    starSize: Dp = 24.dp,
) {
    val fiveScaleValue = value / 2
    val starIcon = vectorResource(Res.drawable.ic_action_star)

    Row(modifier = modifier) {
        for (i in 1..5) {
            val starValue = i.toDouble()
            val fillRatio = when {
                fiveScaleValue >= starValue -> 1.0f
                fiveScaleValue > starValue - 1 -> (fiveScaleValue - (starValue - 1)).toFloat()
                else -> 0.0f
            }

            when {
                fillRatio >= 1f -> {
                    Icon(
                        imageVector = starIcon,
                        contentDescription = null,
                        tint = activeColor,
                        modifier = Modifier.size(starSize),
                    )
                }

                fillRatio <= 0f -> {
                    Icon(
                        imageVector = starIcon,
                        contentDescription = null,
                        tint = inactiveColor,
                        modifier = Modifier.size(starSize),
                    )
                }

                else -> {
                    val cutoutShape = remember(fillRatio) { HalfCutoutShape(fillRatio) }
                    Box(
                        modifier = Modifier.size(starSize),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = starIcon,
                            contentDescription = null,
                            tint = inactiveColor,
                            modifier = Modifier.size(starSize),
                        )
                        Icon(
                            imageVector = starIcon,
                            contentDescription = null,
                            tint = activeColor,
                            modifier = Modifier
                                .size(starSize)
                                .clip(cutoutShape),
                        )
                    }
                }
            }
        }
    }
}

/**
 * 根据横向拖拽位置计算半星刻度评分值（每颗星对应 2 分，范围 `0..stars * 2`）。
 *
 * @param positionX 指针相对评分条左边缘的横坐标（px）。
 * @param widthPx 评分条容器总宽度（px）。
 * @param stars 星级总数。
 */
internal fun resolveSeekBarRating(
    positionX: Float,
    widthPx: Int,
    stars: Int,
): Int? {
    if (widthPx <= 0 || stars <= 0) return null
    val x = positionX.coerceIn(0f, widthPx.toFloat())
    val widthPerStar = widthPx.toFloat() / stars
    return ((x / widthPerStar) * 2f).roundToInt().coerceIn(0, stars * 2)
}

/**
 * 计算下一次应当回调的新评分值；若输入无效或与上次已发射评分相同则返回 `null`。
 *
 * @param lastEmittedRating 上一次已发射或当前基线评分。
 * @param positionX 指针相对评分条左边缘的横坐标（px）。
 * @param widthPx 评分条容器总宽度（px）。
 * @param stars 星级总数。
 */
internal fun resolveNextEmittedRating(
    lastEmittedRating: Int?,
    positionX: Float,
    widthPx: Int,
    stars: Int,
): Int? {
    val newRating = resolveSeekBarRating(
        positionX = positionX,
        widthPx = widthPx,
        stars = stars,
    ) ?: return null
    return if (newRating != lastEmittedRating) newRating else null
}

@Composable
fun RatingSeekBar(
    rating: Int,
    onRatingChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
    stars: Int = 5,
    starSize: Dp = 24.dp,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Center,
    verticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
) {
    val starIcon = vectorResource(Res.drawable.ic_action_star)
    val starHalfIcon = vectorResource(Res.drawable.ic_action_star_half)
    val starBorderIcon = vectorResource(Res.drawable.ic_action_star_border)
    val currentRating by rememberUpdatedState(rating)
    val currentOnRatingChanged by rememberUpdatedState(onRatingChanged)
    val currentHaptic by rememberUpdatedState(LocalHapticFeedback.current)

    Row(
        modifier = modifier
            .wrapContentWidth()
            .pointerInput(stars) {
                var lastEmittedRating: Int? = null
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        lastEmittedRating = currentRating
                        val nextRating = resolveNextEmittedRating(
                            lastEmittedRating = lastEmittedRating,
                            positionX = offset.x,
                            widthPx = size.width,
                            stars = stars,
                        )
                        if (nextRating != null) {
                            lastEmittedRating = nextRating
                            currentHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentOnRatingChanged(nextRating)
                        }
                    },
                    onHorizontalDrag = { change, _ ->
                        val baseline = lastEmittedRating ?: currentRating
                        val nextRating = resolveNextEmittedRating(
                            lastEmittedRating = baseline,
                            positionX = change.position.x,
                            widthPx = size.width,
                            stars = stars,
                        )
                        if (nextRating != null) {
                            lastEmittedRating = nextRating
                            currentHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentOnRatingChanged(nextRating)
                        }
                    },
                    onDragEnd = { lastEmittedRating = null },
                    onDragCancel = { lastEmittedRating = null },
                )
            },
        horizontalArrangement = horizontalArrangement,
        verticalAlignment = verticalAlignment
    ) {
        for (i in 1..stars) {
            val icon = when {
                i * 2 <= rating -> starIcon
                i * 2 - 1 == rating -> starHalfIcon
                else -> starBorderIcon
            }
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier
                    .size(starSize)
                    .clip(CircleShape)
                    .clickable { onRatingChanged(i * 2) },
                tint = MaterialTheme.semanticColors.starGold
            )
        }
    }
}
