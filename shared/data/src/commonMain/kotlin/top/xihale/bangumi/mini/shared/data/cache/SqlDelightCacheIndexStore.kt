package top.xihale.bangumi.mini.shared.data.cache

import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.core.utils.debugLog
import top.xihale.bangumi.mini.shared.libnative.System
import top.xihale.bangumi.mini.shared.native.CacheEntry
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

/**
 * 基于 SQLDelight `CacheEntry` 表的磁盘缓存索引存储实现。
 *
 * 所有数据库访问均切换至 [ioDispatcher] 并捕获异常记录日志，避免 SQLite 异常影响上层业务流程。
 *
 * @param ioDispatcher 数据库 I/O 调度器，默认取 [Dispatchers.IO]。
 */
class SqlDelightCacheIndexStore(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : CacheIndexStore {
    private val queries get() = System.database.cacheEntryQueries

    override suspend fun upsert(meta: CacheEntryMeta) = withContext(ioDispatcher) {
        runCatching {
            queries.upsert(
                cacheKey = meta.key,
                namespace = meta.namespace,
                scope = meta.scope.toLong(),
                tags = meta.tags,
                schemaVersion = meta.schemaVersion.toLong(),
                createdAt = meta.createdAt,
                staleAt = meta.staleAt,
                expiresAt = meta.expiresAt,
                lastAccessAt = meta.lastAccessAt,
                sizeBytes = meta.sizeBytes,
                fileName = meta.fileName,
            )
        }.onFailure {
            debugLog { it }
        }
        Unit
    }

    override suspend fun get(key: String): CacheEntryMeta? = withContext(ioDispatcher) {
        runCatching {
            queries.selectByKey(key).executeAsOneOrNull()?.toMeta()
        }.onFailure {
            debugLog { it }
        }.getOrNull()
    }

    override suspend fun touchAccess(key: String, accessTime: Long) = withContext(ioDispatcher) {
        runCatching {
            queries.touchAccess(lastAccessAt = accessTime, cacheKey = key)
        }.onFailure {
            debugLog { it }
        }
        Unit
    }

    override suspend fun remove(key: String): CacheEntryMeta? = withContext(ioDispatcher) {
        runCatching {
            queries.transactionWithResult {
                val existing = queries.selectByKey(key).executeAsOneOrNull()?.toMeta()
                if (existing != null) {
                    queries.deleteByKey(key)
                }
                existing
            }
        }.onFailure {
            debugLog { it }
        }.getOrNull()
    }

    override suspend fun removeByNamespace(@CacheNamespace namespace: String): List<CacheEntryMeta> =
        withContext(ioDispatcher) {
            runCatching {
                queries.transactionWithResult {
                    val existing = queries.selectByNamespace(namespace).executeAsList().map { it.toMeta() }
                    if (existing.isNotEmpty()) {
                        queries.deleteByNamespace(namespace)
                    }
                    existing
                }
            }.onFailure {
                debugLog { it }
            }.getOrDefault(emptyList())
        }

    override suspend fun removeByScope(@CacheScope scope: Int): List<CacheEntryMeta> =
        withContext(ioDispatcher) {
            runCatching {
                queries.transactionWithResult {
                    val scopeLong = scope.toLong()
                    val existing = queries.selectByScope(scopeLong).executeAsList().map { it.toMeta() }
                    if (existing.isNotEmpty()) {
                        queries.deleteByScope(scopeLong)
                    }
                    existing
                }
            }.onFailure {
                debugLog { it }
            }.getOrDefault(emptyList())
        }

    override suspend fun keysByPrefix(prefix: String): List<String> = withContext(ioDispatcher) {
        runCatching {
            queries.selectByPrefix(prefix).executeAsList().map { it.cacheKey }
        }.onFailure {
            debugLog { it }
        }.getOrDefault(emptyList())
    }

    override suspend fun keysByTag(tag: String): List<String> = withContext(ioDispatcher) {
        runCatching {
            queries.selectByTag(tag).executeAsList().map { it.cacheKey }
        }.onFailure {
            debugLog { it }
        }.getOrDefault(emptyList())
    }

    override suspend fun keysByNamespace(@CacheNamespace namespace: String): List<String> =
        withContext(ioDispatcher) {
            runCatching {
                queries.selectByNamespace(namespace).executeAsList().map { it.cacheKey }
            }.onFailure {
                debugLog { it }
            }.getOrDefault(emptyList())
        }

    override suspend fun keysByScope(@CacheScope scope: Int): List<String> =
        withContext(ioDispatcher) {
            runCatching {
                queries.selectByScope(scope.toLong()).executeAsList().map { it.cacheKey }
            }.onFailure {
                debugLog { it }
            }.getOrDefault(emptyList())
        }

    override suspend fun expiredKeys(now: Long): List<String> = withContext(ioDispatcher) {
        runCatching {
            queries.selectExpired(now).executeAsList().map { it.cacheKey }
        }.onFailure {
            debugLog { it }
        }.getOrDefault(emptyList())
    }

    override suspend fun leastRecentlyUsed(limit: Int): List<CacheEntryMeta> = withContext(ioDispatcher) {
        if (limit <= 0) return@withContext emptyList()
        runCatching {
            queries.selectLeastRecentlyUsed(limit.toLong()).executeAsList().map { it.toMeta() }
        }.onFailure {
            debugLog { it }
        }.getOrDefault(emptyList())
    }

    override suspend fun allEntries(): List<CacheEntryMeta> = withContext(ioDispatcher) {
        runCatching {
            queries.selectAllKeys().executeAsList().mapNotNull { key ->
                queries.selectByKey(key).executeAsOneOrNull()?.toMeta()
            }
        }.onFailure {
            debugLog { it }
        }.getOrDefault(emptyList())
    }

    override suspend fun allFileNames(): Set<String> = withContext(ioDispatcher) {
        runCatching {
            queries.selectAllFileNames().executeAsList().toSet()
        }.onFailure {
            debugLog { it }
        }.getOrDefault(emptySet())
    }

    override suspend fun totalBytes(): Long = withContext(ioDispatcher) {
        runCatching {
            queries.sumSizeBytes().executeAsOne()
        }.onFailure {
            debugLog { it }
        }.getOrDefault(0L)
    }

    override suspend fun entryCount(): Int = withContext(ioDispatcher) {
        runCatching {
            queries.countEntries().executeAsOne().toInt()
        }.onFailure {
            debugLog { it }
        }.getOrDefault(0)
    }

    override suspend fun clear(): List<CacheEntryMeta> = withContext(ioDispatcher) {
        runCatching {
            queries.transactionWithResult {
                val all = queries.selectAllKeys().executeAsList().mapNotNull { key ->
                    queries.selectByKey(key).executeAsOneOrNull()?.toMeta()
                }
                queries.deleteAll()
                all
            }
        }.onFailure {
            debugLog { it }
        }.getOrDefault(emptyList())
    }

    private fun CacheEntry.toMeta(): CacheEntryMeta = CacheEntryMeta(
        key = cacheKey,
        namespace = namespace,
        scope = scope.toInt(),
        fileName = fileName,
        sizeBytes = sizeBytes,
        createdAt = createdAt,
        staleAt = staleAt,
        expiresAt = expiresAt,
        lastAccessAt = lastAccessAt,
        schemaVersion = schemaVersion.toInt(),
        tags = tags,
    )
}
