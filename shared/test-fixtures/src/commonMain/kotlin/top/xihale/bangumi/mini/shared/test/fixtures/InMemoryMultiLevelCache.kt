package top.xihale.bangumi.mini.shared.test.fixtures

import top.xihale.bangumi.mini.shared.core.types.cache.CacheLayer
import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.data.cache.CacheOptions
import top.xihale.bangumi.mini.shared.data.cache.CacheResult
import top.xihale.bangumi.mini.shared.data.cache.CacheStats
import top.xihale.bangumi.mini.shared.data.cache.MultiLevelCache

/**
 * 空实现的 [MultiLevelCache] 测试替身，同时记录写入次数与作用域失效列表。
 */
open class NoOpMultiLevelCache : MultiLevelCache {
    var putCount: Int = 0
        protected set

    val invalidatedScopes = mutableListOf<Int>()

    override suspend fun <T : Any> get(
        key: String,
        options: CacheOptions,
        deserializer: (ByteArray) -> T,
    ): CacheResult<T>? = null

    override suspend fun <T : Any> put(
        key: String,
        value: T,
        options: CacheOptions,
        serializer: (T) -> ByteArray,
    ) {
        putCount += 1
    }

    override suspend fun <T : Any> getOrFetch(
        key: String,
        options: CacheOptions,
        serializer: (T) -> ByteArray,
        deserializer: (ByteArray) -> T,
        fetcher: suspend () -> T,
    ): CacheResult<T> = error("Unused")

    override suspend fun remove(key: String) = Unit

    override suspend fun invalidatePrefix(prefix: String) = Unit

    override suspend fun invalidateNamespace(@CacheNamespace namespace: String) = Unit

    override suspend fun invalidateScope(@CacheScope scope: Int) {
        invalidatedScopes += scope
    }

    override suspend fun invalidateTag(tag: String) = Unit

    override suspend fun pruneExpired(): Int = 0

    override suspend fun clearAll(): Long = 0L

    override suspend fun stats(): CacheStats = CacheStats()

    override suspend fun diskSizeBytes(): Long = 0L
}

/**
 * 基于内存字节映射的 [MultiLevelCache] 测试替身，支持读写、删除与预置原始字节。
 */
open class InMemoryMultiLevelCache : NoOpMultiLevelCache() {
    private val store = mutableMapOf<String, ByteArray>()

    /**
     * 向内存存储直接写入原始字节数据。
     *
     * @param key 缓存键。
     * @param bytes 原始字节数组。
     */
    fun putRaw(key: String, bytes: ByteArray) {
        store[key] = bytes
    }

    override suspend fun <T : Any> get(
        key: String,
        options: CacheOptions,
        deserializer: (ByteArray) -> T,
    ): CacheResult<T>? {
        val bytes = store[key] ?: return null
        return CacheResult(
            data = deserializer(bytes),
            layer = CacheLayer.MEMORY,
        )
    }

    override suspend fun <T : Any> put(
        key: String,
        value: T,
        options: CacheOptions,
        serializer: (T) -> ByteArray,
    ) {
        super.put(key, value, options, serializer)
        store[key] = serializer(value)
    }

    override suspend fun remove(key: String) {
        store.remove(key)
    }

    override suspend fun clearAll(): Long {
        store.clear()
        return 0L
    }
}
