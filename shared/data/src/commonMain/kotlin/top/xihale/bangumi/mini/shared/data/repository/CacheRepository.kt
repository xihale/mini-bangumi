@file:Suppress("UNCHECKED_CAST")
@file:OptIn(ExperimentalSerializationApi::class)

package top.xihale.bangumi.mini.shared.data.repository

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.lifecycle.viewModelScope
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModelWithUiState
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.utils.debugLog
import top.xihale.bangumi.mini.shared.core.utils.defaultJson
import top.xihale.bangumi.mini.shared.core.utils.defaultProtoBuf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.decodeFromByteArray
import kotlinx.serialization.encodeToByteArray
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

/**
 * 将 ViewModel 状态写入 DataStore 字节缓存。
 *
 * @param T 页面状态数据类型。
 * @param cacheRepository 旧版 DataStore 缓存仓库。
 * @param cacheKey Preferences 字节数组键。
 * @param saveCondition 状态写入条件。
 */
@Deprecated(
    message = "请改用 top.xihale.bangumi.mini.shared.data.cache.writeMultiLevelCache，避免大体积状态写入 DataStore",
)
inline fun <reified T : Any> BaseViewModelWithUiState<T, *, *, *>.writeViewModelCache(
    cacheRepository: CacheRepository,
    cacheKey: Preferences.Key<ByteArray>,
    crossinline saveCondition: (T) -> Boolean = { true },
) = intent {
    viewModelScope.launch {
        if (state.status == PageStatus.Idle && saveCondition(state.data)) {
            cacheRepository.write(cacheKey, defaultProtoBuf.encodeToByteArray(state.data))
        }
    }
}

/**
 * 从 DataStore 字节缓存同步读取 ViewModel 状态。
 *
 * @param T 页面状态数据类型。
 * @param cacheRepository 旧版 DataStore 缓存仓库。
 * @param cacheKey Preferences 字节数组键。
 * @param loadWhenEmpty 未命中时是否将初始状态设为 [PageStatus.Loading]。
 * @param enable 是否启用缓存读取。
 * @param transform 命中缓存后的状态转换函数。
 * @return 初始页面状态 [UiState]。
 */
@Deprecated(
    message = "请改用 top.xihale.bangumi.mini.shared.data.cache.loadMultiLevelCacheIntoState 或 readMultiLevelCache",
)
inline fun <reified T : Any> BaseViewModelWithUiState<T, *, *, *>.readViewModelCache(
    cacheRepository: CacheRepository,
    cacheKey: Preferences.Key<ByteArray>,
    loadWhenEmpty: Boolean = false,
    enable: Boolean = true,
    transform: (T) -> T = { it },
): UiState<T> {
    val cacheState = if (enable) cacheRepository.readProtoCache<T>(cacheKey)?.let(transform) else null
    return cacheState?.let(::UiState) ?: UiState(
        data = createInitialState(),
        status = if (loadWhenEmpty) PageStatus.Loading else PageStatus.Idle,
    )
}

@PublishedApi
internal inline fun <reified T : Any> CacheRepository.readProtoCache(
    cacheKey: Preferences.Key<ByteArray>,
): T? = runCatching {
    readSync(cacheKey)?.let { defaultProtoBuf.decodeFromByteArray<T>(it) }
}.onFailure {
    debugLog { it }
}.getOrNull()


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
