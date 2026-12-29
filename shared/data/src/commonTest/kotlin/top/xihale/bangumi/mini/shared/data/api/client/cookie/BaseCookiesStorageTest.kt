package top.xihale.bangumi.mini.shared.data.api.client.cookie

import io.ktor.http.Cookie
import io.ktor.http.Url
import io.ktor.util.date.GMTDate
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import top.xihale.bangumi.mini.shared.core.utils.defaultJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock

/**
 * [BaseCookiesStorage] 内存快照缓存与失效策略单元测试。
 */
class BaseCookiesStorageTest {

    @Test
    fun cachesCookiesInMemoryAndAvoidsRepeatedDbReadsAndPrunes() = runBlocking {
        val storage = FakeCookiesStorage().apply {
            seed(
                Cookie(
                    name = "chii_auth",
                    value = "token-1",
                    domain = "bgm.tv",
                    path = "/",
                    expires = GMTDate(Clock.System.now().toEpochMilliseconds() + 600_000L),
                )
            )
        }
        val url = Url("https://bgm.tv/subject/1")

        val first = storage.get(url)
        val second = storage.get(url)
        val third = storage.get(url)

        assertEquals(listOf("chii_auth"), first.map { it.name })
        assertEquals(first, second)
        assertEquals(second, third)
        assertEquals(1, storage.selectCalls)
        assertEquals(1, storage.pruneCalls)
    }

    @Test
    fun updatesCacheOnAddRemoveAndClear() = runBlocking {
        val storage = FakeCookiesStorage()
        val bgmUrl = Url("https://bgm.tv/home")
        val otherUrl = Url("https://example.com/")

        storage.addCookie(
            bgmUrl,
            Cookie(
                name = "sid",
                value = "abc",
                domain = "bgm.tv",
                path = "/",
                expires = GMTDate(Clock.System.now().toEpochMilliseconds() + 600_000L),
            ),
        )
        storage.addCookie(
            otherUrl,
            Cookie(
                name = "other",
                value = "xyz",
                domain = "example.com",
                path = "/",
                expires = GMTDate(Clock.System.now().toEpochMilliseconds() + 600_000L),
            ),
        )

        assertEquals(listOf("sid"), storage.get(bgmUrl).map { it.name })
        assertEquals(listOf("other"), storage.get(otherUrl).map { it.name })

        storage.removeCookies(bgmUrl)
        assertTrue(storage.get(bgmUrl).isEmpty())
        assertEquals(listOf("other"), storage.get(otherUrl).map { it.name })

        storage.removeAll()
        assertTrue(storage.get(otherUrl).isEmpty())
        assertEquals(0, storage.rows.size)
    }

    private class FakeCookiesStorage : BaseCookiesStorage() {
        val rows = mutableListOf<Row>()
        var selectCalls = 0
        var pruneCalls = 0

        fun seed(cookie: Cookie) {
            rows += Row(
                name = cookie.name,
                domain = cookie.domain.orEmpty(),
                path = cookie.path,
                expires = cookie.expires?.timestamp,
                json = defaultJson.encodeToString(cookie),
            )
        }

        override fun storedCookieJsons(): List<String?> {
            selectCalls += 1
            return rows.map { it.json }
        }

        override fun inTransaction(block: () -> Unit) {
            block()
        }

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
            rows.removeAll { it.expires != null && it.expires <= timestamp }
        }

        override fun clearCookies() {
            rows.clear()
        }

        data class Row(
            val name: String,
            val domain: String,
            val path: String?,
            val expires: Long?,
            val json: String,
        )
    }
}
