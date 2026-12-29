package top.xihale.bangumi.mini.shared.ui.component.image

import android.content.ContextWrapper
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import coil3.ColorImage
import coil3.PlatformContext
import coil3.compose.AsyncImagePainter.State
import coil3.decode.DataSource
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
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
