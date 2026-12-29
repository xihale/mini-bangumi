package top.xihale.bangumi.mini.shared.data.cache

import kotlinx.atomicfu.atomic
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope

/**
 * 基于内存 Map 与 [Mutex] 的 [CacheIndexStore] 测试替身，支持记录 `upsert` 调用次数并允许子类覆写扩展。
 */
internal open class FakeCacheIndexStore : CacheIndexStore {
    private val mutex = Mutex()
    private val entries = mutableMapOf<String, CacheEntryMeta>()
    private val upserts = atomic(0)

    val upsertCount: Int
        get() = upserts.value

    override suspend fun upsert(meta: CacheEntryMeta) = mutex.withLock {
        upserts.incrementAndGet()
        entries[meta.key] = meta
    }

    override suspend fun get(key: String): CacheEntryMeta? = mutex.withLock {
        entries[key]
    }

    override suspend fun touchAccess(key: String, accessTime: Long) = mutex.withLock {
        entries[key]?.let { entries[key] = it.copy(lastAccessAt = accessTime) }
        Unit
    }

    override suspend fun touchAccessBatch(updates: List<Pair<String, Long>>) = mutex.withLock {
        for ((key, accessTime) in updates) {
            entries[key]?.let { entries[key] = it.copy(lastAccessAt = accessTime) }
        }
    }

    override suspend fun remove(key: String): CacheEntryMeta? = mutex.withLock {
        entries.remove(key)
    }

    override suspend fun removeAll(keys: Collection<String>): List<CacheEntryMeta> = mutex.withLock {
        keys.mapNotNull { entries.remove(it) }
    }

    override suspend fun removeByNamespace(@CacheNamespace namespace: String): List<CacheEntryMeta> =
        mutex.withLock {
            val removed = entries.values.filter { it.namespace == namespace }
            removed.forEach { entries.remove(it.key) }
            removed
        }

    override suspend fun removeByScope(@CacheScope scope: Int): List<CacheEntryMeta> =
        mutex.withLock {
            val removed = entries.values.filter { it.scope == scope }
            removed.forEach { entries.remove(it.key) }
            removed
        }

    override suspend fun removeByTag(tag: String): List<CacheEntryMeta> = mutex.withLock {
        val removed = entries.values.filter { CacheKey.hasTag(it.tags, tag) }
        removed.forEach { entries.remove(it.key) }
        removed
    }

    override suspend fun removeByPrefix(prefix: String): List<CacheEntryMeta> = mutex.withLock {
        val removed = entries.values.filter { it.key.startsWith(prefix) }
        removed.forEach { entries.remove(it.key) }
        removed
    }

    override suspend fun removeExpired(now: Long): List<CacheEntryMeta> = mutex.withLock {
        val removed = entries.values.filter { it.isExpired(now) }
        removed.forEach { entries.remove(it.key) }
        removed
    }

    override suspend fun keysByPrefix(prefix: String): List<String> = mutex.withLock {
        entries.keys.filter { it.startsWith(prefix) }
    }

    override suspend fun keysByTag(tag: String): List<String> = mutex.withLock {
        entries.values.filter { CacheKey.hasTag(it.tags, tag) }.map { it.key }
    }

    override suspend fun keysByNamespace(@CacheNamespace namespace: String): List<String> =
        mutex.withLock {
            entries.values.filter { it.namespace == namespace }.map { it.key }
        }

    override suspend fun keysByScope(@CacheScope scope: Int): List<String> = mutex.withLock {
        entries.values.filter { it.scope == scope }.map { it.key }
    }

    override suspend fun expiredKeys(now: Long): List<String> = mutex.withLock {
        entries.values.filter { it.isExpired(now) }.map { it.key }
    }

    override suspend fun leastRecentlyUsed(limit: Int): List<CacheEntryMeta> = mutex.withLock {
        entries.values.sortedBy { it.lastAccessAt }.take(limit)
    }

    override suspend fun allEntries(): List<CacheEntryMeta> = mutex.withLock {
        entries.values.toList()
    }

    override suspend fun allFileNames(): Set<String> = mutex.withLock {
        entries.values.map { it.fileName }.toSet()
    }

    override suspend fun totalBytes(): Long = mutex.withLock {
        entries.values.sumOf { it.sizeBytes }
    }

    override suspend fun entryCount(): Int = mutex.withLock {
        entries.size
    }

    override suspend fun clear(): List<CacheEntryMeta> = mutex.withLock {
        val all = entries.values.toList()
        entries.clear()
        all
    }
}
