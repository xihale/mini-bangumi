package top.xihale.bangumi.mini.shared.ui.platform.component.image

import android.graphics.Bitmap.Config
import android.graphics.Bitmap.createBitmap
import android.graphics.Paint
import androidx.core.graphics.applyCanvas
import coil3.Bitmap
import coil3.size.Size
import coil3.transform.Transformation
import kotlin.math.abs

/**
 * 基于纯 Kotlin StackBlur 的图片模糊变换，用于 Android API 24–30 的降级模糊实现。
 *
 * @param radius 模糊半径，取值范围 `[0, 25]`。
 * @param sampling 下采样倍率，必须大于 `0`。
 */
class BlurTransformation @JvmOverloads constructor(
    private val radius: Float = DEFAULT_RADIUS,
    private val sampling: Float = DEFAULT_SAMPLING,
) : Transformation() {

    init {
        require(radius in 0.0..25.0) { "radius must be in [0, 25]." }
        require(sampling > 0) { "sampling must be > 0." }
    }

    @Suppress("NullableToStringCall")
    override val cacheKey = "${BlurTransformation::class.java.name}-$radius-$sampling"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val scaledWidth = (input.width / sampling).toInt().coerceAtLeast(1)
        val scaledHeight = (input.height / sampling).toInt().coerceAtLeast(1)
        val output = createBitmap(scaledWidth, scaledHeight, Config.ARGB_8888)
        output.applyCanvas {
            scale(1 / sampling, 1 / sampling)
            drawBitmap(input, 0f, 0f, paint)
        }

        val blurRadius = radius.toInt()
        if (blurRadius < 1 || (scaledWidth == 1 && scaledHeight == 1)) {
            return output
        }

        val pixels = IntArray(scaledWidth * scaledHeight)
        output.getPixels(pixels, 0, scaledWidth, 0, 0, scaledWidth, scaledHeight)
        stackBlurArgb(pixels, scaledWidth, scaledHeight, blurRadius)
        output.setPixels(pixels, 0, scaledWidth, 0, 0, scaledWidth, scaledHeight)

        return output
    }

    private companion object {
        private const val DEFAULT_RADIUS = 10f
        private const val DEFAULT_SAMPLING = 1f
    }
}

/**
 * 对 ARGB_8888 像素数组执行原地两遍（水平 + 垂直）StackBlur 模糊。
 *
 * @param pixels 按行主序存储的 ARGB 像素缓冲区。
 * @param width 图像宽度（像素）。
 * @param height 图像高度（像素）。
 * @param radius 模糊半径，小于 `1` 时直接返回不修改像素。
 */
internal fun stackBlurArgb(
    pixels: IntArray,
    width: Int,
    height: Int,
    radius: Int,
) {
    if (radius < 1 || width <= 0 || height <= 0 || (width == 1 && height == 1)) {
        return
    }
    val wh = width * height
    if (pixels.size < wh) {
        return
    }

    val wm = width - 1
    val hm = height - 1
    val div = radius + radius + 1
    val r1 = radius + 1
    val divsum = r1 * r1

    val a = IntArray(wh)
    val r = IntArray(wh)
    val g = IntArray(wh)
    val b = IntArray(wh)

    val vmin = IntArray(maxOf(width, height))
    val stackA = IntArray(div)
    val stackR = IntArray(div)
    val stackG = IntArray(div)
    val stackB = IntArray(div)

    var yw = 0
    var yi = 0

    for (y in 0 until height) {
        var asum = 0
        var rsum = 0
        var gsum = 0
        var bsum = 0
        var aoutsum = 0
        var routsum = 0
        var goutsum = 0
        var boutsum = 0
        var ainsum = 0
        var rinsum = 0
        var ginsum = 0
        var binsum = 0

        for (i in -radius..radius) {
            val p = pixels[yi + i.coerceIn(0, wm)]
            val pa = (p ushr 24) and 0xFF
            val pr = (p ushr 16) and 0xFF
            val pg = (p ushr 8) and 0xFF
            val pb = p and 0xFF

            val idx = i + radius
            stackA[idx] = pa
            stackR[idx] = pr
            stackG[idx] = pg
            stackB[idx] = pb

            val rbs = r1 - abs(i)
            asum += pa * rbs
            rsum += pr * rbs
            gsum += pg * rbs
            bsum += pb * rbs

            if (i > 0) {
                ainsum += pa
                rinsum += pr
                ginsum += pg
                binsum += pb
            } else {
                aoutsum += pa
                routsum += pr
                goutsum += pg
                boutsum += pb
            }
        }

        var stackPointer = radius
        for (x in 0 until width) {
            a[yi] = asum / divsum
            r[yi] = rsum / divsum
            g[yi] = gsum / divsum
            b[yi] = bsum / divsum

            asum -= aoutsum
            rsum -= routsum
            gsum -= goutsum
            bsum -= boutsum

            var stackStart = stackPointer - radius + div
            if (stackStart >= div) stackStart -= div

            aoutsum -= stackA[stackStart]
            routsum -= stackR[stackStart]
            goutsum -= stackG[stackStart]
            boutsum -= stackB[stackStart]

            if (y == 0) {
                vmin[x] = (x + r1).coerceAtMost(wm)
            }
            val p = pixels[yw + vmin[x]]
            val pa = (p ushr 24) and 0xFF
            val pr = (p ushr 16) and 0xFF
            val pg = (p ushr 8) and 0xFF
            val pb = p and 0xFF

            stackA[stackStart] = pa
            stackR[stackStart] = pr
            stackG[stackStart] = pg
            stackB[stackStart] = pb

            ainsum += pa
            rinsum += pr
            ginsum += pg
            binsum += pb

            asum += ainsum
            rsum += rinsum
            gsum += ginsum
            bsum += binsum

            stackPointer = (stackPointer + 1) % div

            aoutsum += stackA[stackPointer]
            routsum += stackR[stackPointer]
            goutsum += stackG[stackPointer]
            boutsum += stackB[stackPointer]

            ainsum -= stackA[stackPointer]
            rinsum -= stackR[stackPointer]
            ginsum -= stackG[stackPointer]
            binsum -= stackB[stackPointer]

            yi++
        }
        yw += width
    }

    for (x in 0 until width) {
        var asum = 0
        var rsum = 0
        var gsum = 0
        var bsum = 0
        var aoutsum = 0
        var routsum = 0
        var goutsum = 0
        var boutsum = 0
        var ainsum = 0
        var rinsum = 0
        var ginsum = 0
        var binsum = 0

        for (i in -radius..radius) {
            val srcIdx = i.coerceIn(0, hm) * width + x
            val pa = a[srcIdx]
            val pr = r[srcIdx]
            val pg = g[srcIdx]
            val pb = b[srcIdx]

            val idx = i + radius
            stackA[idx] = pa
            stackR[idx] = pr
            stackG[idx] = pg
            stackB[idx] = pb

            val rbs = r1 - abs(i)
            asum += pa * rbs
            rsum += pr * rbs
            gsum += pg * rbs
            bsum += pb * rbs

            if (i > 0) {
                ainsum += pa
                rinsum += pr
                ginsum += pg
                binsum += pb
            } else {
                aoutsum += pa
                routsum += pr
                goutsum += pg
                boutsum += pb
            }
        }

        var yiCol = x
        var stackPointer = radius
        for (y in 0 until height) {
            pixels[yiCol] = ((asum / divsum) shl 24) or
                ((rsum / divsum) shl 16) or
                ((gsum / divsum) shl 8) or
                (bsum / divsum)

            asum -= aoutsum
            rsum -= routsum
            gsum -= goutsum
            bsum -= boutsum

            var stackStart = stackPointer - radius + div
            if (stackStart >= div) stackStart -= div

            aoutsum -= stackA[stackStart]
            routsum -= stackR[stackStart]
            goutsum -= stackG[stackStart]
            boutsum -= stackB[stackStart]

            if (x == 0) {
                vmin[y] = (y + r1).coerceAtMost(hm) * width
            }
            val srcIdx = x + vmin[y]
            val pa = a[srcIdx]
            val pr = r[srcIdx]
            val pg = g[srcIdx]
            val pb = b[srcIdx]

            stackA[stackStart] = pa
            stackR[stackStart] = pr
            stackG[stackStart] = pg
            stackB[stackStart] = pb

            ainsum += pa
            rinsum += pr
            ginsum += pg
            binsum += pb

            asum += ainsum
            rsum += rinsum
            gsum += ginsum
            bsum += binsum

            stackPointer = (stackPointer + 1) % div

            aoutsum += stackA[stackPointer]
            routsum += stackR[stackPointer]
            goutsum += stackG[stackPointer]
            boutsum += stackB[stackPointer]

            ainsum -= stackA[stackPointer]
            rinsum -= stackR[stackPointer]
            ginsum -= stackG[stackPointer]
            binsum -= stackB[stackPointer]

            yiCol += width
        }
    }
}