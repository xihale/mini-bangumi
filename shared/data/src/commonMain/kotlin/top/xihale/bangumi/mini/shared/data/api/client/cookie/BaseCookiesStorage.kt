package top.xihale.bangumi.mini.shared.data.api.client.cookie

import top.xihale.bangumi.mini.shared.core.utils.defaultJson
import top.xihale.bangumi.mini.shared.core.utils.printTrace
import io.ktor.client.plugins.cookies.CookiesStorage
import io.ktor.client.plugins.cookies.fillDefaults
import io.ktor.client.plugins.cookies.matches
import io.ktor.http.Cookie
import io.ktor.http.Url
import kotlinx.atomicfu.atomic
import kotlinx.atomicfu.update
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.time.Clock

/**
 * 基于持久化表的 CookieStorage 公共实现。
 *
 * 使用无锁原子引用维护不可变内存快照：热路径 [get] 直接读取快照并在内存中完成过期过滤与域名匹配，
 * 不获取任何互斥锁；冷启动加载通过独立的 [loadMutex] 协调，确保并发首次读取仅执行一次 SQLite 查询；
 * 写入与清理通过独立的 [writeMutex] 串行化，并在事务完成后原子发布新快照；60 秒过期清理在
 * [Dispatchers.IO] 后台协程异步执行，避免阻塞并发 HTTP 与图片请求。
 * 子类仅负责适配各自的表查询；Cookie 的解析、过期清理、匹配与写入规则统一在这里维护。
 */
abstract class BaseCookiesStorage : CookiesStorage {
    private val loadMutex = Mutex()
    private val writeMutex = Mutex()
    private val cachedCookies = atomic<List<Cookie>?>(null)
    private val lastPruneMillis = atomic(0L)
    private val mutationVersion = atomic(0L)
    private val pruneScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override suspend fun get(requestUrl: Url): List<Cookie> {
        val now = currentTimeMillis()
        val snapshot = cachedCookies.value ?: ensureLoaded(now)
        maybeSchedulePrune(now)
        return snapshot
            .filterNot { it.isExpired(now) }
            .filter { it.matches(requestUrl) }
    }

    override suspend fun addCookie(requestUrl: Url, cookie: Cookie) {
        if (cookie.name.isBlank()) return
        val normalizedCookie = normalizeCookie(requestUrl, cookie)
        val now = currentTimeMillis()
        val targetDomain = normalizedCookie.domain.orEmpty()

        writeMutex.withLock {
            val encoded = if (targetDomain.isNotBlank()) defaultJson.encodeToString(normalizedCookie) else null
            mutationVersion.incrementAndGet()
            try {
                withContext(Dispatchers.IO) {
                    inTransaction {
                        deleteCookie(
                            name = normalizedCookie.name,
                            domain = targetDomain,
                            path = normalizedCookie.path,
                        )
                        if (encoded == null) return@inTransaction
                        insertCookie(
                            name = normalizedCookie.name,
                            domain = targetDomain,
                            path = normalizedCookie.path,
                            expires = normalizedCookie.maxAgeOrExpires(now),
                            cookieJson = encoded,
                        )
                    }
                }
                cachedCookies.update { current ->
                    if (current == null) {
                        null
                    } else {
                        val updated = current.filterNot {
                            it.name == normalizedCookie.name &&
                                it.domain.orEmpty() == targetDomain &&
                                it.path == normalizedCookie.path
                        }
                        if (encoded != null) updated + normalizedCookie else updated
                    }
                }
            } finally {
                mutationVersion.incrementAndGet()
            }
        }
    }

    override fun close() = Unit

    suspend fun removeAll() = writeMutex.withLock {
        mutationVersion.incrementAndGet()
        try {
            withContext(Dispatchers.IO) { clearCookies() }
            lastPruneMillis.value = currentTimeMillis()
            cachedCookies.value = emptyList()
        } finally {
            mutationVersion.incrementAndGet()
        }
    }

    /**
     * 清理指定站点及其父域名匹配的 Cookie。
     *
     * @param requestUrl 需要匹配清理的目标请求地址。
     */
    suspend fun removeCookies(requestUrl: Url) {
        val now = currentTimeMillis()
        writeMutex.withLock {
            val snapshot = cachedCookies.value ?: ensureLoaded(now)
            val toRemove = snapshot.filter { it.matches(requestUrl) }
            if (toRemove.isNotEmpty()) {
                mutationVersion.incrementAndGet()
                try {
                    withContext(Dispatchers.IO) {
                        inTransaction {
                            toRemove.forEach { cookie ->
                                deleteCookie(
                                    name = cookie.name,
                                    domain = cookie.domain.orEmpty(),
                                    path = cookie.path,
                                )
                            }
                        }
                    }
                    val removeSet = toRemove.toSet()
                    cachedCookies.update { current ->
                        current?.filterNot { it in removeSet }
                    }
                } finally {
                    mutationVersion.incrementAndGet()
                }
            }
        }
    }

    private suspend fun ensureLoaded(now: Long): List<Cookie> {
        cachedCookies.value?.let { return it }
        return loadMutex.withLock {
            cachedCookies.value?.let { return@withLock it }
            val versionBefore = mutationVersion.value
            val loaded = withContext(Dispatchers.IO) {
                deleteExpiredCookies(now)
                storedCookieJsons().mapNotNull(::decodeCookie)
            }
            lastPruneMillis.update { previous -> maxOf(previous, now) }
            if (mutationVersion.value == versionBefore) {
                cachedCookies.compareAndSet(null, loaded)
            }
            cachedCookies.value ?: loaded
        }
    }

    private fun maybeSchedulePrune(now: Long) {
        val previousPrune = lastPruneMillis.value
        if (now - previousPrune < EXPIRED_PRUNE_INTERVAL_MS) return
        if (!lastPruneMillis.compareAndSet(previousPrune, now)) return
        pruneScope.launch {
            runCatching {
                writeMutex.withLock {
                    withContext(Dispatchers.IO) { deleteExpiredCookies(now) }
                    cachedCookies.update { current ->
                        current?.filterNot { it.isExpired(now) }
                    }
                }
            }.onFailure { it.printTrace() }
        }
    }

    private fun Cookie.isExpired(now: Long): Boolean {
        val expireAt = expires?.timestamp ?: return false
        return expireAt <= now
    }

    private companion object {
        const val EXPIRED_PRUNE_INTERVAL_MS = 60_000L
    }

    /**
     * 获取当前毫秒级时间戳，供子类在测试中注入可控时钟。
     */
    protected open fun currentTimeMillis(): Long = Clock.System.now().toEpochMilliseconds()

    /**
     * 为不同用途的 CookieStorage 提供必要的默认属性补全策略。
     *
     * @param requestUrl 触发设置 Cookie 的请求地址。
     * @param cookie 原始 Cookie 对象。
     */
    protected open fun normalizeCookie(requestUrl: Url, cookie: Cookie): Cookie =
        cookie.copy(path = cookie.path ?: "/").fillDefaults(requestUrl)

    protected abstract fun storedCookieJsons(): List<String?>

    protected abstract fun inTransaction(block: () -> Unit)

    protected abstract fun deleteCookie(name: String, domain: String, path: String?)

    protected abstract fun insertCookie(
        name: String,
        domain: String,
        path: String?,
        expires: Long?,
        cookieJson: String,
    )

    protected abstract fun deleteExpiredCookies(timestamp: Long)

    protected abstract fun clearCookies()

    private fun decodeCookie(cookieJson: String?): Cookie? = runCatching {
        defaultJson.decodeFromString<Cookie>(cookieJson.orEmpty())
    }.onFailure { it.printTrace() }.getOrNull()

    private fun Cookie.maxAgeOrExpires(createdAt: Long): Long? =
        maxAge?.let { createdAt + it * 1000L } ?: expires?.timestamp
}
