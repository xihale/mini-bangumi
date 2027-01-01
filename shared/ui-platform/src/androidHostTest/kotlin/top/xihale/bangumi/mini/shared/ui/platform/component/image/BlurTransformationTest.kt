package top.xihale.bangumi.mini.shared.ui.platform.component.image

import android.content.Context
import android.content.ContextWrapper
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.request.transitionFactory
import coil3.transition.CrossfadeTransition
import coil3.transition.Transition
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue

class BlurTransformationTest {

    @Test
    fun stackBlurSoftensSharpHorizontalEdge() {
        val width = 8
        val height = 4
        val black = 0xFF000000.toInt()
        val white = 0xFFFFFFFF.toInt()
        val pixels = IntArray(width * height) { index ->
            val x = index % width
            if (x < width / 2) black else white
        }

        stackBlurArgb(pixels, width, height, radius = 2)

        val rowStart = width
        val leftEdgeRed = (pixels[rowStart + 3] ushr 16) and 0xFF
        val rightEdgeRed = (pixels[rowStart + 4] ushr 16) and 0xFF

        assertTrue(leftEdgeRed in 1..254, "Expected softened left edge, got $leftEdgeRed")
        assertTrue(rightEdgeRed in 1..254, "Expected softened right edge, got $rightEdgeRed")
        assertTrue(leftEdgeRed < rightEdgeRed, "Expected smooth gradient across edge ($leftEdgeRed < $rightEdgeRed)")
        assertEquals(0xFF, (pixels[rowStart + 3] ushr 24) and 0xFF)
        assertEquals(0xFF, (pixels[rowStart + 4] ushr 24) and 0xFF)
    }

    @Test
    fun stackBlurSoftensSharpVerticalEdge() {
        val width = 4
        val height = 8
        val black = 0xFF000000.toInt()
        val white = 0xFFFFFFFF.toInt()
        val pixels = IntArray(width * height) { index ->
            val y = index / width
            if (y < height / 2) black else white
        }

        stackBlurArgb(pixels, width, height, radius = 2)

        val topEdgeBlue = pixels[3 * width + 1] and 0xFF
        val bottomEdgeBlue = pixels[4 * width + 1] and 0xFF

        assertTrue(topEdgeBlue in 1..254, "Expected softened top edge, got $topEdgeBlue")
        assertTrue(bottomEdgeBlue in 1..254, "Expected softened bottom edge, got $bottomEdgeBlue")
        assertTrue(topEdgeBlue < bottomEdgeBlue, "Expected smooth gradient across edge ($topEdgeBlue < $bottomEdgeBlue)")
    }

    @Test
    fun stackBlurPreservesUniformColorIncludingAlpha() {
        val width = 6
        val height = 6
        val uniformColor = 0x80345678.toInt()
        val expected = IntArray(width * height) { uniformColor }
        val pixels = expected.copyOf()

        stackBlurArgb(pixels, width, height, radius = 5)

        assertContentEquals(expected, pixels)
    }

    @Test
    fun stackBlurZeroRadiusIsNoOp() {
        val width = 4
        val height = 4
        val original = IntArray(width * height) { index ->
            (0xFF shl 24) or (index * 15 shl 16) or (index * 10 shl 8) or (index * 5)
        }
        val pixels = original.copyOf()

        stackBlurArgb(pixels, width, height, radius = 0)

        assertContentEquals(original, pixels)
    }

    @Test
    fun stackBlurHandlesSinglePixelAndSingleAxisBuffers() {
        val single = intArrayOf(0xCC112233.toInt())
        stackBlurArgb(single, width = 1, height = 1, radius = 5)
        assertEquals(0xCC112233.toInt(), single[0])

        val singleRow = intArrayOf(0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt())
        stackBlurArgb(singleRow, width = 3, height = 1, radius = 1)
        val midRowRed = (singleRow[1] ushr 16) and 0xFF
        assertTrue(midRowRed in 1..254, "Expected single-row blur to soften center pixel, got $midRowRed")

        val singleCol = intArrayOf(0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt())
        stackBlurArgb(singleCol, width = 1, height = 3, radius = 1)
        val midColRed = (singleCol[1] ushr 16) and 0xFF
        assertTrue(midColRed in 1..254, "Expected single-column blur to soften center pixel, got $midColRed")
    }

    @Test
    fun blurTransformationValidatesArgumentsAndPreservesCacheKey() {
        val transformation = BlurTransformation(radius = 5f, sampling = 5f)
        assertEquals(
            "${BlurTransformation::class.java.name}-5.0-5.0",
            transformation.cacheKey
        )

        assertFailsWith<IllegalArgumentException> {
            BlurTransformation(radius = -1f)
        }
        assertFailsWith<IllegalArgumentException> {
            BlurTransformation(radius = 25.1f)
        }
        assertFailsWith<IllegalArgumentException> {
            BlurTransformation(sampling = 0f)
        }
    }

    @Test
    fun blurImageRequestBuildersSuppressCrossfadeOnlyWhenReducedMotionActive() {
        val context = allocateStubContext()
        val loaderDefaults = ImageRequest.Defaults(
            extras = ImageRequest.Builder(context).crossfade(150).build().extras,
        )

        val api31Normal = buildApi31BlurImageRequest(
            context = context,
            model = "https://example.com/banner.jpg",
            placeholderMemoryCacheKey = "banner-thumb",
            reducedMotion = false,
        ).newBuilder().defaults(loaderDefaults).build()
        val api31Reduced = buildApi31BlurImageRequest(
            context = context,
            model = "https://example.com/banner.jpg",
            placeholderMemoryCacheKey = "banner-thumb",
            reducedMotion = true,
        ).newBuilder().defaults(loaderDefaults).build()

        assertIs<CrossfadeTransition.Factory>(api31Normal.transitionFactory)
        assertSame(Transition.Factory.NONE, api31Reduced.transitionFactory)
        assertEquals("banner-thumb", api31Reduced.placeholderMemoryCacheKey?.key)

        val legacyNormal = buildLegacyBlurImageRequest(
            context = context,
            model = "https://example.com/banner.jpg",
            placeholderMemoryCacheKey = "banner-thumb",
            androidRadius = 5,
            androidSampling = 5f,
            reducedMotion = false,
        ).newBuilder().defaults(loaderDefaults).build()
        val legacyReduced = buildLegacyBlurImageRequest(
            context = context,
            model = "https://example.com/banner.jpg",
            placeholderMemoryCacheKey = "banner-thumb",
            androidRadius = 5,
            androidSampling = 5f,
            reducedMotion = true,
        ).newBuilder().defaults(loaderDefaults).build()

        assertIs<CrossfadeTransition.Factory>(legacyNormal.transitionFactory)
        assertSame(Transition.Factory.NONE, legacyReduced.transitionFactory)
        assertEquals("banner-thumb", legacyReduced.placeholderMemoryCacheKey?.key)
    }

    private fun allocateStubContext(): Context {
        val unsafeClass = Class.forName("sun.misc.Unsafe")
        val theUnsafeField = unsafeClass.getDeclaredField("theUnsafe").apply {
            isAccessible = true
        }
        val unsafe = theUnsafeField.get(null)
        val allocateInstance = unsafeClass.getMethod("allocateInstance", Class::class.java)
        return allocateInstance.invoke(unsafe, ContextWrapper::class.java) as Context
    }
}
