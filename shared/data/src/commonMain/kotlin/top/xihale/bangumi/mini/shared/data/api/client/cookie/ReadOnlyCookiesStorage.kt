package top.xihale.bangumi.mini.shared.data.api.client.cookie

import io.ktor.client.plugins.cookies.CookiesStorage
import io.ktor.http.Cookie
import io.ktor.http.Url

/**
 * 只读 [CookiesStorage] 适配器。
 *
 * 将 [get] 委托给底层存储（例如共享的 [BaseCookiesStorage] 内存快照），
 * 同时将 [addCookie] 与 [close] 视为无操作，避免图片客户端响应中的 `Set-Cookie`
 * 触发 `bgm.db` 写入或影响共享底层存储生命周期。
 *
 * @param delegate 提供只读 Cookie 快照的底层 [CookiesStorage]。
 */
class ReadOnlyCookiesStorage(
    private val delegate: CookiesStorage,
) : CookiesStorage {
    override suspend fun get(requestUrl: Url): List<Cookie> = delegate.get(requestUrl)

    override suspend fun addCookie(requestUrl: Url, cookie: Cookie) = Unit

    override fun close() = Unit
}
