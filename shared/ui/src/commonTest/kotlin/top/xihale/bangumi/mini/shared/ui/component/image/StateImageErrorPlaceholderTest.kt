package top.xihale.bangumi.mini.shared.ui.component.image

import android.content.ContextWrapper
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import coil3.ColorImage
import coil3.Extras
import coil3.PlatformContext
import coil3.compose.AsyncImagePainter.State
import coil3.decode.DataSource
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.crossfade
import coil3.request.transitionFactory
import coil3.size.Precision
import coil3.size.Size as CoilSize
import coil3.transition.CrossfadeTransition
import coil3.transition.Transition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame

class StateImageErrorPlaceholderTest {

    private val defaultErrorPainter = ErrorImagePlaceholderPainter(Color.Gray)

    @Test
    fun resolveErrorPlaceholderTransformAppliesErrorPainterWhenErrorPainterIsNull() {
        val errorState = State.Error(
            painter = null,
            result = ErrorResult(
                image = null,
                request = createTestImageRequest(),
                throwable = IllegalStateException("image load failed"),
            ),
        )

        val resolved = resolveErrorPlaceholderTransform(
            state = errorState,
            transform = { it },
            errorPainter = defaultErrorPainter,
        )

        val resolvedError = assertIs<State.Error>(resolved)
        assertSame(defaultErrorPainter, resolvedError.painter)
        assertSame(errorState.result, resolvedError.result)
    }

    @Test
    fun resolveErrorPlaceholderTransformAppliesErrorPainterWhenCustomTransformProducesNullErrorPainter() {
        val loadingState = State.Loading(painter = ColorPainter(Color.LightGray))
        val errorResult = ErrorResult(
            image = null,
            request = createTestImageRequest(),
            throwable = IllegalStateException("transformed error"),
        )

        val resolved = resolveErrorPlaceholderTransform(
            state = loadingState,
            transform = { State.Error(painter = null, result = errorResult) },
            errorPainter = defaultErrorPainter,
        )

        val resolvedError = assertIs<State.Error>(resolved)
        assertSame(defaultErrorPainter, resolvedError.painter)
        assertSame(errorResult, resolvedError.result)
    }

    @Test
    fun resolveErrorPlaceholderTransformPreservesCustomErrorPainter() {
        val customPainter = ColorPainter(Color.Red)
        val errorState = State.Error(
            painter = customPainter,
            result = ErrorResult(
                image = null,
                request = createTestImageRequest(),
                throwable = IllegalStateException("custom error"),
            ),
        )

        val resolved = resolveErrorPlaceholderTransform(
            state = errorState,
            transform = { it },
            errorPainter = defaultErrorPainter,
        )

        val resolvedError = assertIs<State.Error>(resolved)
        assertSame(customPainter, resolvedError.painter)
        assertSame(errorState.result, resolvedError.result)
    }

    @Test
    fun resolveErrorPlaceholderTransformPassesThroughLoadingState() {
        val loadingPainter = ColorPainter(Color.Blue)
        val loadingState = State.Loading(painter = loadingPainter)

        val resolved = resolveErrorPlaceholderTransform(
            state = loadingState,
            transform = { it },
            errorPainter = defaultErrorPainter,
        )

        assertSame(loadingState, resolved)
    }

    @Test
    fun resolveErrorPlaceholderTransformPassesThroughSuccessState() {
        val successPainter = ColorPainter(Color.Green)
        val successState = State.Success(
            painter = successPainter,
            result = SuccessResult(
                image = ColorImage(),
                request = createTestImageRequest(),
                dataSource = DataSource.MEMORY,
            ),
        )

        val resolved = resolveErrorPlaceholderTransform(
            state = successState,
            transform = { it },
            errorPainter = defaultErrorPainter,
        )

        assertSame(successState, resolved)
    }

    @Test
    fun resolveErrorPlaceholderTransformPassesThroughEmptyState() {
        val resolved = resolveErrorPlaceholderTransform(
            state = State.Empty,
            transform = { it },
            errorPainter = defaultErrorPainter,
        )

        assertSame(State.Empty, resolved)
    }

    @Test
    fun errorImagePlaceholderPainterHasUnspecifiedIntrinsicSizeAndValueEquality() {
        val color = Color.Gray.copy(alpha = 0.32f)
        val painter = ErrorImagePlaceholderPainter(color)
        assertEquals(Size.Unspecified, painter.intrinsicSize)
        assertEquals(ErrorImagePlaceholderPainter(color), painter)
        assertEquals(ErrorImagePlaceholderPainter(color).hashCode(), painter.hashCode())
    }

    @Test
    fun resolveImageCrossfadeDurationMsRespectsReducedMotion() {
        assertEquals(150, DEFAULT_IMAGE_CROSSFADE_MS)
        assertEquals(DEFAULT_IMAGE_CROSSFADE_MS, resolveImageCrossfadeDurationMs(reducedMotion = false))
        assertEquals(0, resolveImageCrossfadeDurationMs(reducedMotion = true))
    }

    @Test
    fun resolveStateImageRequestModelReturnsRawModelWhenNoOverridesNeeded() {
        val context = allocateStubPlatformContext()
        val url = "https://example.com/cover.jpg"

        val resolved = resolveStateImageRequestModel(
            model = url,
            platformContext = context,
            placeholderMemoryCacheKey = null,
            resolvedCacheKey = url,
            shouldTrackSource = false,
            reducedMotion = false,
        )

        assertSame(url, resolved)
    }

    @Test
    fun resolveStateImageRequestModelReturnsNullWhenModelIsNullAndNoKeysNeeded() {
        val context = allocateStubPlatformContext()

        val resolved = resolveStateImageRequestModel(
            model = null,
            platformContext = context,
            placeholderMemoryCacheKey = null,
            resolvedCacheKey = null,
            shouldTrackSource = false,
            reducedMotion = true,
        )

        assertNull(resolved)
    }

    @Test
    fun resolveStateImageRequestModelDisablesCrossfadeForStringModelUnderReducedMotion() {
        val context = allocateStubPlatformContext()
        val url = "https://example.com/cover.jpg"
        val loaderDefaults = createCrossfadeDefaults(context)

        val resolved = resolveStateImageRequestModel(
            model = url,
            platformContext = context,
            placeholderMemoryCacheKey = "thumb-key",
            resolvedCacheKey = url,
            shouldTrackSource = true,
            reducedMotion = true,
        )

        val request = assertIs<ImageRequest>(resolved)
        assertEquals(url, request.data)
        assertEquals("thumb-key", request.placeholderMemoryCacheKey?.key)
        assertEquals(url, request.memoryCacheKey)
        val mergedWithLoaderDefaults = request.newBuilder().defaults(loaderDefaults).build()
        assertSame(Transition.Factory.NONE, mergedWithLoaderDefaults.transitionFactory)
    }

    @Test
    fun resolveStateImageRequestModelPreservesImageRequestSettingsWhileDisablingCrossfade() {
        val context = allocateStubPlatformContext()
        val customExtraKey = Extras.Key(default = "")
        val originalRequest = ImageRequest.Builder(context)
            .data("https://example.com/large.jpg")
            .memoryCacheKey("caller-memory-key")
            .size(CoilSize(320, 480))
            .precision(Precision.EXACT)
            .crossfade(DEFAULT_IMAGE_CROSSFADE_MS)
            .apply {
                extras[customExtraKey] = "preserved-value"
            }
            .build()

        assertIs<CrossfadeTransition.Factory>(originalRequest.transitionFactory)

        val resolved = resolveStateImageRequestModel(
            model = originalRequest,
            platformContext = context,
            placeholderMemoryCacheKey = "caller-placeholder",
            resolvedCacheKey = "ignored-default-key",
            shouldTrackSource = true,
            reducedMotion = true,
        )

        val updatedRequest = assertIs<ImageRequest>(resolved)
        assertEquals("https://example.com/large.jpg", updatedRequest.data)
        assertEquals("caller-memory-key", updatedRequest.memoryCacheKey)
        assertEquals("caller-placeholder", updatedRequest.placeholderMemoryCacheKey?.key)
        assertEquals(Precision.EXACT, updatedRequest.precision)
        assertEquals("preserved-value", updatedRequest.extras[customExtraKey])
        assertSame(Transition.Factory.NONE, updatedRequest.transitionFactory)
    }

    private fun createCrossfadeDefaults(context: PlatformContext): ImageRequest.Defaults {
        val template = ImageRequest.Builder(context)
            .crossfade(DEFAULT_IMAGE_CROSSFADE_MS)
            .build()
        return ImageRequest.Defaults(extras = template.extras)
    }

    private fun createTestImageRequest(): ImageRequest {
        val context = allocateStubPlatformContext()
        return ImageRequest.Builder(context)
            .data("https://example.com/cover.jpg")
            .build()
    }

    private fun allocateStubPlatformContext(): PlatformContext {
        val unsafeClass = Class.forName("sun.misc.Unsafe")
        val theUnsafeField = unsafeClass.getDeclaredField("theUnsafe").apply {
            isAccessible = true
        }
        val unsafe = theUnsafeField.get(null)
        val allocateInstance = unsafeClass.getMethod("allocateInstance", Class::class.java)
        return allocateInstance.invoke(unsafe, ContextWrapper::class.java) as PlatformContext
    }
}
