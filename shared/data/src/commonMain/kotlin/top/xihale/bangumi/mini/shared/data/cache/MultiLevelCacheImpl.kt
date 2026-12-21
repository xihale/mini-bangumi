package top.xihale.bangumi.mini.shared.data.cache

import top.xihale.bangumi.mini.shared.core.types.cache.CacheLayer
import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CachePolicy
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.libnative.System
import kotlinx.atomicfu.atomic
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 多级缓存核心实现。
 *
 * 编排 L1 [MemoryLruCache]、L2 [DiskCacheStore] 与 [SingleFlight] 请求去重器，并通过
 * 单调递增的全局代际号与单键代际号确保慢速回源或 SWR 后台刷新不会覆盖较新的写入或失效操作。
 *
 * @param memoryCache L1 内存 LRU 缓存实例。
 * @param diskCache L2 磁盘缓存实例。
 * @param singleFlight 并发请求去重器。
 * @param backgroundScope 用于执行 SWR 后台刷新的协程作用域。
 * @param ioDispatcher 用于磁盘读写的调度器，默认取 [Dispatchers.IO]。
 * @param nowMillis 可注入的时间戳提供函数，默认取 [System.currentTimeMillis]。
 */
class MultiLevelCacheImpl(
    private val memoryCache: MemoryLruCache,
    private val diskCache: DiskCacheStore,
    private val backgroundScope: CoroutineScope,
    private val singleFlight: SingleFlight = SingleFlight(backgroundScope),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val nowMillis: () -> Long = { System.currentTimeMillis() },
) : MultiLevelCache {

    private val generationLock = SynchronizedObject()
    private var globalGeneration: Long = 0L
    private val keyGenerations = mutableMapOf<String, Long>()

    private val l1Hits = atomic(0L)
    private val l1Misses = atomic(0L)
    private val l2Hits = atomic(0L)
    private val l2Misses = atomic(0L)
    private val networkFetches = atomic(0L)
    private val swrRefreshes = atomic(0L)
    private val corruptRemovals = atomic(0L)

    private val swrInFlightLock = SynchronizedObject()
    private val swrInFlightKeys = mutableSetOf<String>()

    override fun getMemoryEntry(
        key: String,
        options: CacheOptions,
    ): CacheResult<Any>? {
        val now = nowMillis()
        val memoryEntry = memoryCache.get(key) ?: return null
        if (memoryEntry.meta.schemaVersion != options.schemaVersion) {
            memoryCache.remove(key)
            return null
        }
        l1Hits.incrementAndGet()
        return CacheResult(
            data = memoryEntry.value,
            layer = CacheLayer.MEMORY,
            isStale = memoryEntry.meta.isStale(now),
            createdAt = memoryEntry.meta.createdAt,
            staleAt = memoryEntry.meta.staleAt,
            expiresAt = memoryEntry.meta.expiresAt,
            schemaVersion = memoryEntry.meta.schemaVersion,
        )
    }

    override suspend fun <T : Any> get(
        key: String,
        options: CacheOptions,
        deserializer: (ByteArray) -> T,
    ): CacheResult<T>? {
        return readFromCache(
            key = key,
            options = options,
            deserializer = deserializer,
            allowExpired = false,
        )
    }

    override suspend fun <T : Any> put(
        key: String,
        value: T,
        options: CacheOptions,
        serializer: (T) -> ByteArray,
    ) {
        bumpKeyGeneration(key)
        val bytes = withContext(Dispatchers.Default) { serializer(value) }
        val now = nowMillis()
        val meta = buildMeta(
            key = key,
            options = options,
            byteSize = bytes.size.toLong(),
            now = now,
        )
        if (options.writeL1) {
            memoryCache.put(key = key, value = value, meta = meta, byteSize = bytes.size.toLong())
        } else {
            memoryCache.remove(key)
        }
        if (options.writeL2) {
            diskCache.write(meta = meta, bytes = bytes)
        } else {
            diskCache.remove(key)
        }
    }

    override suspend fun <T : Any> getOrFetch(
        key: String,
        options: CacheOptions,
        serializer: (T) -> ByteArray,
        deserializer: (ByteArray) -> T,
        fetcher: suspend () -> T,
    ): CacheResult<T> {
        return when (options.policy) {
            CachePolicy.CACHE_ONLY -> {
                readFromCache(
                    key = key,
                    options = options,
                    deserializer = deserializer,
                    allowExpired = false,
                ) ?: throw CacheMissException(key)
            }

            CachePolicy.NETWORK_ONLY -> {
                fetchAndStore(
                    key = key,
                    options = options,
                    serializer = serializer,
                    fetcher = fetcher,
                )
            }

            CachePolicy.NETWORK_FIRST -> {
                try {
                    fetchAndStore(
                        key = key,
                        options = options,
                        serializer = serializer,
                        fetcher = fetcher,
                    )
                } catch (throwable: Throwable) {
                    if (throwable is CancellationException) throw throwable
                    val fallback = readFromCache(
                        key = key,
                        options = options,
                        deserializer = deserializer,
                        allowExpired = true,
                    )
                    fallback?.copy(isStale = true) ?: throw throwable
                }
            }

            CachePolicy.STALE_WHILE_REVALIDATE -> {
                val cached = readFromCache(
                    key = key,
                    options = options,
                    deserializer = deserializer,
                    allowExpired = false,
                )
                if (cached != null) {
                    if (cached.isStale) {
                        scheduleSwrRefresh(
                            key = key,
                            options = options,
                            serializer = serializer,
                            fetcher = fetcher,
                        )
                    }
                    cached
                } else {
                    fetchAndStore(
                        key = key,
                        options = options,
                        serializer = serializer,
                        fetcher = fetcher,
                    )
                }
            }

            else -> {
                readFromCache(
                    key = key,
                    options = options,
                    deserializer = deserializer,
                    allowExpired = false,
                ) ?: fetchAndStore(
                    key = key,
                    options = options,
                    serializer = serializer,
                    fetcher = fetcher,
                )
            }
        }
    }

    override suspend fun remove(key: String) {
        bumpKeyGeneration(key)
        memoryCache.remove(key)
        diskCache.remove(key)
    }

    override suspend fun invalidatePrefix(prefix: String) {
        bumpGlobalGeneration()
        memoryCache.invalidatePrefix(prefix)
        diskCache.invalidatePrefix(prefix)
    }

    override suspend fun invalidateNamespace(@CacheNamespace namespace: String) {
        bumpGlobalGeneration()
        memoryCache.invalidateNamespace(namespace)
        diskCache.invalidateNamespace(namespace)
    }

    override suspend fun invalidateScope(@CacheScope scope: Int) {
        bumpGlobalGeneration()
        memoryCache.invalidateScope(scope)
        diskCache.invalidateScope(scope)
    }

    override suspend fun invalidateTag(tag: String) {
        bumpGlobalGeneration()
        memoryCache.invalidateTag(tag)
        diskCache.invalidateTag(tag)
    }

    override suspend fun pruneExpired(): Int {
        val now = nowMillis()
        val l1Removed = memoryCache.pruneExpired(now)
        val l2Removed = diskCache.pruneExpired(now)
        return l1Removed + l2Removed
    }

    override suspend fun clearAll(): Long {
        bumpGlobalGeneration()
        memoryCache.clear()
        return diskCache.clear()
    }

    override suspend fun stats(): CacheStats {
        return CacheStats(
            l1Hits = l1Hits.value,
            l1Misses = l1Misses.value,
            l2Hits = l2Hits.value,
            l2Misses = l2Misses.value,
            networkFetches = networkFetches.value,
            swrRefreshes = swrRefreshes.value,
            evictions = memoryCache.evictionCount,
            corruptRemovals = corruptRemovals.value,
            l1Entries = memoryCache.entryCount,
            l1Bytes = memoryCache.sizeBytes,
            l2Entries = diskCache.entryCount(),
            l2Bytes = diskCache.sizeBytes(),
        )
    }

    override suspend fun details(): CacheDetails = CacheDetails(
        stats = stats(),
        namespaces = diskCache.namespaceBreakdown(),
    )

    override suspend fun diskSizeBytes(): Long = diskCache.sizeBytes()

    @Suppress("UNCHECKED_CAST")
    private suspend fun <T : Any> readFromCache(
        key: String,
        options: CacheOptions,
        deserializer: (ByteArray) -> T,
        allowExpired: Boolean,
    ): CacheResult<T>? {
        val now = nowMillis()

        // 1. 尝试 L1 内存缓存
        val memoryEntry = memoryCache.get(key)
        if (memoryEntry != null) {
            val isSchemaValid = memoryEntry.meta.schemaVersion == options.schemaVersion
            val typedValue = memoryEntry.value as? T
            if (isSchemaValid && typedValue != null) {
                l1Hits.incrementAndGet()
                return CacheResult(
                    data = typedValue,
                    layer = CacheLayer.MEMORY,
                    isStale = memoryEntry.meta.isStale(now),
                    createdAt = memoryEntry.meta.createdAt,
                    staleAt = memoryEntry.meta.staleAt,
                    expiresAt = memoryEntry.meta.expiresAt,
                    schemaVersion = memoryEntry.meta.schemaVersion,
                )
            } else {
                memoryCache.remove(key)
                if (!isSchemaValid) {
                    diskCache.remove(key)
                }
                corruptRemovals.incrementAndGet()
            }
        }
        l1Misses.incrementAndGet()

        // 2. 尝试 L2 磁盘缓存
        val diskEntry = diskCache.read(key)
        if (diskEntry == null) {
            l2Misses.incrementAndGet()
            return null
        }

        val meta = diskEntry.meta
        if (!allowExpired && meta.isExpired(now)) {
            diskCache.remove(key)
            l2Misses.incrementAndGet()
            return null
        }

        if (meta.schemaVersion != options.schemaVersion) {
            memoryCache.remove(key)
            diskCache.remove(key)
            corruptRemovals.incrementAndGet()
            l2Misses.incrementAndGet()
            return null
        }

        val decoded = try {
            withContext(Dispatchers.Default) { deserializer(diskEntry.bytes) }
        } catch (throwable: Throwable) {
            if (throwable is CancellationException) throw throwable
            memoryCache.remove(key)
            diskCache.remove(key)
            corruptRemovals.incrementAndGet()
            l2Misses.incrementAndGet()
            return null
        }

        l2Hits.incrementAndGet()
        diskCache.touch(key, now)

        // 将有效 L2 命中回填到 L1
        if (options.writeL1 && !meta.isExpired(now)) {
            memoryCache.put(
                key = key,
                value = decoded,
                meta = meta.copy(lastAccessAt = now),
                byteSize = diskEntry.bytes.size.toLong(),
            )
        }

        return CacheResult(
            data = decoded,
            layer = CacheLayer.DISK,
            isStale = meta.isStale(now) || meta.isExpired(now),
            createdAt = meta.createdAt,
            staleAt = meta.staleAt,
            expiresAt = meta.expiresAt,
            schemaVersion = meta.schemaVersion,
        )
    }

    private suspend fun <T : Any> fetchAndStore(
        key: String,
        options: CacheOptions,
        serializer: (T) -> ByteArray,
        fetcher: suspend () -> T,
    ): CacheResult<T> {
        val token = captureGeneration(key)
        val data = singleFlight.execute(key) {
            networkFetches.incrementAndGet()
            fetcher()
        }
        val now = nowMillis()
        val meta = writeIfFresh(
            key = key,
            token = token,
            value = data,
            options = options,
            serializer = serializer,
            now = now,
        )
        return CacheResult(
            data = data,
            layer = CacheLayer.NETWORK,
            isStale = false,
            createdAt = meta.createdAt,
            staleAt = meta.staleAt,
            expiresAt = meta.expiresAt,
            schemaVersion = meta.schemaVersion,
        )
    }

    private fun <T : Any> scheduleSwrRefresh(
        key: String,
        options: CacheOptions,
        serializer: (T) -> ByteArray,
        fetcher: suspend () -> T,
    ) {
        val shouldLaunch = synchronized(swrInFlightLock) {
            swrInFlightKeys.add(key)
        }
        if (!shouldLaunch) return

        val token = captureGeneration(key)
        swrRefreshes.incrementAndGet()
        backgroundScope.launch(ioDispatcher) {
            try {
                val refreshed = singleFlight.execute(key) {
                    networkFetches.incrementAndGet()
                    fetcher()
                }
                writeIfFresh(
                    key = key,
                    token = token,
                    value = refreshed,
                    options = options,
                    serializer = serializer,
                    now = nowMillis(),
                )
            } catch (throwable: Throwable) {
                if (throwable is CancellationException) throw throwable
                // SWR 后台刷新失败静默忽略，保留现有陈旧缓存供展示
            } finally {
                synchronized(swrInFlightLock) {
                    swrInFlightKeys.remove(key)
                }
            }
        }
    }

    private suspend fun <T : Any> writeIfFresh(
        key: String,
        token: GenerationToken,
        value: T,
        options: CacheOptions,
        serializer: (T) -> ByteArray,
        now: Long,
    ): CacheEntryMeta {
        val bytes = withContext(Dispatchers.Default) { serializer(value) }
        val meta = buildMeta(
            key = key,
            options = options,
            byteSize = bytes.size.toLong(),
            now = now,
        )
        if (!isGenerationFresh(key, token)) {
            return meta
        }
        if (options.writeL1) {
            memoryCache.put(key = key, value = value, meta = meta, byteSize = bytes.size.toLong())
        }
        if (options.writeL2 && isGenerationFresh(key, token)) {
            diskCache.write(meta = meta, bytes = bytes)
        }
        return meta
    }

    private fun buildMeta(
        key: String,
        options: CacheOptions,
        byteSize: Long,
        now: Long,
    ): CacheEntryMeta {
        val safeTtl = options.ttlMs.coerceAtLeast(0L)
        val safeStaleTtl = options.staleTtlMs.coerceAtLeast(0L).coerceAtMost(safeTtl)
        return CacheEntryMeta(
            key = key,
            namespace = options.namespace,
            scope = options.scope,
            fileName = OkioDiskCacheStore.hashKeyToFileName(key),
            sizeBytes = byteSize,
            createdAt = now,
            staleAt = if (safeStaleTtl > 0L) now + safeStaleTtl else 0L,
            expiresAt = if (safeTtl > 0L) now + safeTtl else 0L,
            lastAccessAt = now,
            schemaVersion = options.schemaVersion,
            tags = CacheKey.normalizeTags(options.tags),
        )
    }

    private fun captureGeneration(key: String): GenerationToken = synchronized(generationLock) {
        GenerationToken(
            global = globalGeneration,
            key = keyGenerations[key] ?: 0L,
        )
    }

    private fun bumpKeyGeneration(key: String) = synchronized(generationLock) {
        keyGenerations[key] = (keyGenerations[key] ?: 0L) + 1L
    }

    private fun bumpGlobalGeneration() = synchronized(generationLock) {
        globalGeneration += 1L
    }

    private fun isGenerationFresh(key: String, token: GenerationToken): Boolean =
        synchronized(generationLock) {
            globalGeneration == token.global && (keyGenerations[key] ?: 0L) == token.key
        }

    private data class GenerationToken(
        val global: Long,
        val key: Long,
    )
}
