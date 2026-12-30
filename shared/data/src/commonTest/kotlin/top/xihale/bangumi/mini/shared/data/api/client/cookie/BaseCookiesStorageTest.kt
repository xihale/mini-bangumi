package top.xihale.bangumi.mini.shared.data.api.client.cookie

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.cookies.HttpCookies
import io.ktor.client.request.get
import io.ktor.http.Cookie
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import io.ktor.http.headersOf
import io.ktor.util.date.GMTDate
import kotlinx.atomicfu.atomic
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import top.xihale.bangumi.mini.shared.core.utils.defaultJson
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryCookiesStorage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/**
 * [BaseCookiesStorage] 内存快照缓存、无锁并发读取与失效策略单元测试。
 */
class BaseCookiesStorageTest {

    @Test
    fun cachesCookiesInMemoryAndAvoidsRepeatedDbReadsAndPrunes() = runBlocking {
        val storage = InMemoryCookiesStorage().apply {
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
        val storage = InMemoryCookiesStorage()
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

    @Test
    fun coldStartConcurrentGetsExecuteStoredCookieJsonsOnce() = runBlocking {
        val now = 1_700_000_000_000L
        val storage = ControllableCookiesStorage(initialTimeMillis = now).apply {
            seed(
                Cookie(
                    name = "chii_auth",
                    value = "token-cold",
                    domain = "bgm.tv",
                    path = "/",
                    expires = GMTDate(now + 600_000L),
                )
            )
            onSelect = { runBlocking { delay(40.milliseconds) } }
        }
        val url = Url("https://bgm.tv/subject/1")

        val results = (1..10).map {
            async(Dispatchers.Default) { storage.get(url) }
        }.awaitAll()

        results.forEach { cookies ->
            assertEquals(listOf("chii_auth"), cookies.map { it.name })
        }
        assertEquals(1, storage.selectCalls.value)
        assertEquals(1, storage.pruneCalls.value)
    }

    @Test
    fun warmGetDoesNotBlockWhileAddCookieIsInSqliteIo() = runBlocking {
        val now = 1_700_000_000_000L
        val writeEntered = CompletableDeferred<Unit>()
        val releaseWrite = CompletableDeferred<Unit>()
        val storage = ControllableCookiesStorage(initialTimeMillis = now).apply {
            seed(
                Cookie(
                    name = "chii_auth",
                    value = "initial",
                    domain = "bgm.tv",
                    path = "/",
                    expires = GMTDate(now + 600_000L),
                )
            )
        }
        val url = Url("https://bgm.tv/subject/1")
        // 预热内存快照
        assertEquals(listOf("chii_auth"), storage.get(url).map { it.name })

        storage.onTransaction = {
            writeEntered.complete(Unit)
            runBlocking { releaseWrite.await() }
        }

        val addJob = launch(Dispatchers.Default) {
            storage.addCookie(
                url,
                Cookie(
                    name = "cf_clearance",
                    value = "new-cf",
                    domain = "bgm.tv",
                    path = "/",
                    expires = GMTDate(now + 600_000L),
                ),
            )
        }

        withTimeout(2.seconds) { writeEntered.await() }

        // 写入阻塞在 SQLite IO 期间，热读取必须立即返回而不等待写锁
        val duringWrite = withTimeout(500.milliseconds) { storage.get(url) }
        assertEquals(listOf("chii_auth"), duringWrite.map { it.name })
        assertFalse(addJob.isCompleted)

        releaseWrite.complete(Unit)
        withTimeout(2.seconds) { addJob.join() }

        val afterWrite = storage.get(url)
        assertEquals(setOf("chii_auth", "cf_clearance"), afterWrite.map { it.name }.toSet())
    }

    @Test
    fun warmGetDoesNotBlockWhileRemoveCookiesAndRemoveAllAreInSqliteIo() = runBlocking {
        val now = 1_700_000_000_000L
        val storage = ControllableCookiesStorage(initialTimeMillis = now).apply {
            seed(
                Cookie(
                    name = "chii_auth",
                    value = "token-1",
                    domain = "bgm.tv",
                    path = "/",
                    expires = GMTDate(now + 600_000L),
                )
            )
            seed(
                Cookie(
                    name = "other",
                    value = "token-2",
                    domain = "example.com",
                    path = "/",
                    expires = GMTDate(now + 600_000L),
                )
            )
        }
        val bgmUrl = Url("https://bgm.tv/home")
        val otherUrl = Url("https://example.com/")
        assertEquals(listOf("chii_auth"), storage.get(bgmUrl).map { it.name })

        // 验证 removeCookies 阻塞 SQLite IO 时不阻塞热 get
        val removeEntered = CompletableDeferred<Unit>()
        val releaseRemove = CompletableDeferred<Unit>()
        storage.onTransaction = {
            removeEntered.complete(Unit)
            runBlocking { releaseRemove.await() }
        }

        val removeJob = launch(Dispatchers.Default) {
            storage.removeCookies(bgmUrl)
        }
        withTimeout(2.seconds) { removeEntered.await() }

        val duringRemove = withTimeout(500.milliseconds) { storage.get(otherUrl) }
        assertEquals(listOf("other"), duringRemove.map { it.name })
        assertFalse(removeJob.isCompleted)

        releaseRemove.complete(Unit)
        withTimeout(2.seconds) { removeJob.join() }
        assertTrue(storage.get(bgmUrl).isEmpty())

        // 验证 removeAll 阻塞 SQLite IO 时不阻塞热 get
        storage.onTransaction = null
        val clearEntered = CompletableDeferred<Unit>()
        val releaseClear = CompletableDeferred<Unit>()
        storage.onClear = {
            clearEntered.complete(Unit)
            runBlocking { releaseClear.await() }
        }

        val clearJob = launch(Dispatchers.Default) {
            storage.removeAll()
        }
        withTimeout(2.seconds) { clearEntered.await() }

        val duringClear = withTimeout(500.milliseconds) { storage.get(otherUrl) }
        assertEquals(listOf("other"), duringClear.map { it.name })
        assertFalse(clearJob.isCompleted)

        releaseClear.complete(Unit)
        withTimeout(2.seconds) { clearJob.join() }
        assertTrue(storage.get(otherUrl).isEmpty())
    }

    @Test
    fun sixtySecondPruneRunsInBackgroundWithoutBlockingGet() = runBlocking {
        val t0 = 1_700_000_000_000L
        val storage = ControllableCookiesStorage(initialTimeMillis = t0).apply {
            seed(
                Cookie(
                    name = "active_cookie",
                    value = "alive",
                    domain = "bgm.tv",
                    path = "/",
                    expires = GMTDate(t0 + 180_000L),
                )
            )
            seed(
                Cookie(
                    name = "short_lived",
                    value = "expiring",
                    domain = "bgm.tv",
                    path = "/",
                    expires = GMTDate(t0 + 30_000L),
                )
            )
        }
        val url = Url("https://bgm.tv/subject/1")

        // 冷启动加载时两条均未过期
        assertEquals(setOf("active_cookie", "short_lived"), storage.get(url).map { it.name }.toSet())
        assertEquals(1, storage.pruneCalls.value)

        // 推进 60 秒进入清理窗口，并阻塞 deleteExpiredCookies
        storage.nowMillis.value = t0 + 60_000L
        val pruneEntered = CompletableDeferred<Unit>()
        val releasePrune = CompletableDeferred<Unit>()
        val pruneFinished = CompletableDeferred<Unit>()
        storage.onPrune = {
            pruneEntered.complete(Unit)
            runBlocking { releasePrune.await() }
            pruneFinished.complete(Unit)
        }

        // 并发热 get 必须在后台清理完成前立即返回未过期 Cookie
        val concurrentReads = withTimeout(500.milliseconds) {
            (1..5).map {
                async(Dispatchers.Default) { storage.get(url) }
            }.awaitAll()
        }
        concurrentReads.forEach { cookies ->
            assertEquals(listOf("active_cookie"), cookies.map { it.name })
        }

        withTimeout(2.seconds) { pruneEntered.await() }
        assertFalse(pruneFinished.isCompleted)

        releasePrune.complete(Unit)
        withTimeout(2.seconds) { pruneFinished.await() }

        // 同一 60 秒窗口内仅允许一个调用方触发后台 SQLite 清理
        assertEquals(2, storage.pruneCalls.value)
    }

    @Test
    fun writeErrorsPropagateWithoutCorruptingCachedSnapshot() = runBlocking {
        val now = 1_700_000_000_000L
        val storage = ControllableCookiesStorage(initialTimeMillis = now).apply {
            seed(
                Cookie(
                    name = "chii_auth",
                    value = "token-1",
                    domain = "bgm.tv",
                    path = "/",
                    expires = GMTDate(now + 600_000L),
                )
            )
        }
        val url = Url("https://bgm.tv/home")
        assertEquals(listOf("chii_auth"), storage.get(url).map { it.name })

        storage.onTransaction = { throw IllegalStateException("disk full") }
        assertFailsWith<IllegalStateException> {
            storage.addCookie(
                url,
                Cookie(
                    name = "broken",
                    value = "1",
                    domain = "bgm.tv",
                    path = "/",
                    expires = GMTDate(now + 600_000L),
                ),
            )
        }
        assertEquals(listOf("chii_auth"), storage.get(url).map { it.name })

        storage.onClear = { throw IllegalStateException("disk busy") }
        assertFailsWith<IllegalStateException> {
            storage.removeAll()
        }
        assertEquals(listOf("chii_auth"), storage.get(url).map { it.name })
    }

    @Test
    fun readOnlyCookiesStorageDelegatesGetAndIgnoresSetCookieWrites() = runBlocking {
        val now = Clock.System.now().toEpochMilliseconds()
        val backing = ControllableCookiesStorage(initialTimeMillis = now).apply {
            seed(
                Cookie(
                    name = "cf_clearance",
                    value = "cf-token-123",
                    domain = "lain.bgm.tv",
                    path = "/",
                    expires = GMTDate(now + 600_000L),
                )
            )
        }
        val readOnly = ReadOnlyCookiesStorage(backing)
        var capturedCookieHeader: String? = null

        val mockEngine = MockEngine { request ->
            capturedCookieHeader = request.headers[HttpHeaders.Cookie]
            respond(
                content = "image-bytes",
                status = HttpStatusCode.OK,
                headers = headersOf(
                    HttpHeaders.SetCookie,
                    "img_tracker=should_not_persist; Path=/; Domain=lain.bgm.tv",
                ),
            )
        }

        val imageClient = HttpClient(mockEngine) {
            install(HttpCookies) {
                storage = readOnly
            }
        }

        try {
            imageClient.get("https://lain.bgm.tv/pic/cover/c/test.jpg")
        } finally {
            imageClient.close()
        }

        assertEquals("cf_clearance=cf-token-123", capturedCookieHeader)
        assertEquals(0, backing.insertCalls.value)
        assertEquals(0, backing.deleteCalls.value)
        assertEquals(listOf("cf_clearance"), backing.get(Url("https://lain.bgm.tv/pic/cover/c/test.jpg")).map { it.name })
    }

    @Test
    fun concurrentWarmReadsStayFastDuringSlowSimulatedWrite() = runBlocking {
        val now = 1_700_000_000_000L
        val writeEntered = CompletableDeferred<Unit>()
        val storage = ControllableCookiesStorage(initialTimeMillis = now).apply {
            seed(
                Cookie(
                    name = "chii_auth",
                    value = "token-bench",
                    domain = "bgm.tv",
                    path = "/",
                    expires = GMTDate(now + 600_000L),
                )
            )
        }
        val url = Url("https://bgm.tv/subject/1")
        assertEquals(listOf("chii_auth"), storage.get(url).map { it.name })

        storage.onTransaction = {
            writeEntered.complete(Unit)
            runBlocking { delay(250.milliseconds) }
        }

        val slowWrite = launch(Dispatchers.Default) {
            storage.addCookie(
                url,
                Cookie(
                    name = "slow_cookie",
                    value = "v1",
                    domain = "bgm.tv",
                    path = "/",
                    expires = GMTDate(now + 600_000L),
                ),
            )
        }
        withTimeout(2.seconds) { writeEntered.await() }

        val mark = TimeSource.Monotonic.markNow()
        val reads = (1..20).map {
            async(Dispatchers.Default) { storage.get(url) }
        }.awaitAll()
        val elapsed = mark.elapsedNow()

        assertEquals(20, reads.size)
        assertTrue(
            elapsed < 150.milliseconds,
            "Warm concurrent reads took $elapsed while a 250ms SQLite write was in flight",
        )
        slowWrite.join()
    }

    /**
     * 可控时钟与 IO 阻塞钩子的 [BaseCookiesStorage] 测试替身，用于验证无锁快照与并发边界。
     *
     * @param initialTimeMillis 初始模拟时间戳（毫秒）。
     */
    private class ControllableCookiesStorage(
        initialTimeMillis: Long,
    ) : BaseCookiesStorage() {
        val nowMillis = atomic(initialTimeMillis)
        val selectCalls = atomic(0)
        val pruneCalls = atomic(0)
        val insertCalls = atomic(0)
        val deleteCalls = atomic(0)

        private val storedRows = mutableListOf<InMemoryCookiesStorage.Row>()

        @kotlin.concurrent.Volatile
        var onSelect: (() -> Unit)? = null

        @kotlin.concurrent.Volatile
        var onTransaction: (() -> Unit)? = null

        @kotlin.concurrent.Volatile
        var onPrune: (() -> Unit)? = null

        @kotlin.concurrent.Volatile
        var onClear: (() -> Unit)? = null

        fun seed(cookie: Cookie) {
            storedRows += InMemoryCookiesStorage.Row(
                name = cookie.name,
                domain = cookie.domain.orEmpty(),
                path = cookie.path,
                expires = cookie.expires?.timestamp,
                json = defaultJson.encodeToString(cookie),
            )
        }

        override fun currentTimeMillis(): Long = nowMillis.value

        override fun storedCookieJsons(): List<String?> {
            selectCalls.incrementAndGet()
            onSelect?.invoke()
            return storedRows.map { it.json }
        }

        override fun inTransaction(block: () -> Unit) {
            onTransaction?.invoke()
            block()
        }

        override fun deleteCookie(name: String, domain: String, path: String?) {
            deleteCalls.incrementAndGet()
            storedRows.removeAll { it.name == name && it.domain == domain && it.path == path }
        }

        override fun insertCookie(
            name: String,
            domain: String,
            path: String?,
            expires: Long?,
            cookieJson: String,
        ) {
            insertCalls.incrementAndGet()
            storedRows += InMemoryCookiesStorage.Row(name, domain, path, expires, cookieJson)
        }

        override fun deleteExpiredCookies(timestamp: Long) {
            pruneCalls.incrementAndGet()
            onPrune?.invoke()
            storedRows.removeAll { row ->
                val expires = row.expires
                expires != null && expires <= timestamp
            }
        }

        override fun clearCookies() {
            onClear?.invoke()
            storedRows.clear()
        }
    }
}
