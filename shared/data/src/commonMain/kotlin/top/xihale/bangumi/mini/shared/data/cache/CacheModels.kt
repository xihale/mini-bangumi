package top.xihale.bangumi.mini.shared.data.cache

import androidx.compose.runtime.Immutable
import top.xihale.bangumi.mini.shared.core.types.cache.CacheDefaults
import top.xihale.bangumi.mini.shared.core.types.cache.CacheLayer
import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CachePolicy
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope

/**
 * 缓存条目元数据。
 *
 * 用于描述一条缓存记录的归属、体积、生命周期、结构版本及标签索引信息。
 *
 * @param key 缓存唯一键。
 * @param namespace 缓存所属业务命名空间，取值见 [CacheNamespace]。
 * @param scope 缓存作用域，取值见 [CacheScope]。
 * @param fileName 磁盘缓存文件名（不含目录路径）。
 * @param sizeBytes 原始负载字节数。
 * @param createdAt 创建时间戳（毫秒）。
 * @param staleAt 进入陈旧状态的时间戳（毫秒），用于 SWR 策略判断是否需要后台刷新。
 * @param expiresAt 硬过期时间戳（毫秒），超过后视为失效。
 * @param lastAccessAt 最近访问时间戳（毫秒），用于 LRU 淘汰。
 * @param schemaVersion 序列化结构版本号，不匹配时自动剔除并重新获取。
 * @param tags 归一化后的标签字符串，格式为 `|tag1|tag2|`，无标签时为空字符串。
 */
@Immutable
data class CacheEntryMeta(
    val key: String,
    @param:CacheNamespace val namespace: String = CacheNamespace.DEFAULT,
    @param:CacheScope val scope: Int = CacheScope.GLOBAL,
    val fileName: String = "",
    val sizeBytes: Long = 0L,
    val createdAt: Long = 0L,
    val staleAt: Long = 0L,
    val expiresAt: Long = 0L,
    val lastAccessAt: Long = 0L,
    val schemaVersion: Int = CacheDefaults.DEFAULT_SCHEMA_VERSION,
    val tags: String = "",
) {
    /**
     * 判断当前条目在指定时间点是否已硬过期。
     *
     * @param now 当前时间戳（毫秒）。
     * @return 当 [expiresAt] 大于 0 且当前时间已达到或超过 [expiresAt] 时返回 `true`。
     */
    fun isExpired(now: Long): Boolean = expiresAt > 0L && now >= expiresAt

    /**
     * 判断当前条目在指定时间点是否已进入陈旧状态。
     *
     * @param now 当前时间戳（毫秒）。
     * @return 当 [staleAt] 大于 0 且当前时间已达到或超过 [staleAt] 时返回 `true`。
     */
    fun isStale(now: Long): Boolean = staleAt > 0L && now >= staleAt
}

/**
 * 单次缓存读写的策略配置。
 *
 * @param policy 缓存读取策略，取值见 [CachePolicy]。
 * @param scope 缓存作用域，取值见 [CacheScope]。
 * @param namespace 缓存业务命名空间，取值见 [CacheNamespace]。
 * @param ttlMs 硬过期时长（毫秒），默认取 [CacheDefaults.DEFAULT_TTL_MS]。
 * @param staleTtlMs 新鲜时长（毫秒），超过该时长但未超过 [ttlMs] 时视为陈旧数据，默认取 [CacheDefaults.DEFAULT_STALE_TTL_MS]。
 * @param schemaVersion 当前期望的序列化结构版本号，默认取 [CacheDefaults.DEFAULT_SCHEMA_VERSION]。
 * @param tags 关联的业务标签集合，用于按标签批量失效。
 * @param writeL1 是否写入 L1 内存缓存。
 * @param writeL2 是否写入 L2 磁盘缓存。
 */
@Immutable
data class CacheOptions(
    @param:CachePolicy val policy: Int = CachePolicy.CACHE_FIRST,
    @param:CacheScope val scope: Int = CacheScope.GLOBAL,
    @param:CacheNamespace val namespace: String = CacheNamespace.DEFAULT,
    val ttlMs: Long = CacheDefaults.DEFAULT_TTL_MS,
    val staleTtlMs: Long = CacheDefaults.DEFAULT_STALE_TTL_MS,
    val schemaVersion: Int = CacheDefaults.DEFAULT_SCHEMA_VERSION,
    val tags: Set<String> = emptySet(),
    val writeL1: Boolean = true,
    val writeL2: Boolean = true,
)

/**
 * 缓存读取或回源获取的统一结果包装。
 *
 * @param T 数据类型。
 * @param data 实际业务数据。
 * @param layer 本次结果命中的缓存层级，取值见 [CacheLayer]。
 * @param isStale 本次结果是否为陈旧数据（例如 SWR 命中陈旧缓存或网络失败降级）。
 * @param createdAt 数据创建时间戳（毫秒）。
 * @param staleAt 数据进入陈旧状态的时间戳（毫秒）。
 * @param expiresAt 数据硬过期时间戳（毫秒）。
 * @param schemaVersion 数据对应的序列化结构版本号。
 */
@Immutable
data class CacheResult<T>(
    val data: T,
    @param:CacheLayer val layer: Int,
    val isStale: Boolean = false,
    val createdAt: Long = 0L,
    val staleAt: Long = 0L,
    val expiresAt: Long = 0L,
    val schemaVersion: Int = CacheDefaults.DEFAULT_SCHEMA_VERSION,
)

/**
 * 多级缓存运行统计快照。
 *
 * @param l1Hits L1 内存命中次数。
 * @param l1Misses L1 内存未命中次数。
 * @param l2Hits L2 磁盘命中次数。
 * @param l2Misses L2 磁盘未命中次数。
 * @param networkFetches 回源网络获取次数。
 * @param swrRefreshes 触发 SWR 后台刷新次数。
 * @param evictions L1 与 L2 因容量或过期产生的淘汰计数。
 * @param corruptRemovals 因结构版本不匹配或反序列化失败自动清理的损坏条目数。
 * @param l1Entries 当前 L1 条目数。
 * @param l1Bytes 当前 L1 估算占用字节数。
 * @param l2Entries 当前 L2 条目数。
 * @param l2Bytes 当前 L2 磁盘占用字节数。
 */
@Immutable
data class CacheStats(
    val l1Hits: Long = 0L,
    val l1Misses: Long = 0L,
    val l2Hits: Long = 0L,
    val l2Misses: Long = 0L,
    val networkFetches: Long = 0L,
    val swrRefreshes: Long = 0L,
    val evictions: Long = 0L,
    val corruptRemovals: Long = 0L,
    val l1Entries: Int = 0,
    val l1Bytes: Long = 0L,
    val l2Entries: Int = 0,
    val l2Bytes: Long = 0L,
)

/**
 * 单个业务命名空间的磁盘缓存统计摘要。
 *
 * @param namespace 业务命名空间标识，取值见 [CacheNamespace]。
 * @param entries 该命名空间下当前有效的磁盘条目数。
 * @param sizeBytes 该命名空间下当前有效的磁盘占用字节数。
 */
@Immutable
data class CacheNamespaceSummary(
    @param:CacheNamespace val namespace: String,
    val entries: Int = 0,
    val sizeBytes: Long = 0L,
)

/**
 * 缓存运行统计与按命名空间分布的只读详情快照。
 *
 * @param stats L1/L2 运行统计快照。
 * @param namespaces 按占用体积降序排列的各命名空间缓存摘要列表。
 */
@Immutable
data class CacheDetails(
    val stats: CacheStats = CacheStats(),
    val namespaces: List<CacheNamespaceSummary> = emptyList(),
)

/**
 * 仅读缓存策略未命中时抛出的异常。
 *
 * @param key 未命中的缓存键。
 */
class CacheMissException(val key: String) : NoSuchElementException("Cache miss for key: $key")

/**
 * 缓存键与标签归一化工具。
 */
object CacheKey {
    private const val KEY_SEPARATOR = ":"
    private const val TAG_DELIMITER = "|"

    /**
     * 基于命名空间和业务标识构建统一格式的缓存键。
     *
     * @param namespace 业务命名空间，取值见 [CacheNamespace]。
     * @param id 业务标识段（可传多个，自动以冒号拼接并过滤空值）。
     * @return 归一化后的缓存键字符串。
     */
    fun build(@CacheNamespace namespace: String, vararg id: Any?): String {
        val parts = id.mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotEmpty) }
        return if (parts.isEmpty()) {
            namespace
        } else {
            buildString {
                append(namespace)
                for (part in parts) {
                    append(KEY_SEPARATOR)
                    append(part)
                }
            }
        }
    }

    /**
     * 将标签集合归一化为 `|tag1|tag2|` 形式，便于前缀/子串精确匹配。
     *
     * @param tags 原始标签集合。
     * @return 归一化后的标签字符串；若无有效标签则返回空字符串。
     */
    fun normalizeTags(tags: Set<String>): String {
        if (tags.isEmpty()) return ""
        val cleaned = tags.asSequence()
            .map { it.trim().replace(TAG_DELIMITER, "") }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()
            .toList()
        if (cleaned.isEmpty()) return ""
        return cleaned.joinToString(
            separator = TAG_DELIMITER,
            prefix = TAG_DELIMITER,
            postfix = TAG_DELIMITER,
        )
    }

    /**
     * 判断归一化标签字符串中是否包含指定标签。
     *
     * @param normalizedTags 归一化后的标签字符串。
     * @param tag 待查询的目标标签。
     * @return 包含该标签时返回 `true`。
     */
    fun hasTag(normalizedTags: String, tag: String): Boolean {
        val clean = tag.trim().replace(TAG_DELIMITER, "")
        if (clean.isEmpty() || normalizedTags.isEmpty()) return false
        return normalizedTags.contains("$TAG_DELIMITER$clean$TAG_DELIMITER")
    }
}
