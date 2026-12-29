package top.xihale.bangumi.mini.shared.data.repository.impl

import top.xihale.bangumi.mini.shared.core.utils.debugLog
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.repository.DatabaseRepository
import top.xihale.bangumi.mini.shared.libnative.System
import top.xihale.bangumi.mini.shared.native.AppDatabase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlin.time.Clock

/**
 * [DatabaseRepositoryImpl]
 *
 * 所有 SQLDelight 读写与事务均切换至 [ioDispatcher] 执行，避免阻塞主线程。
 *
 * @param json JSON 序列化器
 * @param ioDispatcher 数据库 I/O 调度器，默认取 [Dispatchers.IO]
 * @param databaseProvider 数据库实例提供者，默认取 [System.database]
 * @param logError 错误日志输出函数，默认使用 [debugLog]
 * @author why
 * @since 2025/1/15
 */
class DatabaseRepositoryImpl(
    val json: Json,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val databaseProvider: () -> AppDatabase = { System.database },
    private val logError: (String) -> Unit = { message -> debugLog { message } },
) : DatabaseRepository {
    private val database get() = databaseProvider()

    override suspend fun fetchCurrentUser(): ComposeUser = withContext(ioDispatcher) {
        ComposeUser.from(
            runCatching {
                database.appUserInfoQueries
                    .selectCurrentUser()
                    .executeAsOneOrNull()
            }.getOrNull()
        )
    }

    override suspend fun sendSaveUser(composeUser: ComposeUser) {
        withContext(ioDispatcher) {
            database.appUserInfoQueries.transaction {
                when {
                    // 清空当前用户
                    composeUser == ComposeUser.Empty -> database.appUserInfoQueries.deleteCurrentUser()
                    // 存在则更新
                    database.appUserInfoQueries.checkIdExists(composeUser.id).executeAsOne() -> database.appUserInfoQueries.updateUser(
                        id = composeUser.id,
                        avatar = composeUser.avatar.displayMediumImage,
                        username = composeUser.username,
                        nickname = composeUser.nickname,
                        sign = composeUser.sign,
                        roomPic = composeUser.roomPic,
                        summary = composeUser.bio,
                        formHash = composeUser.formHash,
                        updateAt = composeUser.updateAt,
                        online = composeUser.online,
                        userGroup = composeUser.group
                    )
                    // 不存在则插入
                    else -> database.appUserInfoQueries.insertUser(
                        id = composeUser.id,
                        avatar = composeUser.avatar.displayMediumImage,
                        username = composeUser.username,
                        nickname = composeUser.nickname,
                        sign = composeUser.sign,
                        roomPic = composeUser.roomPic,
                        summary = composeUser.bio,
                        formHash = composeUser.formHash,
                        updateAt = composeUser.updateAt,
                        online = composeUser.online,
                        userGroup = composeUser.group
                    )
                }
            }
        }
    }

    override suspend fun getString(key: String, default: String): String = withContext(ioDispatcher) {
        getStringInternal(key, default)
    }

    override suspend fun getBoolean(key: String, default: Boolean): Boolean {
        return getString(key, default.toString()).toBooleanStrictOrNull() ?: default
    }

    override suspend fun getLong(key: String, default: Long): Long {
        return getString(key, default.toString()).toLongOrNull() ?: default
    }

    override suspend fun getShort(key: String, default: Short): Short {
        return getString(key, default.toString()).toShortOrNull() ?: default
    }

    override suspend fun getInt(key: String, default: Int): Int {
        return getString(key, default.toString()).toIntOrNull() ?: default
    }

    override suspend fun getFloat(key: String, default: Float): Float {
        return getString(key, default.toString()).toFloatOrNull() ?: default
    }

    override suspend fun <T> put(key: String, data: T, serializable: KSerializer<T>) {
        withContext(ioDispatcher) {
            putInternal(key, json.encodeToString(serializable, data))
        }
    }

    override suspend fun clearSubjectPreviewMappings() {
        withContext(ioDispatcher) {
            database.appSerializableQueries.deleteSubjectPreviewMappings()
        }
    }

    override suspend fun deleteExpiredSerializable(expireBeforeMs: Long) {
        withContext(ioDispatcher) {
            runCatching {
                database.appSerializableQueries.deleteExpired(expireBeforeMs)
            }.onFailure { error ->
                logError("DatabaseRepository deleteExpiredSerializable failed: $error")
            }
        }
    }

    override suspend fun put(key: String, value: String) {
        withContext(ioDispatcher) {
            putInternal(key, value)
        }
    }

    override suspend fun put(key: String, value: Boolean) {
        put(key, value.toString())
    }

    override suspend fun put(key: String, value: Long) {
        put(key, value.toString())
    }

    override suspend fun put(key: String, value: Short) {
        put(key, value.toString())
    }

    override suspend fun put(key: String, value: Int) {
        put(key, value.toString())
    }

    override suspend fun put(key: String, value: Float) {
        put(key, value.toString())
    }

    override suspend fun <T> get(key: String, default: T, deserializable: KSerializer<T>): T =
        withContext(ioDispatcher) {
            val value = getStringInternal(key, "")
            if (value.isBlank()) return@withContext default
            runCatching {
                json.decodeFromString(deserializable, value)
            }.onFailure { error ->
                logError("DatabaseRepository decode failed for $key, removing corrupted row: $error")
                runCatching { database.appSerializableQueries.deleteByKey(key) }
            }.getOrDefault(default)
        }

    override suspend fun querySearchHistory(): List<String> = withContext(ioDispatcher) {
        database.appSearchHistoryQueries.queryAllHistory().executeAsList()
            .map { it.keyword }
            .filter { it.isNotBlank() }
    }

    override suspend fun saveSearchHistory(keyword: String, timestamp: Long) {
        withContext(ioDispatcher) {
            database.appSearchHistoryQueries.transaction {
                database.appSearchHistoryQueries.deleteHistory(keyword)
                database.appSearchHistoryQueries.saveHistory(
                    keyword = keyword,
                    timestamp = timestamp,
                )
            }
        }
    }

    override suspend fun deleteSearchHistory(keyword: String) {
        withContext(ioDispatcher) {
            database.appSearchHistoryQueries.deleteHistory(keyword)
        }
    }

    override suspend fun clearSearchHistory() {
        withContext(ioDispatcher) {
            database.appSearchHistoryQueries.clearHistory()
        }
    }

    private fun getStringInternal(key: String, default: String): String {
        val serializable = runCatching {
            database.appSerializableQueries.selectByKey(key).executeAsOneOrNull()
        }.onFailure { error ->
            logError("DatabaseRepository getString failed for $key: $error")
        }.getOrNull() ?: return default
        return serializable.value_
    }

    private fun putInternal(key: String, value: String) {
        database.appSerializableQueries.insertOrReplace(
            key = key,
            value_ = value,
            createdAt = Clock.System.now().toEpochMilliseconds()
        )
    }
}