package top.xihale.bangumi.mini.features.user.page

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState

private val KawaiiTvGradientColors = listOf(Color(0xFFF857A6), Color(0xFFFF5858))
private val StaticZeroFloatState: State<Float> = mutableFloatStateOf(0f)

@Composable
fun AnimatedKawaiiTV(modifier: Modifier = Modifier) {
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val isActive = lifecycleState.isAtLeast(Lifecycle.State.STARTED)

    // 仅在生命周期可见时驱动无限动画，并保持 State 引用，将每帧读取下沉到绘制阶段。
    val bodyRotation: State<Float>
    val leftAntennaRotation: State<Float>
    val rightAntennaRotation: State<Float>
    val mouthOffsetY: State<Float>
    if (isActive) {
        val infiniteTransition = rememberInfiniteTransition(label = "KawaiiTVTransition")
        bodyRotation = infiniteTransition.animateFloat(
            initialValue = -3f,
            targetValue = 3f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "BodyRotation"
        )
        leftAntennaRotation = infiniteTransition.animateFloat(
            initialValue = -5f,
            targetValue = 10f,
            animationSpec = infiniteRepeatable(
                animation = keyframes {
                    durationMillis = 1500
                    -5f at 0
                    10f at 700
                    -5f at 1000
                    -5f at 1500
                },
                repeatMode = RepeatMode.Restart
            ),
            label = "LeftAntennaRotation"
        )
        rightAntennaRotation = infiniteTransition.animateFloat(
            initialValue = 5f,
            targetValue = -10f,
            animationSpec = infiniteRepeatable(
                animation = keyframes {
                    durationMillis = 1800
                    5f at 0
                    5f at 300
                    -10f at 1000
                    5f at 1300
                    5f at 1800
                },
                repeatMode = RepeatMode.Restart
            ),
            label = "RightAntennaRotation"
        )
        mouthOffsetY = infiniteTransition.animateFloat(
            initialValue = -1.5f,
            targetValue = 1.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 600, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "MouthOffset"
        )
    } else {
        bodyRotation = StaticZeroFloatState
        leftAntennaRotation = StaticZeroFloatState
        rightAntennaRotation = StaticZeroFloatState
        mouthOffsetY = StaticZeroFloatState
    }

    val pointerPath = remember { Path() }
    val leftEyePath = remember { Path() }
    val rightEyePath = remember { Path() }
    val mouthPath = remember { Path() }
    val gradientHolder = remember { arrayOfNulls<Brush>(1) }
    val cachedSize = remember { FloatArray(2) { -1f } }

    Canvas(modifier = modifier) {
        val strokeWidth = size.width * 0.05f
        val gradientBrush = if (
            gradientHolder[0] != null &&
            cachedSize[0] == size.width &&
            cachedSize[1] == size.height
        ) {
            gradientHolder[0]!!
        } else {
            Brush.linearGradient(
                colors = KawaiiTvGradientColors,
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            ).also {
                gradientHolder[0] = it
                cachedSize[0] = size.width
                cachedSize[1] = size.height
            }
        }

        // 以画布中心为原点进行绘制和旋转
        withTransform({
            translate(center.x, center.y)
            // 应用身体摇晃
            rotate(bodyRotation.value, pivot = Offset(0f, size.height * 0.45f))
        }) {

            // 绘制电视所有部分
            drawTvBody(gradientBrush, strokeWidth, pointerPath)
            drawAntennas(gradientBrush, strokeWidth, leftAntennaRotation.value, rightAntennaRotation.value)
            drawFace(gradientBrush, strokeWidth, mouthOffsetY.value, leftEyePath, rightEyePath, mouthPath)
        }
    }
}

private fun DrawScope.drawTvBody(brush: Brush, strokeWidth: Float, pointerPath: Path) {
    val width = size.width
    val height = size.height

    // 主体
    val bodyWidth = width * 0.9f
    val bodyHeight = height * 0.7f
    drawRoundRect(
        brush = brush,
        topLeft = Offset(-bodyWidth / 2, -height * 0.35f),
        size = Size(bodyWidth, bodyHeight),
        cornerRadius = CornerRadius(width * 0.1f),
        style = Stroke(width = strokeWidth)
    )

    // 顶部凸起
    val topWidth = width * 0.3f
    val topHeight = height * 0.1f
    drawRoundRect(
        brush = brush,
        topLeft = Offset(-topWidth / 2, -height * 0.45f),
        size = Size(topWidth, topHeight),
        cornerRadius = CornerRadius(width * 0.05f),
        style = Stroke(width = strokeWidth)
    )

    // 屏幕下方作为对话框尖角
    pointerPath.reset()
    pointerPath.moveTo(-width * 0.15f, height * 0.35f)
    pointerPath.lineTo(0f, height * 0.5f)
    pointerPath.lineTo(width * 0.15f, height * 0.35f)
    drawPath(path = pointerPath, brush = brush, style = Stroke(width = strokeWidth))
}

private fun DrawScope.drawAntennas(brush: Brush, strokeWidth: Float, leftRotation: Float, rightRotation: Float) {
    val width = size.width
    val height = size.height

    // 左天线
    withTransform({
        // 围绕天线底部旋转
        rotate(leftRotation, pivot = Offset(-width * 0.1f, -height * 0.45f))
    }) {
        drawLine(
            brush = brush,
            start = Offset(-width * 0.1f, -height * 0.45f),
            end = Offset(-width * 0.3f, -height * 0.65f),
            strokeWidth = strokeWidth
        )
    }

    // 右天线
    withTransform({
        rotate(rightRotation, pivot = Offset(width * 0.1f, -height * 0.45f))
    }) {
        drawLine(
            brush = brush,
            start = Offset(width * 0.1f, -height * 0.45f),
            end = Offset(width * 0.3f, -height * 0.65f),
            strokeWidth = strokeWidth
        )
    }
}

private fun DrawScope.drawFace(
    brush: Brush,
    strokeWidth: Float,
    mouthOffsetY: Float,
    leftEyePath: Path,
    rightEyePath: Path,
    mouthPath: Path,
) {
    val width = size.width
    val eyeWidth = width * 0.15f
    val eyeHeight = width * 0.15f

    // 左眼 >
    leftEyePath.reset()
    leftEyePath.moveTo(-width * 0.3f, -eyeHeight / 2)
    leftEyePath.lineTo(-width * 0.3f + eyeWidth, 0f)
    leftEyePath.lineTo(-width * 0.3f, eyeHeight / 2)
    drawPath(path = leftEyePath, brush = brush, style = Stroke(width = strokeWidth))

    // 右眼 <
    rightEyePath.reset()
    rightEyePath.moveTo(width * 0.3f, -eyeHeight / 2)
    rightEyePath.lineTo(width * 0.3f - eyeWidth, 0f)
    rightEyePath.lineTo(width * 0.3f, eyeHeight / 2)
    drawPath(path = rightEyePath, brush = brush, style = Stroke(width = strokeWidth))

    // 嘴巴 ~
    val startX = -width * 0.15f
    val endX = width * 0.15f
    val baseY = width * 0.18f + mouthOffsetY
    mouthPath.reset()
    mouthPath.moveTo(startX, baseY)
    mouthPath.cubicTo(
        x1 = startX + (endX - startX) * 0.33f, y1 = baseY - width * 0.08f,
        x2 = startX + (endX - startX) * 0.66f, y2 = baseY + width * 0.08f,
        x3 = endX, y3 = baseY
    )
    drawPath(path = mouthPath, brush = brush, style = Stroke(width = strokeWidth))
}
