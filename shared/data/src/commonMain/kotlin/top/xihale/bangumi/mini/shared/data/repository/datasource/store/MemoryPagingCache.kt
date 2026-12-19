package top.xihale.bangumi.mini.shared.data.repository.datasource.store

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.withContext
import top.xihale.bangumi.mini.shared.core.types.cache.CacheDefaults
import top.xihale.bangumi.mini.shared.data.cache.CacheOptions
import top.xihale.bangumi.mini.shared.data.cache.CacheResult
import top.xihale.bangumi.mini.shared.data.cache.ListRefreshDebouncer
import top.xihale.bangumi.mini.shared.data.cache.MultiLevelCache
import top.xihale.bangumi.mini.shared.data.cache.PagingCacheSnapshot
import top.xihale.bangumi.mini.shared.data.cache.getProto
import top.xihale.bangumi.mini.shared.data.cache.putProto

/**
 * 分页列表首屏缓存适配器接口，供 [MemoryPagingStore] 读取、写入和清理部分列表快照。
 *
 * @param T 列表项类型。
 */
interface PagingCacheAdapter<T : Any> {
    /**
     * 缓存唯一键。
     */
    val cacheKey: String

    /**
     * 最多缓存的条目数量。
     */
    val maxCachedItems: Int
        get() = CacheDefaults.DEFAULT_LIST_CACHE_MAX_ITEMS

    /**
     * 打开页面后触发后台静默刷新的防抖冷却时长（毫秒）。
     */
    val debounceMs: Long
        get() = CacheDefaults.DEFAULT_LIST_REFRESH_DEBOUNCE_MS

    /**
     * 后台静默刷新失败后的退避时长（毫秒）。
     */
    val failureBackoffMs: Long
        get() = CacheDefaults.DEFAULT_LIST_CACHE_FAILURE_BACKOFF_MS

    /**
     * 执行缓存写入与后台刷新任务的协程作用域。
     */
    val backgroundScope: CoroutineScope
        get() = defaultPagingCacheScope

    /**
     * 从缓存读取首屏快照。
     *
     * @return 命中返回 [CacheResult]，未命中返回 `null`。
     */
    suspend fun read(): CacheResult<PagingCacheSnapshot<T>>?

    /**
     * 将首屏快照写入缓存。
     *
     * @param snapshot 待写入的列表快照。
     */
    suspend fun write(snapshot: PagingCacheSnapshot<T>)

    /**
     * 移除缓存条目（例如首屏刷新结果为空时避免下次展示过期数据）。
     */
    suspend fun remove()

    /**
     * 对缓存读取结果执行个人状态等轻量叠加转换。
     *
     * @param items 从缓存反序列化出的原始条目列表。
     * @return 转换后的条目列表。
     */
    fun transform(items: List<T>): List<T> = items

    /**
     * 当首屏条目因超过 [maxCachedItems] 被截断时，计算对应的下一页游标。
     *
     * @param loadedCount 原始首屏加载数量。
     * @param savedCount 实际写入缓存的数量。
     * @param originalNextCursor 原始下一页游标。
     * @return 适用于缓存快照的下一页游标。
     */
    fun resolveNextCursor(loadedCount: Int, savedCount: Int, originalNextCursor: Int?): Int? =
        originalNextCursor
}

/**
 * 默认分页缓存后台 IO 协程作用域。
 */
@PublishedApi
internal val defaultPagingCacheScope: CoroutineScope =
    CoroutineScope(SupervisorJob() + Dispatchers.IO)

/**
 * 基于 [MultiLevelCache] 创建 ProtoBuf 序列化的分页首屏缓存适配器。
 *
 * @param T 需支持 `kotlinx.serialization` 的列表项类型。
 * @param multiLevelCache 多级缓存门面。
 * @param cacheKey 缓存唯一键。
 * @param options 缓存策略与命名空间配置。
 * @param maxCachedItems 最多缓存的条目数量。
 * @param debounceMs 后台静默刷新防抖冷却时长（毫秒）。
 * @param failureBackoffMs 后台刷新失败退避时长（毫秒）。
 * @param isOffsetBased 是否为 offset 游标分页；为 `true` 且发生截断时游标回退为 [savedCount]。
 * @param backgroundScope 后台任务协程作用域。
 * @param transform 读取缓存后的叠加转换函数。
 * @return [PagingCacheAdapter] 实例。
 */
inline fun <reified T : Any> createMultiLevelPagingCacheAdapter(
    multiLevelCache: MultiLevelCache,
    cacheKey: String,
    options: CacheOptions,
    maxCachedItems: Int = CacheDefaults.DEFAULT_LIST_CACHE_MAX_ITEMS,
    debounceMs: Long = CacheDefaults.DEFAULT_LIST_REFRESH_DEBOUNCE_MS,
    failureBackoffMs: Long = CacheDefaults.DEFAULT_LIST_CACHE_FAILURE_BACKOFF_MS,
    isOffsetBased: Boolean = true,
    backgroundScope: CoroutineScope = defaultPagingCacheScope,
    crossinline transformItems: (List<T>) -> List<T> = { it },
): PagingCacheAdapter<T> = object : PagingCacheAdapter<T> {
    override val cacheKey: String = cacheKey
    override val maxCachedItems: Int = maxCachedItems
    override val debounceMs: Long = debounceMs
    override val failureBackoffMs: Long = failureBackoffMs
    override val backgroundScope: CoroutineScope = backgroundScope

    override suspend fun read(): CacheResult<PagingCacheSnapshot<T>>? = withContext(Dispatchers.IO) {
        multiLevelCache.getProto<PagingCacheSnapshot<T>>(key = cacheKey, options = options)
    }

    override suspend fun write(snapshot: PagingCacheSnapshot<T>) = withContext(Dispatchers.IO) {
        multiLevelCache.putProto(key = cacheKey, value = snapshot, options = options)
    }

    override suspend fun remove(): Unit = withContext(Dispatchers.IO) {
        multiLevelCache.remove(key = cacheKey)
        ListRefreshDebouncer.shared.resetKey(cacheKey)
    }

    override fun transform(items: List<T>): List<T> = transformItems(items)

    override fun resolveNextCursor(
        loadedCount: Int,
        savedCount: Int,
        originalNextCursor: Int?,
    ): Int? {
        if (isOffsetBased && savedCount < loadedCount) return savedCount
        return originalNextCursor
    }
}
