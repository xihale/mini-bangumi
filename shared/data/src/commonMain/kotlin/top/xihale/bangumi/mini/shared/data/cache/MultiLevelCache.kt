@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)

package top.xihale.bangumi.mini.shared.data.cache

import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.core.utils.defaultJson
import top.xihale.bangumi.mini.shared.core.utils.defaultProtoBuf
import kotlinx.serialization.decodeFromByteArray
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToByteArray
import kotlinx.serialization.encodeToString

/**
 * 多级缓存统一门面接口。
 *
 * 编排 L1 内存缓存、L2 磁盘缓存与 Single-Flight 请求去重，支持 5 种缓存策略、
 * 后台 SWR 刷新、损坏数据自动清理及按命名空间/作用域/标签/前缀批量失效。
 */
interface MultiLevelCache {
    /**
     * 仅从 L1 内存缓存同步读取数据，不触发磁盘 IO 或线程切换。
     *
     * @param key 缓存键。
     * @param options 缓存选项。
     * @return 未过期且 schema 匹配时返回 [CacheResult]，否则返回 `null`。
     */
    fun getMemoryEntry(
        key: String,
        options: CacheOptions = CacheOptions(),
    ): CacheResult<Any>? = null

    /**
     * 仅从缓存（L1 -> L2）读取数据，不触发网络回源。
     *
     * @param T 业务数据类型。
     * @param key 缓存键。
     * @param options 缓存选项。
     * @param deserializer 字节数组反序列化函数。
     * @return 命中且反序列化成功时返回 [CacheResult]，否则返回 `null`。
     */
    suspend fun <T : Any> get(
        key: String,
        options: CacheOptions = CacheOptions(),
        deserializer: (ByteArray) -> T,
    ): CacheResult<T>?

    /**
     * 将数据写入缓存（按 [CacheOptions.writeL1] 与 [CacheOptions.writeL2] 决定写入层级）。
     *
     * @param T 业务数据类型。
     * @param key 缓存键。
     * @param value 待写入的业务数据。
     * @param options 缓存选项。
     * @param serializer 对象序列化为字节数组的函数。
     */
    suspend fun <T : Any> put(
        key: String,
        value: T,
        options: CacheOptions = CacheOptions(),
        serializer: (T) -> ByteArray,
    )

    /**
     * 按 [CacheOptions.policy] 执行读取或回源获取。
     *
     * @param T 业务数据类型。
     * @param key 缓存键。
     * @param options 缓存选项。
     * @param serializer 对象序列化为字节数组的函数。
     * @param deserializer 字节数组反序列化函数。
     * @param fetcher 未命中或需要刷新时执行的回源加载函数。
     * @return 包含数据与命中层级信息的 [CacheResult]。
     */
    suspend fun <T : Any> getOrFetch(
        key: String,
        options: CacheOptions = CacheOptions(),
        serializer: (T) -> ByteArray,
        deserializer: (ByteArray) -> T,
        fetcher: suspend () -> T,
    ): CacheResult<T>

    /**
     * 移除指定键在 L1 与 L2 中的缓存条目。
     *
     * @param key 缓存键。
     */
    suspend fun remove(key: String)

    /**
     * 使所有匹配指定键前缀的缓存条目失效。
     *
     * @param prefix 缓存键前缀。
     */
    suspend fun invalidatePrefix(prefix: String)

    /**
     * 使指定命名空间下的所有缓存条目失效。
     *
     * @param namespace 业务命名空间，取值见 [CacheNamespace]。
     */
    suspend fun invalidateNamespace(@CacheNamespace namespace: String)

    /**
     * 使指定作用域下的所有缓存条目失效。
     *
     * @param scope 缓存作用域，取值见 [CacheScope]。
     */
    suspend fun invalidateScope(@CacheScope scope: Int)

    /**
     * 使包含指定标签的所有缓存条目失效。
     *
     * @param tag 目标业务标签。
     */
    suspend fun invalidateTag(tag: String)

    /**
     * 清理 L1 与 L2 中所有已过期的条目。
     *
     * @return 被清理的条目总数。
     */
    suspend fun pruneExpired(): Int

    /**
     * 清空 L1 与 L2 全部缓存数据。
     *
     * @return 释放的磁盘字节数。
     */
    suspend fun clearAll(): Long

    /**
     * 获取当前缓存运行统计快照。
     *
     * @return 统计数据 [CacheStats]。
     */
    suspend fun stats(): CacheStats

    /**
     * 获取缓存运行统计与按命名空间汇总的只读详情。
     *
     * @return 缓存详情快照 [CacheDetails]。
     */
    suspend fun details(): CacheDetails = CacheDetails(stats = stats(), namespaces = emptyList())

    /**
     * 获取当前 L2 磁盘缓存占用的总字节数。
     *
     * @return 总字节数。
     */
    suspend fun diskSizeBytes(): Long
}

/**
 * 同步尝试从 L1 内存缓存读取指定类型对象，用于在 ViewModel 首帧初始化阶段零延迟回填。
 *
 * @param T 业务数据类型。
 * @param key 缓存键。
 * @param options 缓存选项。
 * @return 命中且类型匹配时返回 [CacheResult]，否则返回 `null`。
 */
inline fun <reified T : Any> MultiLevelCache.peekMemory(
    key: String,
    options: CacheOptions = CacheOptions(),
): CacheResult<T>? {
    val result = getMemoryEntry(key = key, options = options) ?: return null
    val value = result.data as? T ?: return null
    return CacheResult(
        data = value,
        layer = result.layer,
        isStale = result.isStale,
        createdAt = result.createdAt,
        staleAt = result.staleAt,
        expiresAt = result.expiresAt,
        schemaVersion = result.schemaVersion,
    )
}

/**
 * 使用 [defaultProtoBuf] 从多级缓存读取 ProtoBuf 序列化对象。
 *
 * @param T 可序列化数据类型。
 * @param key 缓存键。
 * @param options 缓存选项。
 * @return 命中结果，未命中返回 `null`。
 */
suspend inline fun <reified T : Any> MultiLevelCache.getProto(
    key: String,
    options: CacheOptions = CacheOptions(),
): CacheResult<T>? = get(
    key = key,
    options = options,
    deserializer = { bytes -> defaultProtoBuf.decodeFromByteArray<T>(bytes) },
)

/**
 * 使用 [defaultProtoBuf] 将对象序列化后写入多级缓存。
 *
 * @param T 可序列化数据类型。
 * @param key 缓存键。
 * @param value 待写入的业务对象。
 * @param options 缓存选项。
 */
suspend inline fun <reified T : Any> MultiLevelCache.putProto(
    key: String,
    value: T,
    options: CacheOptions = CacheOptions(),
) = put(
    key = key,
    value = value,
    options = options,
    serializer = { item -> defaultProtoBuf.encodeToByteArray(item) },
)

/**
 * 使用 [defaultProtoBuf] 按策略从多级缓存读取或回源获取对象。
 *
 * @param T 可序列化数据类型。
 * @param key 缓存键。
 * @param options 缓存选项。
 * @param fetcher 回源加载函数。
 * @return 包含数据与命中层级的 [CacheResult]。
 */
suspend inline fun <reified T : Any> MultiLevelCache.getOrFetchProto(
    key: String,
    options: CacheOptions = CacheOptions(),
    noinline fetcher: suspend () -> T,
): CacheResult<T> = getOrFetch(
    key = key,
    options = options,
    serializer = { item -> defaultProtoBuf.encodeToByteArray(item) },
    deserializer = { bytes -> defaultProtoBuf.decodeFromByteArray<T>(bytes) },
    fetcher = fetcher,
)

/**
 * 使用 [defaultJson] 从多级缓存读取 JSON 序列化对象。
 *
 * @param T 可序列化数据类型。
 * @param key 缓存键。
 * @param options 缓存选项。
 * @return 命中结果，未命中返回 `null`。
 */
suspend inline fun <reified T : Any> MultiLevelCache.getJson(
    key: String,
    options: CacheOptions = CacheOptions(),
): CacheResult<T>? = get(
    key = key,
    options = options,
    deserializer = { bytes -> defaultJson.decodeFromString<T>(bytes.decodeToString()) },
)

/**
 * 使用 [defaultJson] 将对象序列化后写入多级缓存。
 *
 * @param T 可序列化数据类型。
 * @param key 缓存键。
 * @param value 待写入的业务对象。
 * @param options 缓存选项。
 */
suspend inline fun <reified T : Any> MultiLevelCache.putJson(
    key: String,
    value: T,
    options: CacheOptions = CacheOptions(),
) = put(
    key = key,
    value = value,
    options = options,
    serializer = { item -> defaultJson.encodeToString(item).encodeToByteArray() },
)

/**
 * 使用 [defaultJson] 按策略从多级缓存读取或回源获取对象。
 *
 * @param T 可序列化数据类型。
 * @param key 缓存键。
 * @param options 缓存选项。
 * @param fetcher 回源加载函数。
 * @return 包含数据与命中层级的 [CacheResult]。
 */
suspend inline fun <reified T : Any> MultiLevelCache.getOrFetchJson(
    key: String,
    options: CacheOptions = CacheOptions(),
    noinline fetcher: suspend () -> T,
): CacheResult<T> = getOrFetch(
    key = key,
    options = options,
    serializer = { item -> defaultJson.encodeToString(item).encodeToByteArray() },
    deserializer = { bytes -> defaultJson.decodeFromString<T>(bytes.decodeToString()) },
    fetcher = fetcher,
)
