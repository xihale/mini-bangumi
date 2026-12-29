package top.xihale.bangumi.mini.features.preivew.main

import androidx.compose.runtime.Immutable
import coil3.PlatformContext
import coil3.compose.AsyncImagePainter
import coil3.network.HttpException
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import io.ktor.client.plugins.HttpRequestTimeoutException
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.error_network_timeout
import top.xihale.bangumi.mini.core_resource.resources.error_request_failed
import top.xihale.bangumi.mini.core_resource.resources.error_server
import top.xihale.bangumi.mini.core_resource.resources.error_unknown
import top.xihale.bangumi.mini.shared.core.utils.UiError
import top.xihale.bangumi.mini.shared.core.utils.toUiError
import top.xihale.bangumi.mini.shared.ui.component.image.bypassImagePriorityGate

internal const val PREVIEW_RETRY_ATTEMPT_EXTRA_KEY = "preview_retry_attempt"

/**
 * 全屏预览单页图片加载状态模型。
 */
@Immutable
internal sealed interface PreviewImageLoadState {

    /**
     * 图片正在加载中（包含首次加载与点击重试后的重新拉取）。
     */
    @Immutable
    data object Loading : PreviewImageLoadState

    /**
     * 图片加载成功。
     */
    @Immutable
    data object Success : PreviewImageLoadState

    /**
     * 图片加载失败，携带已映射的用户可读本地化错误信息。
     *
     * @param uiError 面向用户展示的本地化错误对象。
     */
    @Immutable
    data class Error(
        val uiError: UiError,
    ) : PreviewImageLoadState
}

/**
 * 构建全屏预览页的 Coil [ImageRequest]。
 *
 * 当 [retryAttempt] 大于 `0` 时：
 * - 写入 `memoryCacheKeyExtra` 使 Coil 3 默认等价性代理将每次重试识别为全新请求；
 * - 将内存与磁盘缓存策略切换为 [CachePolicy.WRITE_ONLY]，跳过可能失效的旧缓存并强制发起网络请求；
 * - 保留 [placeholderKey] 以便已缓存缩略图在重试期间保持可见。
 *
 * @param context Coil 平台上下文。
 * @param model 图片 URL 或加载模型。
 * @param placeholderKey 可选的缩略图内存缓存键。
 * @param retryAttempt 当前页累计重试次数，`0` 表示首次加载。
 */
internal fun buildPreviewImageRequest(
    context: PlatformContext,
    model: String,
    placeholderKey: String?,
    retryAttempt: Int,
): ImageRequest = ImageRequest.Builder(context)
    .data(model)
    .apply {
        if (!placeholderKey.isNullOrBlank()) {
            placeholderMemoryCacheKey(placeholderKey)
        }
        if (retryAttempt > 0) {
            memoryCachePolicy(CachePolicy.WRITE_ONLY)
            diskCachePolicy(CachePolicy.WRITE_ONLY)
            memoryCacheKeyExtra(PREVIEW_RETRY_ATTEMPT_EXTRA_KEY, retryAttempt.toString())
        }
    }
    .bypassImagePriorityGate()
    .build()

/**
 * 将 Coil [AsyncImagePainter.State] 映射为 [PreviewImageLoadState]。
 *
 * @param painterState Coil 异步图片绘制器的当前状态。
 */
internal fun resolvePreviewImageLoadState(
    painterState: AsyncImagePainter.State,
): PreviewImageLoadState = when (painterState) {
    is AsyncImagePainter.State.Empty,
    is AsyncImagePainter.State.Loading,
    -> PreviewImageLoadState.Loading

    is AsyncImagePainter.State.Success -> PreviewImageLoadState.Success

    is AsyncImagePainter.State.Error -> PreviewImageLoadState.Error(
        uiError = painterState.result.throwable.toPreviewImageUiError(),
    )
}

/**
 * 将图片加载异常映射为面向用户的本地化 [UiError]，不直接暴露原始异常堆栈。
 *
 * 优先识别 Coil 网络层的 [HttpException] 与 Ktor 的 [HttpRequestTimeoutException]，
 * 其余异常委托给全局 [Throwable.toUiError] 规则，并在兜底前检查单层嵌套 cause。
 */
internal fun Throwable?.toPreviewImageUiError(): UiError {
    val defaultFallback = UiError.Resource(Res.string.error_unknown)
    val mapped = mapDirectPreviewThrowable(defaultFallback)
    if (mapped != defaultFallback) return mapped
    val underlying = this?.cause
    if (underlying != null && underlying !== this) {
        return underlying.mapDirectPreviewThrowable(defaultFallback)
    }
    return defaultFallback
}

private fun Throwable?.mapDirectPreviewThrowable(
    fallback: UiError,
): UiError = when (this) {
    is HttpException -> when (response.code) {
        in 500..599 -> UiError.Resource(Res.string.error_server)
        in 400..499 -> UiError.Resource(Res.string.error_request_failed)
        else -> fallback
    }

    is HttpRequestTimeoutException -> UiError.Resource(Res.string.error_network_timeout)
    else -> this.toUiError(fallback = fallback)
}

/**
 * 判断全屏预览页是否应展示居中加载指示器。
 *
 * - 非加载状态始终隐藏；
 * - 首次加载且存在已跟踪的缩略图缓存键时保持隐藏，避免遮挡无缝展开的缩略图；
 * - 用户主动点击重试（[retryAttempt] > 0）时始终显示，确保即使有缩略图缓存也能获得明确的加载反馈。
 *
 * @param loadState 当前图片加载状态。
 * @param trackedCacheKey 源缩略图内存缓存键。
 * @param retryAttempt 当前页累计重试次数。
 */
internal fun shouldShowPreviewLoadingIndicator(
    loadState: PreviewImageLoadState,
    trackedCacheKey: String?,
    retryAttempt: Int,
): Boolean = loadState is PreviewImageLoadState.Loading &&
    (trackedCacheKey.isNullOrBlank() || retryAttempt > 0)
