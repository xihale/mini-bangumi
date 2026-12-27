package top.xihale.bangumi.mini.shared.data.cache

import top.xihale.bangumi.mini.shared.core.types.cache.CacheDefaults
import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.libnative.System
import kotlinx.atomicfu.atomic
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okio.ByteString.Companion.encodeUtf8
import okio.FileSystem
import okio.Path
import okio.IOException

/**
 * 磁盘缓存索引存储接口。
 *
 * 与具体数据库实现解耦，便于生产环境接入 SQLDelight 以及测试环境使用内存索引实现。
 */
interface CacheIndexStore {
    /**
     * 插入或覆盖一条缓存元数据记录。
     *
     * @param meta 待保存的元数据。
     */
    suspend fun upsert(meta: CacheEntryMeta)

    /**
     * 根据缓存键查询元数据。
     *
     * @param key 缓存键。
     * @return 对应元数据，不存在时返回 `null`。
     */
    suspend fun get(key: String): CacheEntryMeta?

    /**
     * 更新指定条目的最近访问时间戳。
     *
     * @param key 缓存键。
     * @param accessTime 访问时间戳（毫秒）。
     */
    suspend fun touchAccess(key: String, accessTime: Long)

    /**
     * 批量更新多条缓存记录的最近访问时间戳。
     *
     * @param updates 缓存键与访问时间戳（毫秒）的有序列表。
     */
    suspend fun touchAccessBatch(updates: List<Pair<String, Long>>)

    /**
     * 移除指定键的索引记录。
     *
     * @param key 缓存键。
     * @return 被移除的元数据，不存在时返回 `null`。
     */
    suspend fun remove(key: String): CacheEntryMeta?

    /**
     * 批量移除指定缓存键集合对应的索引记录。
     *
     * @param keys 待移除的缓存键集合。
     * @return 实际被移除的元数据列表。
     */
    suspend fun removeAll(keys: Collection<String>): List<CacheEntryMeta>

    /**
     * 移除指定命名空间下的全部索引记录。
     *
     * @param namespace 业务命名空间，取值见 [CacheNamespace]。
     * @return 被移除的元数据列表。
     */
    suspend fun removeByNamespace(@CacheNamespace namespace: String): List<CacheEntryMeta>

    /**
     * 移除指定作用域下的全部索引记录。
     *
     * @param scope 缓存作用域，取值见 [CacheScope]。
     * @return 被移除的元数据列表。
     */
    suspend fun removeByScope(@CacheScope scope: Int): List<CacheEntryMeta>

    /**
     * 移除包含指定标签的全部索引记录。
     *
     * @param tag 目标业务标签。
     * @return 被移除的元数据列表。
     */
    suspend fun removeByTag(tag: String): List<CacheEntryMeta>

    /**
     * 移除键匹配指定前缀的全部索引记录。
     *
     * @param prefix 缓存键前缀。
     * @return 被移除的元数据列表。
     */
    suspend fun removeByPrefix(prefix: String): List<CacheEntryMeta>

    /**
     * 移除在指定时间点已过期的全部索引记录。
     *
     * @param now 当前时间戳（毫秒）。
     * @return 被移除的元数据列表。
     */
    suspend fun removeExpired(now: Long): List<CacheEntryMeta>

    /**
     * 查询所有键匹配指定前缀的缓存键。
     *
     * @param prefix 键前缀。
     * @return 匹配的缓存键列表。
     */
    suspend fun keysByPrefix(prefix: String): List<String>

    /**
     * 查询所有包含指定标签的缓存键。
     *
     * @param tag 目标标签。
     * @return 匹配的缓存键列表。
     */
    suspend fun keysByTag(tag: String): List<String>

    /**
     * 查询指定命名空间下的全部缓存键。
     *
     * @param namespace 业务命名空间，取值见 [CacheNamespace]。
     * @return 匹配的缓存键列表。
     */
    suspend fun keysByNamespace(@CacheNamespace namespace: String): List<String>

    /**
     * 查询指定作用域下的全部缓存键。
     *
     * @param scope 缓存作用域，取值见 [CacheScope]。
     * @return 匹配的缓存键列表。
     */
    suspend fun keysByScope(@CacheScope scope: Int): List<String>

    /**
     * 查询在指定时间点已过期的全部缓存键。
     *
     * @param now 当前时间戳（毫秒）。
     * @return 已过期的缓存键列表。
     */
    suspend fun expiredKeys(now: Long): List<String>

    /**
     * 按最近最少使用顺序返回指定数量的元数据记录。
     *
     * @param limit 最大返回条数。
     * @return 按 [CacheEntryMeta.lastAccessAt] 升序排列的记录列表。
     */
    suspend fun leastRecentlyUsed(limit: Int): List<CacheEntryMeta>

    /**
     * 返回全部索引记录。
     *
     * @return 全部元数据列表。
     */
    suspend fun allEntries(): List<CacheEntryMeta>

    /**
     * 返回全部索引关联的文件名集合。
     *
     * @return 文件名集合。
     */
    suspend fun allFileNames(): Set<String>

    /**
     * 统计全部索引记录的字节总数。
     *
     * @return 总字节数。
     */
    suspend fun totalBytes(): Long

    /**
     * 统计索引条目总数。
     *
     * @return 条目总数。
     */
    suspend fun entryCount(): Int

    /**
     * 清空全部索引记录并返回被清空的记录。
     *
     * @return 被清空的元数据列表。
     */
    suspend fun clear(): List<CacheEntryMeta>
}

/**
 * 磁盘缓存读取结果。
 *
 * @param meta 条目元数据。
 * @param bytes 原始文件字节内容。
 */
data class DiskCacheReadResult(
    val meta: CacheEntryMeta,
    val bytes: ByteArray,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DiskCacheReadResult) return false
        return meta == other.meta && bytes.contentEquals(other.bytes)
    }

    override fun hashCode(): Int {
        var result = meta.hashCode()
        result = 31 * result + bytes.contentHashCode()
        return result
    }
}

/**
 * L2 磁盘缓存存储抽象接口。
 */
interface DiskCacheStore {
    /**
     * 磁盘缓存总容量上限（字节）。
     */
    val maxBytes: Long

    /**
     * 磁盘缓存最大条目数上限。
     */
    val maxEntries: Int

    /**
     * 单条缓存允许落盘的最大字节数。
     */
    val maxEntryBytes: Long

    /**
     * 读取指定键对应的磁盘缓存内容及元数据。
     *
     * @param key 缓存键。
     * @return 存在且文件可读时返回 [DiskCacheReadResult]，否则返回 `null`。
     */
    suspend fun read(key: String): DiskCacheReadResult?

    /**
     * 原子写入一条缓存负载及元数据，并在写入后按 LRU 限制裁剪空间。
     *
     * @param meta 条目元数据。
     * @param bytes 原始字节负载。
     * @return 写入成功返回 `true`，被体积限制跳过或失败返回 `false`。
     */
    suspend fun write(meta: CacheEntryMeta, bytes: ByteArray): Boolean

    /**
     * 更新指定条目的最近访问时间戳。
     *
     * @param key 缓存键。
     * @param accessTime 访问时间戳（毫秒）。
     */
    suspend fun touch(key: String, accessTime: Long)

    /**
     * 删除指定键对应的索引和磁盘文件。
     *
     * @param key 缓存键。
     * @return 释放的字节数。
     */
    suspend fun remove(key: String): Long

    /**
     * 使指定命名空间下的所有磁盘条目失效。
     *
     * @param namespace 业务命名空间，取值见 [CacheNamespace]。
     * @return 实际删除的条目数。
     */
    suspend fun invalidateNamespace(@CacheNamespace namespace: String): Int

    /**
     * 使指定作用域下的所有磁盘条目失效。
     *
     * @param scope 缓存作用域，取值见 [CacheScope]。
     * @return 实际删除的条目数。
     */
    suspend fun invalidateScope(@CacheScope scope: Int): Int

    /**
     * 使包含指定标签的所有磁盘条目失效。
     *
     * @param tag 目标业务标签。
     * @return 实际删除的条目数。
     */
    suspend fun invalidateTag(tag: String): Int

    /**
     * 使键匹配指定前缀的所有磁盘条目失效。
     *
     * @param prefix 缓存键前缀。
     * @return 实际删除的条目数。
     */
    suspend fun invalidatePrefix(prefix: String): Int

    /**
     * 清理在指定时间点已过期的全部磁盘缓存。
     *
     * @param now 当前时间戳（毫秒）。
     * @return 实际清理的条目数。
     */
    suspend fun pruneExpired(now: Long): Int

    /**
     * 按 LRU 规则裁剪磁盘缓存至指定容量上限之内。
     *
     * @param maxBytes 目标最大字节数，默认取 [DiskCacheStore.maxBytes]。
     * @param maxEntries 目标最大条目数，默认取 [DiskCacheStore.maxEntries]。
     * @return 实际淘汰的条目数。
     */
    suspend fun trimToLimit(
        maxBytes: Long = this.maxBytes,
        maxEntries: Int = this.maxEntries,
    ): Int

    /**
     * 清空全部磁盘缓存文件及索引。
     *
     * @return 释放的字节总数。
     */
    suspend fun clear(): Long

    /**
     * 查询当前磁盘缓存占用的总字节数。
     *
     * @return 总字节数。
     */
    suspend fun sizeBytes(): Long

    /**
     * 查询当前磁盘缓存条目总数。
     *
     * @return 条目总数。
     */
    suspend fun entryCount(): Int

    /**
     * 清理目录中无索引引用的孤儿文件及残留临时文件。
     *
     * @return 删除的孤儿文件数量。
     */
    suspend fun cleanupOrphanFiles(): Int

    /**
     * 按命名空间汇总当前磁盘缓存条目数与占用字节数（仅统计未过期条目）。
     *
     * @return 按占用字节数降序、条目数降序排列的命名空间摘要列表。
     */
    suspend fun namespaceBreakdown(): List<CacheNamespaceSummary> = emptyList()
}

/**
 * 基于 Okio [FileSystem] 与 [CacheIndexStore] 实现的 L2 磁盘缓存存储。
 *
 * 采用「写临时文件再原子重命名」避免半截文件损坏，使用 SHA-256 将缓存键映射为安全文件名，
 * 并通过按键分片锁（Striped Mutex）与独立维护锁分离并发读写与后台维护。
 * 访问时间更新 [touch] 通过异步批量通道合并写入，避免 L2 命中路径二次抢占写锁。
 *
 * @param fileSystem Okio 文件系统抽象。
 * @param directory 缓存文件存放目录。
 * @param indexStore 元数据索引存储。
 * @param maxBytes 最大总容量（字节），默认取 [CacheDefaults.DEFAULT_L2_MAX_BYTES]。
 * @param maxEntries 最大条目数，默认取 [CacheDefaults.DEFAULT_L2_MAX_ENTRIES]。
 * @param maxEntryBytes 单条最大字节数，默认取 [CacheDefaults.DEFAULT_MAX_ENTRY_BYTES]。
 * @param ioDispatcher 磁盘 I/O 调度器，默认取 [Dispatchers.IO]。
 * @param nowMillis 可注入的时间戳提供函数，默认取 [System.currentTimeMillis]。
 * @param touchScope 用于托管异步批量 `touch` 刷新协程的作用域，默认使用独立 [SupervisorJob] + [ioDispatcher]。
 */
class OkioDiskCacheStore(
    private val fileSystem: FileSystem,
    private val directory: Path,
    private val indexStore: CacheIndexStore,
    override val maxBytes: Long = CacheDefaults.DEFAULT_L2_MAX_BYTES,
    override val maxEntries: Int = CacheDefaults.DEFAULT_L2_MAX_ENTRIES,
    override val maxEntryBytes: Long = CacheDefaults.DEFAULT_MAX_ENTRY_BYTES,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val nowMillis: () -> Long = { System.currentTimeMillis() },
    private val touchScope: CoroutineScope = CoroutineScope(SupervisorJob() + ioDispatcher),
) : DiskCacheStore {
    private val stripeMutexes = Array(STRIPE_COUNT) { Mutex() }
    private val maintenanceMutex = Mutex()
    private val tempCounter = atomic(0L)
    private val touchFlusherStarted = atomic(false)
    private val touchChannel = Channel<Pair<String, Long>>(
        capacity = TOUCH_CHANNEL_CAPACITY,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    private fun stripeMutex(key: String): Mutex =
        stripeMutexes[key.hashCode() and (STRIPE_COUNT - 1)]

    private fun ensureTouchFlusherStarted() {
        if (!touchFlusherStarted.compareAndSet(expect = false, update = true)) return
        touchScope.launch(ioDispatcher) {
            val pending = LinkedHashMap<String, Long>()
            while (true) {
                val first = if (pending.isEmpty()) {
                    touchChannel.receive()
                } else {
                    withTimeoutOrNull(TOUCH_FLUSH_INTERVAL_MS) {
                        touchChannel.receive()
                    }
                }
                if (first != null) {
                    pending[first.first] = first.second
                    // 尽力排空当前已缓冲的更新，按 key 合并只保留最新时间戳
                    while (pending.size < TOUCH_BATCH_SIZE) {
                        val next = touchChannel.tryReceive().getOrNull() ?: break
                        pending[next.first] = next.second
                    }
                }
                if (pending.isNotEmpty() && (first == null || pending.size >= TOUCH_BATCH_SIZE)) {
                    flushPendingTouches(pending)
                }
            }
        }
    }

    private suspend fun flushPendingTouches(pending: LinkedHashMap<String, Long>) {
        if (pending.isEmpty()) return
        val snapshot = ArrayList<Pair<String, Long>>(pending.size)
        for ((k, ts) in pending) {
            snapshot.add(k to ts)
        }
        pending.clear()
        runCatching { indexStore.touchAccessBatch(snapshot) }
    }

    override suspend fun read(key: String): DiskCacheReadResult? = stripeMutex(key).withLock {
        withContext(ioDispatcher) {
            val meta = indexStore.get(key) ?: return@withContext null
            val path = directory / meta.fileName
            if (!fileSystem.exists(path)) {
                indexStore.remove(key)
                return@withContext null
            }
            val bytes = try {
                fileSystem.read(path) { readByteArray() }
            } catch (_: IOException) {
                runCatching { fileSystem.delete(path) }
                indexStore.remove(key)
                return@withContext null
            }
            DiskCacheReadResult(meta = meta, bytes = bytes)
        }
    }

    override suspend fun write(meta: CacheEntryMeta, bytes: ByteArray): Boolean {
        val byteSize = bytes.size.toLong()
        if (maxBytes <= 0L || maxEntries <= 0 || byteSize > maxEntryBytes || byteSize > maxBytes) {
            return false
        }
        val written = stripeMutex(meta.key).withLock {
            withContext(ioDispatcher) {
                ensureDirectoryExists()
                val fileName = meta.fileName.ifBlank { hashKeyToFileName(meta.key) }
                val targetPath = directory / fileName
                val tempPath = directory / "$fileName$TEMP_SUFFIX${tempCounter.incrementAndGet()}"
                try {
                    fileSystem.write(tempPath) { write(bytes) }
                    moveAtomically(source = tempPath, target = targetPath)
                    val now = nowMillis()
                    val normalizedMeta = meta.copy(
                        fileName = fileName,
                        sizeBytes = byteSize,
                        lastAccessAt = if (meta.lastAccessAt > 0L) meta.lastAccessAt else now,
                    )
                    indexStore.upsert(normalizedMeta)
                    true
                } catch (_: IOException) {
                    runCatching { fileSystem.delete(tempPath) }
                    false
                }
            }
        }
        if (written && maintenanceMutex.tryLock()) {
            try {
                withContext(ioDispatcher) {
                    trimLocked(maxBytes = maxBytes, maxEntries = maxEntries)
                }
            } finally {
                maintenanceMutex.unlock()
            }
        }
        return written
    }

    override suspend fun touch(key: String, accessTime: Long) {
        ensureTouchFlusherStarted()
        touchChannel.trySend(key to accessTime)
    }

    override suspend fun remove(key: String): Long = stripeMutex(key).withLock {
        withContext(ioDispatcher) {
            removeEntryLocked(key)
        }
    }

    override suspend fun invalidateNamespace(@CacheNamespace namespace: String): Int =
        maintenanceMutex.withLock {
            withContext(ioDispatcher) {
                val removed = indexStore.removeByNamespace(namespace)
                for (meta in removed) {
                    deleteFileQuietly(meta.fileName)
                }
                removed.size
            }
        }

    override suspend fun invalidateScope(@CacheScope scope: Int): Int = maintenanceMutex.withLock {
        withContext(ioDispatcher) {
            val removed = indexStore.removeByScope(scope)
            for (meta in removed) {
                deleteFileQuietly(meta.fileName)
            }
            removed.size
        }
    }

    override suspend fun invalidateTag(tag: String): Int = maintenanceMutex.withLock {
        withContext(ioDispatcher) {
            val removed = indexStore.removeByTag(tag)
            for (meta in removed) {
                deleteFileQuietly(meta.fileName)
            }
            removed.size
        }
    }

    override suspend fun invalidatePrefix(prefix: String): Int = maintenanceMutex.withLock {
        withContext(ioDispatcher) {
            val removed = indexStore.removeByPrefix(prefix)
            for (meta in removed) {
                deleteFileQuietly(meta.fileName)
            }
            removed.size
        }
    }

    override suspend fun pruneExpired(now: Long): Int = maintenanceMutex.withLock {
        withContext(ioDispatcher) {
            val removed = indexStore.removeExpired(now)
            for (meta in removed) {
                deleteFileQuietly(meta.fileName)
            }
            removed.size
        }
    }

    override suspend fun trimToLimit(maxBytes: Long, maxEntries: Int): Int = maintenanceMutex.withLock {
        withContext(ioDispatcher) {
            trimLocked(maxBytes = maxBytes, maxEntries = maxEntries)
        }
    }

    override suspend fun clear(): Long = maintenanceMutex.withLock {
        withContext(ioDispatcher) {
            val removed = indexStore.clear()
            var freedBytes = 0L
            for (meta in removed) {
                freedBytes += meta.sizeBytes
                deleteFileQuietly(meta.fileName)
            }
            if (fileSystem.exists(directory)) {
                val leftovers = runCatching { fileSystem.list(directory) }.getOrDefault(emptyList())
                for (path in leftovers) {
                    if (runCatching { fileSystem.metadata(path).isRegularFile }.getOrDefault(false)) {
                        runCatching { fileSystem.delete(path) }
                    }
                }
            }
            freedBytes
        }
    }

    override suspend fun sizeBytes(): Long = withContext(ioDispatcher) {
        indexStore.totalBytes()
    }

    override suspend fun entryCount(): Int = withContext(ioDispatcher) {
        indexStore.entryCount()
    }

    override suspend fun cleanupOrphanFiles(): Int = maintenanceMutex.withLock {
        withContext(ioDispatcher) {
            if (!fileSystem.exists(directory)) return@withContext 0
            val trackedFiles = indexStore.allFileNames()
            val files = runCatching { fileSystem.list(directory) }.getOrDefault(emptyList())
            var removedCount = 0
            for (path in files) {
                val isRegular = runCatching { fileSystem.metadata(path).isRegularFile }.getOrDefault(false)
                if (isRegular && path.name !in trackedFiles) {
                    if (runCatching { fileSystem.delete(path) }.isSuccess) {
                        removedCount += 1
                    }
                }
            }
            removedCount
        }
    }

    override suspend fun namespaceBreakdown(): List<CacheNamespaceSummary> = withContext(ioDispatcher) {
        val now = nowMillis()
        indexStore.allEntries()
            .asSequence()
            .filterNot { it.isExpired(now) }
            .groupBy { it.namespace }
            .map { (namespace, metas) ->
                CacheNamespaceSummary(
                    namespace = namespace,
                    entries = metas.size,
                    sizeBytes = metas.sumOf { it.sizeBytes },
                )
            }
            .sortedWith(
                compareByDescending<CacheNamespaceSummary> { it.sizeBytes }
                    .thenByDescending { it.entries }
                    .thenBy { it.namespace },
            )
    }

    private suspend fun trimLocked(maxBytes: Long, maxEntries: Int): Int {
        var totalBytes = indexStore.totalBytes()
        var entryCount = indexStore.entryCount()
        if (totalBytes <= maxBytes && entryCount <= maxEntries) return 0

        val overByCount = (entryCount - maxEntries).coerceAtLeast(0)
        val batchLimit = maxOf(overByCount + TRIM_BATCH_PADDING, TRIM_MIN_BATCH)
        var evictedCount = 0

        while (totalBytes > maxBytes || entryCount > maxEntries) {
            val candidates = indexStore.leastRecentlyUsed(batchLimit)
            if (candidates.isEmpty()) break
            var plannedBytes = totalBytes
            var plannedCount = entryCount
            val keysToEvict = ArrayList<String>(candidates.size)
            for (candidate in candidates) {
                if (plannedBytes <= maxBytes && plannedCount <= maxEntries) break
                keysToEvict.add(candidate.key)
                plannedBytes = (plannedBytes - candidate.sizeBytes).coerceAtLeast(0L)
                plannedCount = (plannedCount - 1).coerceAtLeast(0)
            }
            if (keysToEvict.isEmpty()) break
            val removed = indexStore.removeAll(keysToEvict)
            if (removed.isEmpty()) break
            for (meta in removed) {
                deleteFileQuietly(meta.fileName)
                totalBytes = (totalBytes - meta.sizeBytes).coerceAtLeast(0L)
                entryCount = (entryCount - 1).coerceAtLeast(0)
                evictedCount += 1
            }
        }
        return evictedCount
    }

    private suspend fun removeEntryLocked(key: String): Long {
        val removed = indexStore.remove(key) ?: return 0L
        deleteFileQuietly(removed.fileName)
        return removed.sizeBytes
    }

    private fun deleteFileQuietly(fileName: String) {
        if (fileName.isBlank()) return
        val path = directory / fileName
        if (fileSystem.exists(path)) {
            runCatching { fileSystem.delete(path) }
        }
    }

    private fun ensureDirectoryExists() {
        if (!fileSystem.exists(directory)) {
            fileSystem.createDirectories(directory)
        }
    }

    private fun moveAtomically(source: Path, target: Path) {
        try {
            fileSystem.atomicMove(source, target)
        } catch (_: IOException) {
            if (fileSystem.exists(target)) {
                runCatching { fileSystem.delete(target) }
            }
            fileSystem.atomicMove(source, target)
        }
    }

    companion object {
        private const val FILE_EXTENSION = ".cache"
        private const val TEMP_SUFFIX = ".tmp."
        private const val STRIPE_COUNT = 8
        private const val TOUCH_CHANNEL_CAPACITY = 256
        private const val TOUCH_BATCH_SIZE = 32
        private const val TOUCH_FLUSH_INTERVAL_MS = 2_000L
        private const val TRIM_BATCH_PADDING = 16
        private const val TRIM_MIN_BATCH = 32

        /**
         * 使用 SHA-256 将任意缓存键映射为安全的磁盘文件名。
         *
         * @param key 原始缓存键。
         * @return 十六进制摘要拼接 `.cache` 后缀的文件名。
         */
        fun hashKeyToFileName(key: String): String {
            return key.encodeUtf8().sha256().hex() + FILE_EXTENSION
        }
    }
}
