package top.xihale.bangumi.mini.shared.data.repository

import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.libnative.System
import kotlinx.serialization.KSerializer

/**
 * [DatabaseRepository]
 *
 * @author why
 * @since 2025/1/15
 */
interface DatabaseRepository {
    suspend fun fetchCurrentUser(): ComposeUser
    suspend fun sendSaveUser(composeUser: ComposeUser)

    /**
     * 取出
     */
    suspend fun getString(key: String, default: String = ""): String
    suspend fun getBoolean(key: String, default: Boolean = false): Boolean
    suspend fun getLong(key: String, default: Long = 0): Long
    suspend fun getShort(key: String, default: Short = 0): Short
    suspend fun getInt(key: String, default: Int = 0): Int
    suspend fun getFloat(key: String, default: Float = 0f): Float
    suspend fun <T> get(key: String, default: T, deserializable: KSerializer<T>): T

    /**
     * 存入
     */
    suspend fun put(key: String, value: String)
    suspend fun put(key: String, value: Boolean)
    suspend fun put(key: String, value: Long)
    suspend fun put(key: String, value: Short)
    suspend fun put(key: String, value: Int)
    suspend fun put(key: String, value: Float)
    suspend fun <T> put(key: String, data: T, serializable: KSerializer<T>)

    /**
     * 清理 BGM 条目与豆瓣条目的预览关联缓存。
     */
    suspend fun clearSubjectPreviewMappings()

    /**
     * 删除早于指定时间戳的序列化缓存记录。
     *
     * @param expireBeforeMs 过期截止时间戳（Unix 毫秒）
     */
    suspend fun deleteExpiredSerializable(expireBeforeMs: Long)

    /**
     * 查询所有非空搜索历史关键词（按搜索时间倒序）。
     */
    suspend fun querySearchHistory(): List<String>

    /**
     * 保存搜索历史关键词，若已存在则先删除旧记录再插入新记录以保证唯一性。
     *
     * @param keyword 搜索关键词
     * @param timestamp 搜索时间戳（Unix 毫秒）
     */
    suspend fun saveSearchHistory(keyword: String, timestamp: Long = System.currentTimeMillis())

    /**
     * 删除指定关键词的搜索历史记录。
     *
     * @param keyword 待删除的搜索关键词
     */
    suspend fun deleteSearchHistory(keyword: String)

    /**
     * 清空所有搜索历史记录。
     */
    suspend fun clearSearchHistory()
}