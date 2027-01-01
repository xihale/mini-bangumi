package top.xihale.bangumi.mini.shared.ui.component.layout

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.DrawScope.Companion.DefaultFilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.shared.ui.component.image.ImageColorState
import top.xihale.bangumi.mini.shared.ui.platform.component.image.BlurImage

/**
 * 模糊头部背景遮罩配置。
 */
@Immutable
sealed interface BgmBlurredHeaderScrim {
    /**
     * 根据背景图明暗自适应切换黑白遮罩，并对遮罩色与前景色应用过渡动画。
     *
     * @param stops 垂直渐变色标列表，每项为 `(fraction, alpha)`，至少包含两个色标。
     * @param durationMillis 遮罩与前景色过渡动画时长（毫秒）。
     */
    @Immutable
    data class Adaptive(
        val stops: List<Pair<Float, Float>>,
        val durationMillis: Int = 220,
    ) : BgmBlurredHeaderScrim

    /**
     * 使用固定颜色列表绘制静态垂直渐变遮罩，直接提供未动画化的 [ImageColorState.contentColor]。
     *
     * @param colors 垂直渐变颜色列表，至少包含两种颜色。
     */
    @Immutable
    data class Static(
        val colors: List<Color>,
    ) : BgmBlurredHeaderScrim
}

/**
 * 带模糊背景图、垂直渐变遮罩、可选底部 Surface 过渡与自适应 [LocalContentColor] 的详情页头部容器。
 *
 * @param model 模糊背景图片数据源。
 * @param contentDescription 模糊背景图片无障碍描述。
 * @param imageColorState 背景图亮度颜色状态，用于接收图片加载回调并决定前景文字颜色。
 * @param scrim 垂直渐变遮罩策略，支持 [BgmBlurredHeaderScrim.Adaptive] 与 [BgmBlurredHeaderScrim.Static]。
 * @param modifier 容器布局修饰符。
 * @param contentScale 模糊背景图缩放模式，默认 [ContentScale.FillBounds]。
 * @param filterQuality 模糊背景图采样质量，默认 [DefaultFilterQuality]。
 * @param androidSampling Android API < 32 模糊降采样倍率，默认 `5f`。
 * @param placeholderMemoryCacheKey 可选占位图内存缓存 Key。
 * @param bottomSurfaceFadeHeight 底部向 `MaterialTheme.colorScheme.surface` 过渡的渐变高度，`0.dp` 表示不绘制。
 * @param content 头部前景内容槽位。
 */
@Composable
fun BgmBlurredHeaderBox(
    model: Any?,
    contentDescription: String?,
    imageColorState: ImageColorState,
    scrim: BgmBlurredHeaderScrim,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.FillBounds,
    filterQuality: FilterQuality = DefaultFilterQuality,
    androidSampling: Float = 5f,
    placeholderMemoryCacheKey: String? = null,
    bottomSurfaceFadeHeight: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val hasImage = hasBlurredHeaderImage(model)

    val scrimModifier = when (scrim) {
        is BgmBlurredHeaderScrim.Adaptive -> {
            val scrimColorState = animateColorAsState(
                targetValue = resolveAdaptiveScrimTargetColor(
                    hasImage = hasImage,
                    headerContentColor = imageColorState.contentColor,
                    surfaceColor = surfaceColor,
                ),
                animationSpec = tween(durationMillis = scrim.durationMillis),
                label = "BlurredHeaderScrim",
            )
            val maskBrush = remember(scrim.stops, hasImage) {
                if (hasImage && scrim.stops.size >= 2) {
                    val maskStops = buildAdaptiveScrimColorStops(
                        stops = scrim.stops,
                        scrimColor = Color.White,
                        hasImage = true,
                    )
                    Brush.verticalGradient(*maskStops)
                } else {
                    null
                }
            }
            if (maskBrush != null) {
                Modifier.drawBehind {
                    drawRect(
                        brush = maskBrush,
                        colorFilter = ColorFilter.tint(scrimColorState.value),
                    )
                }
            } else {
                null
            }
        }

        is BgmBlurredHeaderScrim.Static -> {
            val staticBrush = remember(scrim.colors) {
                if (scrim.colors.size >= 2) {
                    Brush.verticalGradient(
                        colors = scrim.colors,
                        startY = 0f,
                        endY = Float.POSITIVE_INFINITY,
                    )
                } else {
                    null
                }
            }
            staticBrush?.let { Modifier.background(it) }
        }
    }

    Box(modifier = modifier) {
        BlurImage(
            modifier = Modifier.matchParentSize(),
            model = model,
            contentScale = contentScale,
            filterQuality = filterQuality,
            contentDescription = contentDescription,
            androidSampling = androidSampling,
            placeholderMemoryCacheKey = placeholderMemoryCacheKey,
            onState = imageColorState.onImageState,
        )

        if (scrimModifier != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .then(scrimModifier),
            )
        }

        if (bottomSurfaceFadeHeight > 0.dp) {
            val bottomFadeBrush = remember(surfaceColor) {
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        surfaceColor,
                    ),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(bottomSurfaceFadeHeight)
                    .align(Alignment.BottomCenter)
                    .background(bottomFadeBrush),
            )
        }

        CompositionLocalProvider(LocalContentColor provides imageColorState.contentColor) {
            content()
        }
    }
}

internal fun hasBlurredHeaderImage(model: Any?): Boolean = when (model) {
    null -> false
    is CharSequence -> model.isNotBlank()
    else -> true
}

internal fun resolveAdaptiveScrimTargetColor(
    hasImage: Boolean,
    headerContentColor: Color,
    surfaceColor: Color,
): Color = if (!hasImage) {
    surfaceColor
} else if (headerContentColor == Color.White) {
    Color.Black
} else {
    Color.White
}

internal fun buildAdaptiveScrimColorStops(
    stops: List<Pair<Float, Float>>,
    scrimColor: Color,
    hasImage: Boolean,
): Array<Pair<Float, Color>> = stops.map { (fraction, alpha) ->
    fraction to scrimColor.copy(alpha = if (hasImage) alpha else 0f)
}.toTypedArray()
