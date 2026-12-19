package top.xihale.bangumi.mini.shared.ui.component.image

import coil3.Extras
import coil3.disk.DiskCache
import coil3.getExtra
import coil3.intercept.Interceptor
import coil3.memory.MemoryCache
import coil3.request.ImageRequest
import coil3.request.ImageResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import top.xihale.bangumi.mini.shared.core.network.ResourcePriorityCoordinator

/**
 * 标记图片请求是否跳过关键任务优先级门控。
 *
 * 适用于用户主动点击进入全屏预览等需要立即拉取原图的场景。
 */
val BypassImagePriorityGateKey: Extras.Key<Boolean> = Extras.Key(default = false)

/**
 * 为图片请求设置是否跳过关键任务优先级门控。
 *
 * @param enabled 为 `true` 时跳过门控直接发起请求。
 */
fun ImageRequest.Builder.bypassImagePriorityGate(enabled: Boolean = true): ImageRequest.Builder {
    extras[BypassImagePriorityGateKey] = enabled
    return this
}

/**
 * 判断当前图片请求是否显式声明跳过关键任务优先级门控。
 */
fun ImageRequest.shouldBypassImagePriorityGate(): Boolean =
    getExtra(BypassImagePriorityGateKey)

/**
 * Coil 图片请求优先级门控拦截器。
 *
 * 当存在活跃的关键任务（P0，例如详情页首屏数据加载）时：
 * - 显式声明跳过门控的请求直接放行；
 * - 命中 Coil 内存缓存或磁盘缓存的请求直接放行（零延迟）；
 * - 未命中缓存的冷网络图片请求短暂等待关键任务完成，最多等待
 *   [ResourcePriorityCoordinator.DEFAULT_CRITICAL_WAIT_TIMEOUT_MS] 后兜底放行，防止饿死。
 *
 * 建议注册在 [ImageInterceptor] 之后，以确保使用重写后的最终 URL 探测缓存。
 *
 * @param memoryCacheProvider 提供当前 [MemoryCache] 实例的懒加载回调。
 * @param diskCacheProvider 提供当前 [DiskCache] 实例的懒加载回调。
 */
class ImagePriorityGateInterceptor(
    private val memoryCacheProvider: () -> MemoryCache?,
    private val diskCacheProvider: () -> DiskCache?,
) : Interceptor {

    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
        val request = chain.request
        if (request.shouldBypassImagePriorityGate()) {
            return chain.proceed()
        }
        if (!ResourcePriorityCoordinator.hasActiveCritical) {
            return chain.proceed()
        }
        val data = request.data
        if (data !is String || data.isBlank()) {
            return chain.proceed()
        }
        if (hasCacheHit(request, data)) {
            return chain.proceed()
        }
        ResourcePriorityCoordinator.awaitCriticalIdle(
            timeoutMs = ResourcePriorityCoordinator.DEFAULT_CRITICAL_WAIT_TIMEOUT_MS
        )
        return chain.proceed()
    }

    /**
     * 快速探测内存或磁盘缓存是否命中，磁盘探测切换到 [Dispatchers.IO] 并立即关闭快照。
     *
     * @param request 当前 Coil 图片请求。
     * @param data 已规范化的字符串 URL 数据。
     */
    private suspend fun hasCacheHit(request: ImageRequest, data: String): Boolean {
        if (request.memoryCachePolicy.readEnabled) {
            val memoryCache = memoryCacheProvider()
            val memoryKey = request.memoryCacheKey?.let(MemoryCache::Key) ?: MemoryCache.Key(data)
            if (memoryCache?.get(memoryKey) != null) {
                return true
            }
        }
        if (request.diskCachePolicy.readEnabled) {
            val diskKey = request.diskCacheKey?.takeIf { it.isNotBlank() } ?: data
            val diskCache = diskCacheProvider()
            if (diskCache != null) {
                val hit = withContext(Dispatchers.IO) {
                    runCatching {
                        diskCache.openSnapshot(diskKey)?.use { true } ?: false
                    }.getOrDefault(false)
                }
                if (hit) return true
            }
        }
        return false
    }
}
