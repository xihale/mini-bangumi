package top.xihale.bangumi.mini.shared.test.fixtures

import io.ktor.http.Cookie
import io.ktor.http.Url
import top.xihale.bangumi.mini.shared.core.utils.defaultJson
import top.xihale.bangumi.mini.shared.data.api.client.cookie.BaseCookiesStorage

/**
 * 空实现的 [BaseCookiesStorage] 测试替身，不持久化任何 Cookie 数据。
 */
open class NoOpCookiesStorage : BaseCookiesStorage() {
    override fun storedCookieJsons(): List<String?> = emptyList()

    override fun inTransaction(block: () -> Unit) = block()

    override fun deleteCookie(name: String, domain: String, path: String?) = Unit

    override fun insertCookie(
        name: String,
        domain: String,
        path: String?,
        expires: Long?,
        cookieJson: String,
    ) = Unit

    override fun deleteExpiredCookies(timestamp: Long) = Unit

    override fun clearCookies() = Unit
}

/**
 * 基于内存行列表的 [BaseCookiesStorage] 测试替身，支持调用次数统计与 `get` 异常注入。
 *
 * @param getFailuresRemaining 调用 [get] 时连续抛出异常的剩余次数。
 * @param getFailureFactory 构造注入异常的工厂函数。
 */
open class InMemoryCookiesStorage(
    private var getFailuresRemaining: Int = 0,
    private val getFailureFactory: () -> Throwable = { IllegalStateException("cookie db unavailable") },
) : BaseCookiesStorage() {
    val rows = mutableListOf<Row>()

    var getCalls: Int = 0
        private set

    var selectCalls: Int = 0
        private set

    var pruneCalls: Int = 0
        private set

    var clearCalls: Int = 0
        private set

    /**
     * 向底层内存行列表预置一条 Cookie 记录。
     *
     * @param cookie 待预置的 Cookie 对象。
     */
    fun seed(cookie: Cookie) {
        rows += Row(
            name = cookie.name,
            domain = cookie.domain.orEmpty(),
            path = cookie.path,
            expires = cookie.expires?.timestamp,
            json = defaultJson.encodeToString(cookie),
        )
    }

    override suspend fun get(requestUrl: Url): List<Cookie> {
        getCalls += 1
        if (getFailuresRemaining > 0) {
            getFailuresRemaining -= 1
            throw getFailureFactory()
        }
        return super.get(requestUrl)
    }

    override fun storedCookieJsons(): List<String?> {
        selectCalls += 1
        return rows.map { it.json }
    }

    override fun inTransaction(block: () -> Unit) = block()

    override fun deleteCookie(name: String, domain: String, path: String?) {
        rows.removeAll { it.name == name && it.domain == domain && it.path == path }
    }

    override fun insertCookie(
        name: String,
        domain: String,
        path: String?,
        expires: Long?,
        cookieJson: String,
    ) {
        rows += Row(name, domain, path, expires, cookieJson)
    }

    override fun deleteExpiredCookies(timestamp: Long) {
        pruneCalls += 1
        rows.removeAll { row -> row.expires != null && row.expires <= timestamp }
    }

    override fun clearCookies() {
        clearCalls += 1
        rows.clear()
    }

    /**
     * 内存 Cookie 行记录。
     *
     * @param name Cookie 名称。
     * @param domain Cookie 所属域名。
     * @param path Cookie 路径。
     * @param expires 过期时间戳（毫秒）。
     * @param json 序列化后的 Cookie JSON。
     */
    data class Row(
        val name: String,
        val domain: String,
        val path: String?,
        val expires: Long?,
        val json: String,
    )
}
