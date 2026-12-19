package top.xihale.bangumi.mini.shared.data.cache

import top.xihale.bangumi.mini.shared.core.types.cache.CacheDefaults
import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.libnative.System
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized

/**
 * L1 内存 LRU 缓存内部存储条目。
 *
 * @param value 缓存值对象。
 * @param meta 条目元数据。
 * @param byteSize 该条目计入内存配额的字节大小。
 */
data class MemoryCacheEntry(
    val value: Any,
    val meta: CacheEntryMeta,
    val byteSize: Long,
)

/**
 * 线程安全的有界 L1 内存 LRU 缓存。
 *
 * 同时受 [maxEntries] 条目数与 [maxBytes] 字节数上限约束；使用纯 Kotlin `LinkedHashMap`
 * 通过访问时移至队尾维护 LRU 顺序，确保多平台兼容。
 *
 * @param maxEntries 最大缓存条目数，默认取 [CacheDefaults.DEFAULT_L1_MAX_ENTRIES]。
 * @param maxBytes 最大缓存占用字节数，默认取 [CacheDefaults.DEFAULT_L1_MAX_BYTES]。
 * @param nowMillis 可注入的时间戳提供函数，默认取 [System.currentTimeMillis]。
 */
class MemoryLruCache(
    private val maxEntries: Int = CacheDefaults.DEFAULT_L1_MAX_ENTRIES,
    private val maxBytes: Long = CacheDefaults.DEFAULT_L1_MAX_BYTES,
    private val nowMillis: () -> Long = { System.currentTimeMillis() },
) {
    private val lock = SynchronizedObject()
    private val entries = linkedMapOf<String, MemoryCacheEntry>()
    private var currentBytes: Long = 0L
    private var evictions: Long = 0L

    /**
     * 当前内存缓存中的条目数量。
     */
    val entryCount: Int
        get() = synchronized(lock) { entries.size }

    /**
     * 当前内存缓存占用的总字节数。
     */
    val sizeBytes: Long
        get() = synchronized(lock) { currentBytes }

    /**
     * 累计因容量超限或过期读取而被移除的条目数量。
     */
    val evictionCount: Long
        get() = synchronized(lock) { evictions }

    /**
     * 读取指定键对应的缓存条目，命中时更新 LRU 顺序；若已过期则自动移除。
     *
     * @param key 缓存键。
     * @return 未过期条目；未命中或已过期时返回 `null`。
     */
    fun get(key: String): MemoryCacheEntry? = synchronized(lock) {
        val entry = entries.remove(key) ?: return@synchronized null
        val now = nowMillis()
        if (entry.meta.isExpired(now)) {
            currentBytes -= entry.byteSize
            evictions += 1L
            return@synchronized null
        }
        val touched = entry.copy(meta = entry.meta.copy(lastAccessAt = now))
        entries[key] = touched
        touched
    }

    /**
     * 写入或更新缓存条目，并按 LRU 规则淘汰超限条目。
     *
     * 当单条体积超过 [maxBytes] 或容量上限非正数时直接跳过写入。
     *
     * @param key 缓存键。
     * @param value 缓存值。
     * @param meta 缓存元数据。
     * @param byteSize 占用字节数（负值将被钳制为 0）。
     */
    fun put(
        key: String,
        value: Any,
        meta: CacheEntryMeta,
        byteSize: Long = meta.sizeBytes,
    ) {
        val safeSize = byteSize.coerceAtLeast(0L)
        if (maxEntries <= 0 || maxBytes <= 0L || safeSize > maxBytes) {
            return
        }
        synchronized(lock) {
            val previous = entries.remove(key)
            if (previous != null) {
                currentBytes -= previous.byteSize
            }
            val now = nowMillis()
            val normalizedMeta = meta.copy(
                key = key,
                sizeBytes = safeSize,
                lastAccessAt = now,
            )
            entries[key] = MemoryCacheEntry(
                value = value,
                meta = normalizedMeta,
                byteSize = safeSize,
            )
            currentBytes += safeSize
            trimLocked()
        }
    }

    /**
     * 移除指定键的缓存条目。
     *
     * @param key 缓存键。
     * @return 被移除的条目；若不存在则返回 `null`。
     */
    fun remove(key: String): MemoryCacheEntry? = synchronized(lock) {
        val removed = entries.remove(key) ?: return@synchronized null
        currentBytes -= removed.byteSize
        removed
    }

    /**
     * 使所有匹配指定键前缀的条目失效。
     *
     * @param prefix 缓存键前缀。
     * @return 实际移除的条目数。
     */
    fun invalidatePrefix(prefix: String): Int = removeMatching { key, _ ->
        key.startsWith(prefix)
    }

    /**
     * 使指定命名空间下的所有条目失效。
     *
     * @param namespace 业务命名空间，取值见 [CacheNamespace]。
     * @return 实际移除的条目数。
     */
    fun invalidateNamespace(@CacheNamespace namespace: String): Int = removeMatching { _, entry ->
        entry.meta.namespace == namespace
    }

    /**
     * 使指定作用域下的所有条目失效。
     *
     * @param scope 缓存作用域，取值见 [CacheScope]。
     * @return 实际移除的条目数。
     */
    fun invalidateScope(@CacheScope scope: Int): Int = removeMatching { _, entry ->
        entry.meta.scope == scope
    }

    /**
     * 使包含指定标签的所有条目失效。
     *
     * @param tag 目标业务标签。
     * @return 实际移除的条目数。
     */
    fun invalidateTag(tag: String): Int = removeMatching { _, entry ->
        CacheKey.hasTag(entry.meta.tags, tag)
    }

    /**
     * 清理所有在指定时间点已过期的条目。
     *
     * @param now 当前时间戳（毫秒），默认取 [nowMillis]。
     * @return 实际清理的过期条目数。
     */
    fun pruneExpired(now: Long = nowMillis()): Int = synchronized(lock) {
        val iterator = entries.entries.iterator()
        var removedCount = 0
        while (iterator.hasNext()) {
            val (_, entry) = iterator.next()
            if (entry.meta.isExpired(now)) {
                currentBytes -= entry.byteSize
                evictions += 1L
                iterator.remove()
                removedCount += 1
            }
        }
        removedCount
    }

    /**
     * 将 L1 内存缓存按 LRU 顺序裁剪至目标字节上限以下。
     *
     * @param maxTargetBytes 目标最大占用字节数（负值将被钳制为 0）。
     * @return 实际移除的条目数。
     */
    fun trimToBytes(maxTargetBytes: Long): Int = synchronized(lock) {
        val target = maxTargetBytes.coerceAtLeast(0L)
        val iterator = entries.entries.iterator()
        var removedCount = 0
        while (currentBytes > target && iterator.hasNext()) {
            val (_, eldest) = iterator.next()
            currentBytes -= eldest.byteSize
            evictions += 1L
            iterator.remove()
            removedCount += 1
        }
        removedCount
    }

    /**
     * 清空全部 L1 内存缓存条目。
     *
     * @return 清空前的条目数。
     */
    fun clear(): Int = synchronized(lock) {
        val count = entries.size
        entries.clear()
        currentBytes = 0L
        count
    }

    private fun removeMatching(predicate: (String, MemoryCacheEntry) -> Boolean): Int =
        synchronized(lock) {
            val iterator = entries.entries.iterator()
            var removedCount = 0
            while (iterator.hasNext()) {
                val (key, entry) = iterator.next()
                if (predicate(key, entry)) {
                    currentBytes -= entry.byteSize
                    iterator.remove()
                    removedCount += 1
                }
            }
            removedCount
        }

    private fun trimLocked() {
        val iterator = entries.entries.iterator()
        while ((entries.size > maxEntries || currentBytes > maxBytes) && iterator.hasNext()) {
            val (_, eldest) = iterator.next()
            currentBytes -= eldest.byteSize
            evictions += 1L
            iterator.remove()
        }
    }
}
