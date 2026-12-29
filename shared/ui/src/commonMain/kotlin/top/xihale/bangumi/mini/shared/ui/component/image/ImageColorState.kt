package top.xihale.bangumi.mini.shared.ui.component.image

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import coil3.Image
import coil3.compose.AsyncImagePainter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.xihale.bangumi.mini.shared.ui.platform.component.image.computeAverageLuminance
import top.xihale.bangumi.mini.shared.ui.theme.currentInDarkTheme

/**
 * 用于背景区域根据模糊背景图的明暗自动决定文字颜色。
 *
 * - 背景偏暗 → 文字为白色
 * - 背景偏亮 → 文字为黑色
 *
 * 使用方式：
 * ```
 * val imageColorState = rememberImageColorState()
 * BlurImage(onState = imageColorState.onImageState, ...)
 * CompositionLocalProvider(LocalContentColor provides imageColorState.contentColor) {
 *     Text(...)
 * }
 * ```
 *
 * @param initialColor 亮度计算完成前的初始文字颜色
 */
@Stable
class ImageColorState(initialColor: Color = Color.White) {
    /**
     * 背景上文字应使用的颜色。
     */
    var contentColor: Color by mutableStateOf(initialColor)
        private set

    /**
     * 待在后台线程计算平均亮度的最新图片。
     */
    internal var pendingImage: Image? by mutableStateOf(null)
        private set

    /**
     * 传递给 BlurImage 的 onState 回调。
     */
    val onImageState: (AsyncImagePainter.State) -> Unit = { state ->
        if (state is AsyncImagePainter.State.Success) {
            pendingImage = state.result.image
        }
    }

    /**
     * 根据后台线程计算出的平均亮度更新文字颜色。
     *
     * @param luminance 图片感知亮度（0f~1f）
     */
    internal fun applyLuminance(luminance: Float) {
        // 亮度阈值：0.58 以下认为是深色背景，配合暗渐变遮罩优先保持柔和白色文字避免闪烁
        contentColor = if (luminance < 0.58f) Color.White else Color.Black
    }
}

/**
 * 记住一个 [ImageColorState] 实例，并在 [Dispatchers.Default] 上异步计算背景图平均亮度，
 * 避免在主线程拷贝 `HARDWARE` Bitmap 造成首帧卡顿。
 */
@Composable
fun rememberImageColorState(): ImageColorState {
    val inDarkTheme = currentInDarkTheme()
    val state = remember(inDarkTheme) {
        ImageColorState(if (inDarkTheme) Color.White else Color.Black)
    }
    LaunchedEffect(state, state.pendingImage) {
        val image = state.pendingImage ?: return@LaunchedEffect
        val luminance = withContext(Dispatchers.Default) {
            computeAverageLuminance(image)
        }
        state.applyLuminance(luminance)
    }
    return state
}
