package top.xihale.bangumi.mini.shared.data.cache

import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.core.utils.debugLog
import top.xihale.bangumi.mini.shared.libnative.System
import top.xihale.bangumi.mini.shared.native.CacheEntry
import top.xihale.bangumi.mini.shared.native.CacheEntryQueries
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
 * @param queriesProvider `CacheEntryQueries` 获取函数，默认取 [System.database] 中的查询实例，便于测试注入独立 SQLite 实例。
 */
class SqlDelightCacheIndexStore(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val queriesProvider: () -> CacheEntryQueries = { System.database.cacheEntryQueries },
) : CacheIndexStore {
    private val queries get() = queriesProvider()

    override suspend fun upsert(meta: CacheEntryMeta) = withContext(ioDispatcher) {
        runCatching {
            val parsedTags = parseNormalizedTags(meta.tags)
            queries.transaction {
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
                queries.deleteTagsByKey(meta.key)
                for (tag in parsedTags) {
                    queries.insertTag(tag = tag, cacheKey = meta.key)
                }
            }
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

    override suspend fun touchAccessBatch(updates: List<Pair<String, Long>>) = withContext(ioDispatcher) {
        if (updates.isEmpty()) return@withContext
        runCatching {
            queries.transaction {
                for ((key, accessTime) in updates) {
                    queries.touchAccess(lastAccessAt = accessTime, cacheKey = key)
                }
            }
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
                    queries.deleteTagsByKey(key)
                    queries.deleteByKey(key)
                }
                existing
            }
        }.onFailure {
            debugLog { it }
        }.getOrNull()
    }

    override suspend fun removeAll(keys: Collection<String>): List<CacheEntryMeta> = withContext(ioDispatcher) {
        if (keys.isEmpty()) return@withContext emptyList()
        val uniqueKeys = keys.distinct()
        runCatching {
            queries.transactionWithResult {
                val removed = ArrayList<CacheEntryMeta>(uniqueKeys.size)
                for (chunk in uniqueKeys.chunked(SQLITE_BIND_CHUNK_SIZE)) {
                    val existing = queries.selectByKeys(chunk).executeAsList().map { it.toMeta() }
                    if (existing.isNotEmpty()) {
                        val existingKeys = existing.map { it.key }
                        queries.deleteTagsByKeys(existingKeys)
                        queries.deleteByKeys(existingKeys)
                        removed.addAll(existing)
                    }
                }
                removed
            }
        }.onFailure {
            debugLog { it }
        }.getOrDefault(emptyList())
    }

    override suspend fun removeByNamespace(@CacheNamespace namespace: String): List<CacheEntryMeta> =
        withContext(ioDispatcher) {
            runCatching {
                queries.transactionWithResult {
                    val existing = queries.selectByNamespace(namespace).executeAsList().map { it.toMeta() }
                    if (existing.isNotEmpty()) {
                        deleteTagsInChunks(existing.map { it.key })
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
                        deleteTagsInChunks(existing.map { it.key })
                        queries.deleteByScope(scopeLong)
                    }
                    existing
                }
            }.onFailure {
                debugLog { it }
            }.getOrDefault(emptyList())
        }

    override suspend fun removeByTag(tag: String): List<CacheEntryMeta> = withContext(ioDispatcher) {
        val cleanTag = normalizeSingleTag(tag)
        if (cleanTag.isEmpty()) return@withContext emptyList()
        runCatching {
            queries.transactionWithResult {
                val existing = queries.selectByTag(cleanTag).executeAsList().map { it.toMeta() }
                if (existing.isNotEmpty()) {
                    deleteEntriesAndTagsInChunks(existing.map { it.key })
                }
                existing
            }
        }.onFailure {
            debugLog { it }
        }.getOrDefault(emptyList())
    }

    override suspend fun removeByPrefix(prefix: String): List<CacheEntryMeta> = withContext(ioDispatcher) {
        runCatching {
            queries.transactionWithResult {
                if (prefix.isEmpty()) {
                    val all = queries.selectAll().executeAsList().map { it.toMeta() }
                    if (all.isNotEmpty()) {
                        queries.deleteAllTags()
                        queries.deleteAll()
                    }
                    all
                } else {
                    val existing = selectEntriesByPrefix(prefix).map { it.toMeta() }
                    if (existing.isNotEmpty()) {
                        deleteEntriesAndTagsInChunks(existing.map { it.key })
                    }
                    existing
                }
            }
        }.onFailure {
            debugLog { it }
        }.getOrDefault(emptyList())
    }

    override suspend fun removeExpired(now: Long): List<CacheEntryMeta> = withContext(ioDispatcher) {
        runCatching {
            queries.transactionWithResult {
                val existing = queries.selectExpired(now).executeAsList().map { it.toMeta() }
                if (existing.isNotEmpty()) {
                    deleteTagsInChunks(existing.map { it.key })
                    queries.deleteExpired(now)
                }
                existing
            }
        }.onFailure {
            debugLog { it }
        }.getOrDefault(emptyList())
    }

    override suspend fun keysByPrefix(prefix: String): List<String> = withContext(ioDispatcher) {
        runCatching {
            if (prefix.isEmpty()) {
                queries.selectAllKeys().executeAsList()
            } else {
                selectEntriesByPrefix(prefix).map { it.cacheKey }
            }
        }.onFailure {
            debugLog { it }
        }.getOrDefault(emptyList())
    }

    override suspend fun keysByTag(tag: String): List<String> = withContext(ioDispatcher) {
        val cleanTag = normalizeSingleTag(tag)
        if (cleanTag.isEmpty()) return@withContext emptyList()
        runCatching {
            queries.selectByTag(cleanTag).executeAsList().map { it.cacheKey }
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
            queries.selectAll().executeAsList().map { it.toMeta() }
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
                val all = queries.selectAll().executeAsList().map { it.toMeta() }
                queries.deleteAllTags()
                queries.deleteAll()
                all
            }
        }.onFailure {
            debugLog { it }
        }.getOrDefault(emptyList())
    }

    private fun selectEntriesByPrefix(prefix: String): List<CacheEntry> {
        val prefixEnd = computePrefixUpperBound(prefix)
        return if (prefixEnd != null) {
            queries.selectByPrefix(prefix = prefix, prefixEnd = prefixEnd).executeAsList()
        } else {
            queries.selectByPrefixUnbounded(prefix = prefix).executeAsList()
        }
    }

    private fun deleteTagsInChunks(keys: List<String>) {
        for (chunk in keys.chunked(SQLITE_BIND_CHUNK_SIZE)) {
            queries.deleteTagsByKeys(chunk)
        }
    }

    private fun deleteEntriesAndTagsInChunks(keys: List<String>) {
        for (chunk in keys.chunked(SQLITE_BIND_CHUNK_SIZE)) {
            queries.deleteTagsByKeys(chunk)
            queries.deleteByKeys(chunk)
        }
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

    companion object {
        internal const val SQLITE_BIND_CHUNK_SIZE = 500
        private const val MAX_UNICODE_CODE_POINT = 0x10FFFF

        /**
         * 归一化单个待查询标签，与 [CacheKey.hasTag] 保持一致。
         *
         * @param tag 原始标签字符串。
         * @return 去除分隔符与首尾空白后的标签字符串。
         */
        internal fun normalizeSingleTag(tag: String): String = tag.trim().replace("|", "")

        /**
         * 将 `|tag1|tag2|` 格式的归一化标签字符串拆分为去重后的标签列表。
         *
         * @param tags 归一化后的标签字符串。
         * @return 拆分并过滤空项后的标签列表。
         */
        internal fun parseNormalizedTags(tags: String): List<String> {
            if (tags.isEmpty()) return emptyList()
            return tags.splitToSequence('|')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .toList()
        }

        /**
         * 计算非空前缀在 SQLite UTF-8 `BINARY` 排序下的开区间上界字符串。
         *
         * 跳过 UTF-16 代理区（`U+D800..U+DFFF`），并在前缀全部由最大 Unicode 码点 `U+10FFFF` 组成时返回 `null`。
         *
         * @param prefix 非空缓存键前缀。
         * @return 开区间上界字符串；无上界时返回 `null`。
         */
        internal fun computePrefixUpperBound(prefix: String): String? {
            var index = prefix.length
            while (index > 0) {
                val lastChar = prefix[index - 1]
                val codePoint: Int
                val cpStart: Int
                if (lastChar.isLowSurrogate() && index >= 2 && prefix[index - 2].isHighSurrogate()) {
                    val high = prefix[index - 2].code
                    val low = lastChar.code
                    codePoint = 0x10000 + ((high - 0xD800) shl 10) + (low - 0xDC00)
                    cpStart = index - 2
                } else {
                    codePoint = lastChar.code
                    cpStart = index - 1
                }

                if (codePoint < MAX_UNICODE_CODE_POINT) {
                    val nextCodePoint = if (codePoint in 0xD7FF..0xDFFF) 0xE000 else codePoint + 1
                    return buildString(cpStart + 2) {
                        append(prefix, 0, cpStart)
                        if (nextCodePoint <= 0xFFFF) {
                            append(nextCodePoint.toChar())
                        } else {
                            val offset = nextCodePoint - 0x10000
                            append((0xD800 + (offset ushr 10)).toChar())
                            append((0xDC00 + (offset and 0x3FF)).toChar())
                        }
                    }
                }
                index = cpStart
            }
            return null
        }
    }
}
