package top.xihale.bangumi.mini.shared.test.fixtures

import kotlinx.serialization.KSerializer
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.repository.DatabaseRepository

/**
 * 基于内存实现的 [DatabaseRepository] 测试替身，支持可变当前用户、基础键值存储与搜索历史记录统计。
 *
 * @param currentUser 初始当前用户。
 * @param initialHistories 初始搜索历史列表。
 */
open class InMemoryDatabaseRepository(
    var currentUser: ComposeUser = ComposeUser.Empty,
    initialHistories: List<String> = emptyList(),
) : DatabaseRepository {
    private val strings = mutableMapOf<String, String>()
    private val booleans = mutableMapOf<String, Boolean>()
    private val longs = mutableMapOf<String, Long>()
    private val shorts = mutableMapOf<String, Short>()
    private val ints = mutableMapOf<String, Int>()
    private val floats = mutableMapOf<String, Float>()
    private val histories = initialHistories.toMutableList()

    var queryCount: Int = 0
        private set

    var clearCount: Int = 0
        private set

    val savedKeywords = mutableListOf<String>()

    val deletedKeywords = mutableListOf<String>()

    override suspend fun fetchCurrentUser(): ComposeUser = currentUser

    override suspend fun sendSaveUser(composeUser: ComposeUser) {
        currentUser = composeUser
    }

    override suspend fun getString(key: String, default: String): String = strings[key] ?: default

    override suspend fun getBoolean(key: String, default: Boolean): Boolean = booleans[key] ?: default

    override suspend fun getLong(key: String, default: Long): Long = longs[key] ?: default

    override suspend fun getShort(key: String, default: Short): Short = shorts[key] ?: default

    override suspend fun getInt(key: String, default: Int): Int = ints[key] ?: default

    override suspend fun getFloat(key: String, default: Float): Float = floats[key] ?: default

    override suspend fun <T> get(key: String, default: T, deserializable: KSerializer<T>): T = default

    override suspend fun put(key: String, value: String) {
        strings[key] = value
    }

    override suspend fun put(key: String, value: Boolean) {
        booleans[key] = value
    }

    override suspend fun put(key: String, value: Long) {
        longs[key] = value
    }

    override suspend fun put(key: String, value: Short) {
        shorts[key] = value
    }

    override suspend fun put(key: String, value: Int) {
        ints[key] = value
    }

    override suspend fun put(key: String, value: Float) {
        floats[key] = value
    }

    override suspend fun <T> put(key: String, data: T, serializable: KSerializer<T>) = Unit

    override suspend fun clearSubjectPreviewMappings() = Unit

    override suspend fun deleteExpiredSerializable(expireBeforeMs: Long) = Unit

    override suspend fun querySearchHistory(): List<String> {
        queryCount++
        return histories.toList()
    }

    override suspend fun saveSearchHistory(keyword: String, timestamp: Long) {
        savedKeywords += keyword
        histories.remove(keyword)
        histories.add(0, keyword)
    }

    override suspend fun deleteSearchHistory(keyword: String) {
        deletedKeywords += keyword
        histories.remove(keyword)
    }

    override suspend fun clearSearchHistory() {
        clearCount++
        histories.clear()
    }
}
