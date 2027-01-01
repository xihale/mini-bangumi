package top.xihale.bangumi.mini.shared.ui.platform.component.image

import android.content.Context
import android.os.Build
import androidx.annotation.IntRange
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.request.transformations
import coil3.size.Precision
import coil3.size.Scale
import coil3.size.Size
import top.xihale.bangumi.mini.shared.ui.platform.theme.LocalReducedMotion
import kotlin.math.cos
import kotlin.math.sin

private const val BLUR_MAX_DECODE_PX = 256

actual fun rgbaToImageBitmap(width: Int, height: Int, rgba: ByteArray): ImageBitmap? {
    if (width <= 0 || height <= 0) return null
    // 创建 Android Bitmap
    val bitmap = createBitmap(width, height)

    // 将 ByteArray 转为 IntArray (Android Bitmap 需要 int 颜色值)
    val pixels = IntArray(width * height)
    for (i in pixels.indices) {
        val r = rgba[i * 4].toInt() and 0xFF
        val g = rgba[i * 4 + 1].toInt() and 0xFF
        val b = rgba[i * 4 + 2].toInt() and 0xFF
        val a = rgba[i * 4 + 3].toInt() and 0xFF
        // Android Color Int: AARRGGBB
        pixels[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
    }

    bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
    return bitmap.asImageBitmap()
}

actual fun Modifier.fastBlur(radius: Dp): Modifier {
    if (radius <= 0.dp || radius == Dp.Unspecified) return this
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) this.blur(radius) else {
        val alpha = (radius.value / 32f).coerceIn(0f, 0.4f)
        drawWithContent {
            drawContent()
            val angleInDegrees = -45f
            val angleInRad = Math.toRadians(angleInDegrees.toDouble())
            val endX = cos(angleInRad).toFloat() * size.width
            val endY = sin(angleInRad).toFloat() * size.height

            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Black.copy(alpha = alpha), Color.White.copy(alpha = alpha)),
                    start = Offset.Zero,
                    end = Offset(endX, endY)
                )
            )
        }
    }
}

@Composable
actual fun BlurImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier,
    transform: (AsyncImagePainter.State) -> AsyncImagePainter.State,
    onState: ((AsyncImagePainter.State) -> Unit)?,
    alignment: Alignment,
    contentScale: ContentScale,
    alpha: Float,
    colorFilter: ColorFilter?,
    filterQuality: FilterQuality,
    clipToBounds: Boolean,
    radius: Dp,
    @IntRange(0, 25) androidRadius: Int,
    androidSampling: Float,
    placeholderMemoryCacheKey: String?,
) {
    val context = LocalContext.current
    val reducedMotion = LocalReducedMotion.current

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val requestModel = remember(model, placeholderMemoryCacheKey, reducedMotion, context) {
            buildApi31BlurImageRequest(
                context = context,
                model = model,
                placeholderMemoryCacheKey = placeholderMemoryCacheKey,
                reducedMotion = reducedMotion,
            )
        }
        AsyncImage(
            model = requestModel,
            contentDescription = contentDescription,
            modifier = modifier.then(Modifier.blur(radius)),
            transform = transform,
            onState = onState,
            alignment = alignment,
            contentScale = contentScale,
            alpha = alpha,
            colorFilter = colorFilter,
            filterQuality = filterQuality,
            clipToBounds = clipToBounds
        )
    } else {
        AsyncImage(
            model = remember(model, placeholderMemoryCacheKey, androidRadius, androidSampling, reducedMotion, context) {
                buildLegacyBlurImageRequest(
                    context = context,
                    model = model,
                    placeholderMemoryCacheKey = placeholderMemoryCacheKey,
                    androidRadius = androidRadius,
                    androidSampling = androidSampling,
                    reducedMotion = reducedMotion,
                )
            },
            contentDescription = contentDescription,
            modifier = modifier,
            transform = transform,
            onState = onState,
            alignment = alignment,
            contentScale = contentScale,
            alpha = alpha,
            colorFilter = colorFilter,
            filterQuality = filterQuality,
            clipToBounds = clipToBounds
        )
    }
}

/**
 * 构建 Android API 31+ 模糊背景使用的 Coil [ImageRequest]。
 *
 * 背景模糊无需原图分辨率，限制解码尺寸可大幅降低纹理显存与亮度采样拷贝开销；
 * 当启用减弱动态效果时显式关闭 crossfade 过渡。
 *
 * @param context Android 上下文。
 * @param model 原始图片数据源。
 * @param placeholderMemoryCacheKey 可选占位内存缓存键。
 * @param reducedMotion 是否处于减弱动态效果模式。
 */
internal fun buildApi31BlurImageRequest(
    context: Context,
    model: Any?,
    placeholderMemoryCacheKey: String?,
    reducedMotion: Boolean,
): ImageRequest {
    val builder = if (model is ImageRequest) {
        model.newBuilder()
    } else {
        ImageRequest.Builder(context).data(model)
    }
    if (!placeholderMemoryCacheKey.isNullOrBlank()) {
        builder.placeholderMemoryCacheKey(placeholderMemoryCacheKey)
    }
    if (reducedMotion) {
        builder.crossfade(false)
    }
    return builder
        .size(Size(BLUR_MAX_DECODE_PX, BLUR_MAX_DECODE_PX))
        .precision(Precision.INEXACT)
        .build()
}

/**
 * 构建 Android API 31 以下软件模糊背景使用的 Coil [ImageRequest]。
 *
 * 当启用减弱动态效果时显式关闭 crossfade 过渡。
 *
 * @param context Android 上下文。
 * @param model 原始图片数据源。
 * @param placeholderMemoryCacheKey 可选占位内存缓存键。
 * @param androidRadius 模糊半径。
 * @param androidSampling 采样缩放因子。
 * @param reducedMotion 是否处于减弱动态效果模式。
 */
internal fun buildLegacyBlurImageRequest(
    context: Context,
    model: Any?,
    placeholderMemoryCacheKey: String?,
    androidRadius: Int,
    androidSampling: Float,
    reducedMotion: Boolean,
): ImageRequest {
    val builder = if (model is ImageRequest) {
        model.newBuilder()
    } else {
        ImageRequest.Builder(context).data(model)
    }
    if (!placeholderMemoryCacheKey.isNullOrBlank()) {
        builder.placeholderMemoryCacheKey(placeholderMemoryCacheKey)
    }
    if (reducedMotion) {
        builder.crossfade(false)
    }
    return builder
        .scale(Scale.FIT)
        .transformations(
            BlurTransformation(
                radius = androidRadius.toFloat(),
                sampling = androidSampling
            )
        )
        .build()
}

