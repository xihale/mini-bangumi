package top.xihale.bangumi.mini.shared.ui.component.image

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.DefaultAlpha
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.PlatformContext
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter.Companion.DefaultTransform
import coil3.compose.AsyncImagePainter.State
import coil3.compose.LocalPlatformContext
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import coil3.request.ImageRequest
import coil3.request.crossfade
import top.xihale.bangumi.mini.shared.core.utils.KotlinThumbHash
import top.xihale.bangumi.mini.shared.core.utils.noNull
import top.xihale.bangumi.mini.shared.ui.component.layout.state.BgmProgressIndicator
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionKeys
import top.xihale.bangumi.mini.shared.ui.component.navigation.trackSharedSourceBounds
import top.xihale.bangumi.mini.shared.ui.component.space.BrushVerticalTransparentToHalfBlack
import top.xihale.bangumi.mini.shared.ui.platform.component.image.rgbaToImageBitmap
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.LocalReducedMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.io.encoding.Base64

@Composable
fun produceThumbHashImage(key: Any?): ImageBitmap? {
    val imageBitmap by produceState<ImageBitmap?>(key1 = key, initialValue = null) {
        value = withContext(Dispatchers.Default) {
            try {
                val text = ThumbHashGenerator.generate(key.toString())
                val hashBytes = Base64.Mime.decode(text)
                val decoded = KotlinThumbHash.thumbHashToRGBA(hashBytes)
                rgbaToImageBitmap(decoded.width, decoded.height, decoded.rgba)
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
    }
    return imageBitmap
}

/**
 * 默认图片加载淡入过渡时长（毫秒）。
 */
const val DEFAULT_IMAGE_CROSSFADE_MS: Int = 150

/**
 * 根据当前是否启用减弱动态效果，解析图片加载淡入时长。
 *
 * @param reducedMotion 是否处于减弱动态效果模式；为 `true` 时返回 `0` 以关闭淡入过渡。
 */
fun resolveImageCrossfadeDurationMs(reducedMotion: Boolean): Int =
    if (reducedMotion) 0 else DEFAULT_IMAGE_CROSSFADE_MS

/**
 * 根据占位缓存键、内存缓存键与减弱动态效果状态，解析传递给 Coil 的请求模型。
 *
 * 当无需覆写任何请求参数时直接返回原始 [model]，避免列表滚动时额外分配 [ImageRequest]；
 * 当 [model] 已是 [ImageRequest] 时通过 `newBuilder()` 保留原有请求头、尺寸与变换配置。
 *
 * @param model 原始图片数据源。
 * @param platformContext 当前平台上下文。
 * @param placeholderMemoryCacheKey 可选占位内存缓存键。
 * @param resolvedCacheKey 解析后的内存缓存键。
 * @param shouldTrackSource 是否需要登记共享源边界与内存缓存键。
 * @param reducedMotion 是否启用减弱动态效果；为 `true` 时显式关闭 crossfade。
 */
internal fun resolveStateImageRequestModel(
    model: Any?,
    platformContext: PlatformContext,
    placeholderMemoryCacheKey: String?,
    resolvedCacheKey: String?,
    shouldTrackSource: Boolean,
    reducedMotion: Boolean,
): Any? {
    val needPlaceholder = !placeholderMemoryCacheKey.isNullOrBlank()
    val needMemoryKey = shouldTrackSource && !resolvedCacheKey.isNullOrBlank()
    val disableCrossfade = resolveImageCrossfadeDurationMs(reducedMotion) <= 0
    if (!needPlaceholder && !needMemoryKey && (!disableCrossfade || model == null)) {
        return model
    }
    return if (model is ImageRequest) {
        model.newBuilder().apply {
            if (needPlaceholder) placeholderMemoryCacheKey(placeholderMemoryCacheKey)
            if (needMemoryKey && model.memoryCacheKey.isNullOrBlank()) memoryCacheKey(resolvedCacheKey)
            if (disableCrossfade) crossfade(false)
        }.build()
    } else {
        ImageRequest.Builder(platformContext)
            .data(model)
            .apply {
                if (needPlaceholder) placeholderMemoryCacheKey(placeholderMemoryCacheKey)
                if (needMemoryKey) memoryCacheKey(resolvedCacheKey)
                if (disableCrossfade) crossfade(false)
            }
            .build()
    }
}

/**
 * 根据图片数据源生成与 Coil3 内存缓存对齐的缓存键。
 *
 * 用于 [StateImage] 与 `PreviewMainScreen` 共享缩略图内存缓存，确保展开首帧无黑屏闪烁。
 *
 * @param model 图片数据源（通常为 URL 字符串或 [ImageRequest]）。
 */
fun resolveImageMemoryCacheKey(model: Any?): String? = when (model) {
    is String -> model.trim().takeIf { it.isNotEmpty() }
    is ImageRequest -> model.memoryCacheKey ?: (model.data as? String)?.trim()?.takeIf { it.isNotEmpty() }
    else -> null
}

/**
 * 通用异步图片组件。
 *
 * 默认使用非子组合的 [AsyncImage] 配合纯色占位图，避免在列表/网格中触发嵌套 `SubcomposeLayout`。
 * 仅在显式开启 [blurLoading] 时回退到带 ThumbHash 占位图的子组合加载路径。
 *
 * @param model 图片数据源
 * @param modifier 修饰符
 * @param contentDescription 无障碍描述
 * @param shape 裁剪形状
 * @param blurLoading 是否启用 ThumbHash 模糊占位与加载指示器，默认关闭以降低首帧开销
 * @param transform 图片加载状态转换函数
 * @param alignment 对齐方式
 * @param contentScale 缩放模式
 * @param alpha 透明度
 * @param colorFilter 颜色滤镜
 * @param border 边框
 * @param filterQuality 采样过滤质量，默认使用性能更佳的 [FilterQuality.Low]
 * @param clipToBounds 是否裁剪到边界
 * @param containerColor 占位与背景色
 * @param placeholderMemoryCacheKey 可选的占位内存缓存 Key（用于从列表缩略图无缝过渡到大图）
 * @param sharedBoundsKey 可选的覆盖层原位展开源键（当列表缩略图与预览大图 URL 不同时传入大图 URL）
 * @param trackImageSource 是否向全局边界注册表登记当前图片在根窗口的位置与内存缓存键
 * @param sourceCornerRadius 登记源边界时附带的视觉圆角（默认 `0.dp`）
 */
@Composable
fun StateImage(
    model: Any?,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    shape: Shape = RectangleShape,
    blurLoading: Boolean = false,
    transform: (State) -> State = DefaultTransform,
    alignment: Alignment = Alignment.Center,
    contentScale: ContentScale = ContentScale.Crop,
    alpha: Float = DefaultAlpha,
    colorFilter: ColorFilter? = null,
    border: BorderStroke? = null,
    filterQuality: FilterQuality = FilterQuality.Low,
    clipToBounds: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    placeholderMemoryCacheKey: String? = null,
    sharedBoundsKey: String? = null,
    trackImageSource: Boolean = false,
    sourceCornerRadius: Dp = 0.dp,
) {
    val platformContext = LocalPlatformContext.current
    val reducedMotion = LocalReducedMotion.current
    val shouldTrackSource = trackImageSource || !sharedBoundsKey.isNullOrBlank()
    val resolvedCacheKey = remember(model) { resolveImageMemoryCacheKey(model) }
    val resolvedBoundsKey = remember(sharedBoundsKey, resolvedCacheKey, shouldTrackSource) {
        if (!shouldTrackSource) {
            null
        } else {
            val rawKey = sharedBoundsKey?.takeIf { it.isNotBlank() } ?: resolvedCacheKey
            rawKey?.let { SharedTransitionKeys.imageUrl(it) }
        }
    }
    val requestModel = remember(
        model,
        placeholderMemoryCacheKey,
        resolvedCacheKey,
        shouldTrackSource,
        reducedMotion,
        platformContext,
    ) {
        resolveStateImageRequestModel(
            model = model,
            platformContext = platformContext,
            placeholderMemoryCacheKey = placeholderMemoryCacheKey,
            resolvedCacheKey = resolvedCacheKey,
            shouldTrackSource = shouldTrackSource,
            reducedMotion = reducedMotion,
        )
    }
    val imageModifier = modifier
        .trackSharedSourceBounds(
            key = resolvedBoundsKey,
            cornerRadius = sourceCornerRadius,
            memoryCacheKey = resolvedCacheKey,
            enabled = shouldTrackSource,
        )
        .fillMaxSize()
        .clip(shape)
        .let { if (border != null) it.border(border, shape) else it }
        .background(containerColor)

    if (!blurLoading) {
        val placeholderPainter = remember(containerColor) { ColorPainter(containerColor) }
        val errorIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f)
        val errorPainter = remember(errorIconColor) { ErrorImagePlaceholderPainter(errorIconColor) }
        if (transform === DefaultTransform) {
            AsyncImage(
                modifier = imageModifier,
                model = requestModel,
                contentDescription = contentDescription,
                placeholder = placeholderPainter,
                error = errorPainter,
                alignment = alignment,
                contentScale = contentScale,
                alpha = alpha,
                colorFilter = colorFilter,
                filterQuality = filterQuality,
                clipToBounds = clipToBounds,
            )
        } else {
            val resolvedTransform = remember(transform, errorPainter) {
                { state: State ->
                    resolveErrorPlaceholderTransform(
                        state = state,
                        transform = transform,
                        errorPainter = errorPainter,
                    )
                }
            }
            AsyncImage(
                modifier = imageModifier,
                model = requestModel,
                contentDescription = contentDescription,
                transform = resolvedTransform,
                alignment = alignment,
                contentScale = contentScale,
                alpha = alpha,
                colorFilter = colorFilter,
                filterQuality = filterQuality,
                clipToBounds = clipToBounds,
            )
        }
        return
    }

    SubcomposeAsyncImage(
        modifier = imageModifier,
        model = requestModel,
        contentDescription = contentDescription,
        transform = transform,
        alignment = alignment,
        contentScale = contentScale,
        alpha = alpha,
        colorFilter = colorFilter,
        filterQuality = filterQuality,
        clipToBounds = clipToBounds,
        loading = {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                val imageBitmap = produceThumbHashImage(model.toString())
                if (imageBitmap != null) Image(
                    bitmap = imageBitmap,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                BgmProgressIndicator(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(3.dp),
                    strokeWidth = 2.dp
                )
            }
        },
        success = {
            SubcomposeAsyncImageContent()
        },
        error = {
            ErrorImagePlaceholder()
        }
    )
}

/**
 * 为自定义 [transform] 路径补充加载失败时的缺图占位图。
 *
 * 当 [transform] 返回 [State.Error] 且未指定自定义 [State.Error.painter] 时，自动回退为 [errorPainter]；
 * 已指定自定义错误画笔或其他加载状态则原样返回。
 *
 * @param state Coil 当前图片加载状态
 * @param transform 调用方传入的状态转换函数
 * @param errorPainter 默认缺图占位画笔
 */
internal fun resolveErrorPlaceholderTransform(
    state: State,
    transform: (State) -> State,
    errorPainter: Painter,
): State {
    val transformed = transform(state)
    return if (transformed is State.Error && transformed.painter == null) {
        transformed.copy(painter = errorPainter)
    } else {
        transformed
    }
}

/**
 * 图片加载失败时展示的轻量缺图占位图画笔。
 *
 * 复用 [drawErrorImagePlaceholder] 的矢量绘制逻辑，供非子组合 [AsyncImage] 路径直接作为错误占位图使用。
 *
 * @param color 缺图图标的基础绘制颜色
 */
internal class ErrorImagePlaceholderPainter(
    private val color: Color,
) : Painter() {
    private var currentAlpha: Float = DefaultAlpha

    override val intrinsicSize: Size = Size.Unspecified

    override fun applyAlpha(alpha: Float): Boolean {
        currentAlpha = alpha.coerceIn(0f, 1f)
        return true
    }

    override fun DrawScope.onDraw() {
        drawErrorImagePlaceholder(color = color.copy(alpha = color.alpha * currentAlpha))
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ErrorImagePlaceholderPainter) return false
        return color == other.color
    }

    override fun hashCode(): Int = color.hashCode()
}

/**
 * 在当前 [DrawScope] 中居中绘制轻量缺图矢量图形。
 *
 * 当绘制区域宽高非正数时直接返回，避免未完成测量阶段产生异常描边。
 *
 * @param color 图形绘制颜色
 */
internal fun DrawScope.drawErrorImagePlaceholder(color: Color) {
    if (!(size.width > 0f && size.height > 0f) || size.minDimension <= 0f) return
    val iconSize = minOf(size.width, size.height) * 0.34f
    val center = Offset(size.width / 2f, size.height / 2f)
    val width = iconSize
    val height = iconSize * 0.72f
    val left = center.x - width / 2f
    val top = center.y - height / 2f
    val strokeWidth = (iconSize * 0.055f).coerceAtLeast(1f)
    val cornerRadius = iconSize * 0.08f

    drawRoundRect(
        color = color,
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(cornerRadius),
        style = Stroke(width = strokeWidth),
    )
    drawCircle(
        color = color,
        radius = iconSize * 0.07f,
        center = Offset(left + width * 0.72f, top + height * 0.28f),
    )
    drawLine(
        color = color,
        start = Offset(left + width * 0.16f, top + height * 0.76f),
        end = Offset(left + width * 0.4f, top + height * 0.52f),
        strokeWidth = strokeWidth,
    )
    drawLine(
        color = color,
        start = Offset(left + width * 0.4f, top + height * 0.52f),
        end = Offset(left + width * 0.62f, top + height * 0.74f),
        strokeWidth = strokeWidth,
    )
    drawLine(
        color = color,
        start = Offset(left + width * 0.62f, top + height * 0.74f),
        end = Offset(left + width * 0.78f, top + height * 0.59f),
        strokeWidth = strokeWidth,
    )
}

/**
 * 图片加载失败时展示的轻量缺图占位图。
 *
 * 图形采用通用的 Broken Image 语义，并保持透明背景，避免干扰页面中的封面布局。
 */
@Composable
private fun ErrorImagePlaceholder() {
    val color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f)

    Canvas(modifier = Modifier.fillMaxSize()) {
        drawErrorImagePlaceholder(color = color)
    }
}


private val DefaultInfoImageAutoSize: TextAutoSize = TextAutoSize.StepBased(
    minFontSize = 6.sp,
    maxFontSize = 14.sp,
    stepSize = 0.5.sp,
)

@Composable
fun InfoImage(
    model: Any?,
    modifier: Modifier = Modifier,
    text: String? = null,
    textStyle: TextStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
    textPadding: Dp = ContentMarginHalf,
    textMaxLines: Int = 1,
    textAutoSize: TextAutoSize? = DefaultInfoImageAutoSize,
    contentScale: ContentScale = ContentScale.Crop,
    alignment: Alignment = Alignment.TopCenter,
    shape: Shape = MaterialTheme.shapes.small,
    contentDescription: String? = text,
    aspectRatio: Float = 32 / 45f,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable (BoxScope.() -> Unit)? = null
) {
    val resolvedAutoSize = remember(textAutoSize, textStyle.fontSize) {
        if (textAutoSize === DefaultInfoImageAutoSize && textStyle.fontSize != 14.sp) {
            TextAutoSize.StepBased(
                minFontSize = 6.sp,
                maxFontSize = textStyle.fontSize,
                stepSize = 0.5.sp,
            )
        } else {
            textAutoSize
        }
    }

    Box(
        modifier = modifier
            .aspectRatio(aspectRatio)
            .clip(shape)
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
    ) {
        StateImage(
            modifier = Modifier.fillMaxSize(),
            model = model,
            contentDescription = contentDescription,
            contentScale = contentScale,
            alignment = alignment,
            shape = RectangleShape,
        )

        if (!text.isNullOrBlank()) Text(
            modifier = Modifier
                .fillMaxWidth()
                .background(BrushVerticalTransparentToHalfBlack)
                .padding(horizontal = textPadding)
                .padding(bottom = textPadding, top = textPadding * 3)
                .align(Alignment.BottomCenter),
            text = text,
            autoSize = resolvedAutoSize,
            style = textStyle,
            maxLines = textMaxLines,
            overflow = TextOverflow.Ellipsis,
        )

        content?.invoke(this)
    }
}
