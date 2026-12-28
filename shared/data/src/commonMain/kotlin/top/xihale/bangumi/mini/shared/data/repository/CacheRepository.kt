@file:Suppress("UNCHECKED_CAST")

package top.xihale.bangumi.mini.shared.data.repository

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import top.xihale.bangumi.mini.shared.core.utils.defaultJson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer
import kotlin.concurrent.Volatile
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/**
 * [CacheRepository]
 *
 * @since 2025/5/11
 */
interface CacheRepository {
    /**
     * 缓存首次从磁盘预加载完成的状态流
     */
    val isPreloaded: StateFlow<Boolean>
        get() = DefaultPreloadedFlow

    fun <T : Any> readSync(key: Preferences.Key<T>): T?
    fun <T : Any> readSync(key: Preferences.Key<T>, default: T): T
    suspend fun <T : Any> read(key: Preferences.Key<T>): T?
    suspend fun <T : Any> write(key: Preferences.Key<T>, value: T): Result<Unit>

    /**
     * 异步写入缓存，避免阻塞调用线程
     *
     * @param key 缓存键
     * @param value 要写入的值
     */
    fun <T : Any> writeAsync(key: Preferences.Key<T>, value: T) {
        // 默认空实现以兼容测试或简化实现，实际由 [CacheRepositoryImpl] 覆写
    }

    /**
     * 移除指定缓存键
     *
     * @param key 要移除的缓存键
     */
    suspend fun <T : Any> remove(key: Preferences.Key<T>): Result<Unit> = Result.success(Unit)

    /**
     * 清空全部缓存数据
     */
    suspend fun clear(): Result<Unit> = Result.success(Unit)
}

private val DefaultPreloadedFlow: StateFlow<Boolean> = MutableStateFlow(true)

fun CacheRepository.string(key: String, default: String = ""): ReadWriteProperty<Any, String> {
    return PreferenceDelegate(this, key, default)
}

fun CacheRepository.int(key: String, default: Int = 0): ReadWriteProperty<Any, Int> {
    return PreferenceDelegate(this, key, default)
}

fun CacheRepository.long(key: String, default: Long = 0): ReadWriteProperty<Any, Long> {
    return PreferenceDelegate(this, key, default)
}

fun CacheRepository.float(key: String, default: Float = 0f): ReadWriteProperty<Any, Float> {
    return PreferenceDelegate(this, key, default)
}

fun CacheRepository.boolean(key: String, default: Boolean = false): ReadWriteProperty<Any, Boolean> {
    return PreferenceDelegate(this, key, default)
}

fun CacheRepository.stringSet(
    key: String,
    default: Set<String> = emptySet(),
): ReadWriteProperty<Any, Set<String>> {
    return PreferenceDelegate(this, key, default)
}

inline fun <reified T : Any> CacheRepository.serializable(
    key: String,
    default: T,
): ReadWriteProperty<Any, T> {
    val serializer = defaultJson.serializersModule.serializer<T>()
    return PreferenceDelegate(this, key, default, serializer = serializer, json = defaultJson)
}

class PreferenceDelegate<T : Any>(
    private val prefs: CacheRepository,
    private val key: String,
    private val default: T,
    private val serializer: KSerializer<T>? = null,
    private val json: Json = defaultJson,
) : ReadWriteProperty<Any, T> {

    private class CachedDecode<T>(
        val raw: String,
        val value: T,
    )

    @Volatile
    private var cachedDecode: CachedDecode<T>? = null

    override fun getValue(thisRef: Any, property: KProperty<*>): T {
        return when (default) {
            is String -> prefs.readSync(stringPreferencesKey(key), default) as T
            is Int -> prefs.readSync(intPreferencesKey(key), default) as T
            is Long -> prefs.readSync(longPreferencesKey(key), default) as T
            is Float -> prefs.readSync(floatPreferencesKey(key), default) as T
            is Boolean -> prefs.readSync(booleanPreferencesKey(key), default) as T
            is Set<*> -> prefs.readSync(stringSetPreferencesKey(key), default as Set<String>) as T
            else -> {
                val string = prefs.readSync(stringPreferencesKey(key), "")
                if (string.isNotBlank()) {
                    val cached = cachedDecode
                    if (cached != null && string == cached.raw) {
                        return cached.value
                    }
                    try {
                        json.decodeFromString(requireNotNull(serializer), string).also {
                            cachedDecode = CachedDecode(raw = string, value = it)
                        }
                    } catch (_: Exception) {
                        default
                    }
                } else {
                    default
                }
            }
        }
    }

    override fun setValue(thisRef: Any, property: KProperty<*>, value: T) {
        when (value) {
            is String -> prefs.writeAsync(stringPreferencesKey(key), value)
            is Int -> prefs.writeAsync(intPreferencesKey(key), value)
            is Long -> prefs.writeAsync(longPreferencesKey(key), value)
            is Float -> prefs.writeAsync(floatPreferencesKey(key), value)
            is Boolean -> prefs.writeAsync(booleanPreferencesKey(key), value)
            is Set<*> -> prefs.writeAsync(stringSetPreferencesKey(key), value as Set<String>)
            else -> {
                val jsonString = json.encodeToString(requireNotNull(serializer), value)
                cachedDecode = CachedDecode(raw = jsonString, value = value)
                prefs.writeAsync(stringPreferencesKey(key), jsonString)
            }
        }
    }
}
