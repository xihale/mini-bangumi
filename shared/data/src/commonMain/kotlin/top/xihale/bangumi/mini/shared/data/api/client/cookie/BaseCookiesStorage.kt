package top.xihale.bangumi.mini.shared.data.api.client.cookie

import top.xihale.bangumi.mini.shared.core.utils.defaultJson
import top.xihale.bangumi.mini.shared.core.utils.printTrace
import io.ktor.client.plugins.cookies.CookiesStorage
import io.ktor.client.plugins.cookies.fillDefaults
import io.ktor.client.plugins.cookies.matches
import io.ktor.http.Cookie
import io.ktor.http.Url
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.time.Clock

/**
 * 基于持久化表的 CookieStorage 公共实现。
 *
 * 使用内存快照缓存已解码 Cookie，仅在首次加载、写入或周期性清理时访问 SQLite（统一在 IO 线程执行），
 * 避免每个 HTTP/图片请求都触发同步 SQLite 读写与 JSON 反序列化。
 * 子类仅负责适配各自的表查询；Cookie 的解析、过期清理、匹配与写入规则统一在这里维护。
 */
abstract class BaseCookiesStorage : CookiesStorage {
    private val mutex = Mutex()
    private var cachedCookies: List<Cookie>? = null
    private var lastPruneMillis: Long = 0L

    override suspend fun get(requestUrl: Url): List<Cookie> {
        val now = Clock.System.now().toEpochMilliseconds()
        return mutex.withLock {
            val snapshot = ensureLoadedLocked(now)
            val active = if (now - lastPruneMillis >= EXPIRED_PRUNE_INTERVAL_MS) {
                lastPruneMillis = now
                withContext(Dispatchers.IO) { deleteExpiredCookies(now) }
                snapshot.filterNot { it.isExpired(now) }.also { cachedCookies = it }
            } else {
                snapshot.filterNot { it.isExpired(now) }
            }
            active.filter { it.matches(requestUrl) }
        }
    }

    override suspend fun addCookie(requestUrl: Url, cookie: Cookie) {
        if (cookie.name.isBlank()) return
        val normalizedCookie = normalizeCookie(requestUrl, cookie)
        val now = Clock.System.now().toEpochMilliseconds()
        val targetDomain = normalizedCookie.domain.orEmpty()

        mutex.withLock {
            val encoded = if (targetDomain.isNotBlank()) defaultJson.encodeToString(normalizedCookie) else null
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
            val current = cachedCookies
            if (current != null) {
                val updated = current.filterNot {
                    it.name == normalizedCookie.name &&
                        it.domain.orEmpty() == targetDomain &&
                        it.path == normalizedCookie.path
                }
                cachedCookies = if (encoded != null) updated + normalizedCookie else updated
            }
        }
    }

    override fun close() = Unit

    suspend fun removeAll() = mutex.withLock {
        withContext(Dispatchers.IO) { clearCookies() }
        cachedCookies = emptyList()
    }

    /**
     * 清理指定站点及其父域名匹配的 Cookie。
     */
    suspend fun removeCookies(requestUrl: Url) {
        val now = Clock.System.now().toEpochMilliseconds()
        mutex.withLock {
            val snapshot = ensureLoadedLocked(now)
            val toRemove = snapshot.filter { it.matches(requestUrl) }
            if (toRemove.isNotEmpty()) {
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
                cachedCookies = snapshot.filterNot { it in removeSet }
            }
        }
    }

    private suspend fun ensureLoadedLocked(now: Long): List<Cookie> {
        cachedCookies?.let { return it }
        val loaded = withContext(Dispatchers.IO) {
            deleteExpiredCookies(now)
            storedCookieJsons().mapNotNull(::decodeCookie)
        }
        lastPruneMillis = now
        cachedCookies = loaded
        return loaded
    }

    private fun Cookie.isExpired(now: Long): Boolean {
        val expireAt = expires?.timestamp ?: return false
        return expireAt <= now
    }

    private companion object {
        const val EXPIRED_PRUNE_INTERVAL_MS = 60_000L
    }

    /**
     * 为不同用途的 CookieStorage 提供必要的默认属性补全策略。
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
