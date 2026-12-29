package top.xihale.bangumi.mini.shared.test.fixtures

import androidx.datastore.preferences.core.Preferences
import top.xihale.bangumi.mini.shared.data.repository.CacheRepository

/**
 * 基于内存 Map 的 [CacheRepository] 测试替身，供单元测试复用。
 */
open class InMemoryCacheRepository : CacheRepository {
    private val store = mutableMapOf<Preferences.Key<*>, Any>()

    @Suppress("UNCHECKED_CAST")
    override fun <T : Any> readSync(key: Preferences.Key<T>): T? = store[key] as? T

    @Suppress("UNCHECKED_CAST")
    override fun <T : Any> readSync(key: Preferences.Key<T>, default: T): T =
        (store[key] as? T) ?: default

    override suspend fun <T : Any> read(key: Preferences.Key<T>): T? = readSync(key)

    override suspend fun <T : Any> write(key: Preferences.Key<T>, value: T): Result<Unit> {
        store[key] = value
        return Result.success(Unit)
    }

    override fun <T : Any> writeAsync(key: Preferences.Key<T>, value: T) {
        store[key] = value
    }

    override suspend fun <T : Any> remove(key: Preferences.Key<T>): Result<Unit> {
        store.remove(key)
        return Result.success(Unit)
    }

    override suspend fun clear(): Result<Unit> {
        store.clear()
        return Result.success(Unit)
    }
}
