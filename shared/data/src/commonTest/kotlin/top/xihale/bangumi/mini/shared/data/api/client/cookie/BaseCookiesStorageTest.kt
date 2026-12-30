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

    @Test
    fun addCookiesBatchesNewWritesSkipsUnchangedAndWritesOnlyChangedKeys() = runBlocking {
        val now = 1_700_000_000_000L
        val storage = ControllableCookiesStorage(initialTimeMillis = now)
        val url = Url("https://bgm.tv/subject/1")

        // 预热空快照，验证热缓存下的批量写入与增量跳过行为
        assertTrue(storage.get(url).isEmpty())
        assertEquals(0, storage.transactionCalls.value)

        val initialBatch = listOf(
            Cookie(name = "cf_clearance", value = "cf-1", domain = "bgm.tv", path = "/"),
            Cookie(name = "chii_auth", value = "auth-1", domain = "bgm.tv", path = "/"),
            Cookie(name = "chii_sid", value = "sid-1", domain = "bgm.tv", path = "/"),
            Cookie(name = "chii_theme", value = "dark", domain = "bgm.tv", path = "/"),
            Cookie(name = "chii_sec_id", value = "sec-1", domain = "bgm.tv", path = "/"),
        )

        // 1. 首次同步 K 条新 Cookie 仅开启 1 次事务
        storage.addCookies(url, initialBatch)
        assertEquals(1, storage.transactionCalls.value)
        assertEquals(initialBatch.size, storage.deleteCalls.value)
        assertEquals(initialBatch.size, storage.insertCalls.value)
        assertEquals(
            initialBatch.associate { it.name to it.value },
            storage.get(url).associate { it.name to it.value },
        )

        // 2. 重复同步未变更的 Cookie 应完全跳过事务
        storage.addCookies(url, initialBatch)
        assertEquals(1, storage.transactionCalls.value)
        assertEquals(initialBatch.size, storage.deleteCalls.value)
        assertEquals(initialBatch.size, storage.insertCalls.value)

        // 3. 部分变更时仅写入变更与新增的 Key，且仍在 1 次事务内完成
        val partialUpdate = listOf(
            Cookie(name = "cf_clearance", value = "cf-1", domain = "bgm.tv", path = "/"),
            Cookie(name = "chii_auth", value = "auth-2", domain = "bgm.tv", path = "/"),
            Cookie(name = "chii_sid", value = "sid-1", domain = "bgm.tv", path = "/"),
            Cookie(name = "chii_theme", value = "dark", domain = "bgm.tv", path = "/"),
            Cookie(name = "chii_sec_id", value = "sec-1", domain = "bgm.tv", path = "/"),
            Cookie(name = "extra_cookie", value = "extra-1", domain = "bgm.tv", path = "/"),
        )
        storage.addCookies(url, partialUpdate)
        assertEquals(2, storage.transactionCalls.value)
        assertEquals(initialBatch.size + 2, storage.deleteCalls.value)
        assertEquals(initialBatch.size + 2, storage.insertCalls.value)
        assertEquals(
            partialUpdate.associate { it.name to it.value },
            storage.get(url).associate { it.name to it.value },
        )
    }

    @Test
    fun addCookiesDeduplicatesKeysAndFiltersBlankNames() = runBlocking {
        val now = 1_700_000_000_000L
        val storage = ControllableCookiesStorage(initialTimeMillis = now)
        val url = Url("https://bgm.tv/")
        assertTrue(storage.get(url).isEmpty())

        // 仅包含空白名称时应直接返回且不开启事务
        storage.addCookies(
            url,
            listOf(
                Cookie(name = "", value = "v1", domain = "bgm.tv", path = "/"),
                Cookie(name = "   ", value = "v2", domain = "bgm.tv", path = "/"),
            ),
        )
        assertEquals(0, storage.transactionCalls.value)
        assertEquals(0, storage.deleteCalls.value)
        assertEquals(0, storage.insertCalls.value)

        // 同批次重复 Key 仅保留最后一条，并过滤空白名称
        storage.addCookies(
            url,
            listOf(
                Cookie(name = "", value = "ignored", domain = "bgm.tv", path = "/"),
                Cookie(name = "cf_clearance", value = "first", domain = "bgm.tv", path = "/"),
                Cookie(name = "chii_sid", value = "sid-1", domain = "bgm.tv", path = "/"),
                Cookie(name = "cf_clearance", value = "second", domain = "bgm.tv", path = "/"),
                Cookie(name = "cf_clearance", value = "final", domain = "bgm.tv", path = "/"),
            ),
        )
        assertEquals(1, storage.transactionCalls.value)
        assertEquals(2, storage.deleteCalls.value)
        assertEquals(2, storage.insertCalls.value)
        assertEquals(
            mapOf("cf_clearance" to "final", "chii_sid" to "sid-1"),
            storage.get(url).associate { it.name to it.value },
        )
    }

    @Test
    fun addCookiesHandlesBlankTargetDomainsInWarmCache() = runBlocking {
        val now = 1_700_000_000_000L
        val storage = ControllableCookiesStorage(
            initialTimeMillis = now,
            preserveBlankDomain = true,
        )
        val url = Url("https://bgm.tv/")
        assertTrue(storage.get(url).isEmpty())

        // 缓存中不存在该空白域名条目时应跳过写入与事务
        storage.addCookies(
            url,
            listOf(Cookie(name = "orphan", value = "v1", domain = "", path = "/")),
        )
        assertEquals(0, storage.transactionCalls.value)
        assertEquals(0, storage.deleteCalls.value)
        assertEquals(0, storage.insertCalls.value)

        // 若缓存中已存在空白域名条目，则应执行删除并从缓存移除，但不重新插入
        val seededStorage = ControllableCookiesStorage(
            initialTimeMillis = now,
            preserveBlankDomain = true,
        ).apply {
            seed(Cookie(name = "stale_blank", value = "old", domain = "", path = "/"))
        }
        assertEquals(0, seededStorage.get(url).size)
        assertEquals(1, seededStorage.selectCalls.value)

        seededStorage.addCookies(
            url,
            listOf(Cookie(name = "stale_blank", value = "new", domain = "", path = "/")),
        )
        assertEquals(1, seededStorage.transactionCalls.value)
        assertEquals(1, seededStorage.deleteCalls.value)
        assertEquals(0, seededStorage.insertCalls.value)
        assertTrue(seededStorage.storedRowsSnapshot().isEmpty())

        // 再次提交相同空白域名条目时缓存已无该记录，应跳过事务
        seededStorage.addCookies(
            url,
            listOf(Cookie(name = "stale_blank", value = "new", domain = "", path = "/")),
        )
        assertEquals(1, seededStorage.transactionCalls.value)
    }

    @Test
    fun addCookiesColdStartWritesWithoutLoadingCacheAndKeepsCacheNull() = runBlocking {
        val now = 1_700_000_000_000L
        val storage = ControllableCookiesStorage(initialTimeMillis = now)
        val url = Url("https://bgm.tv/home")

        // 冷启动（cachedCookies 为 null）直接批量写入，不触发 storedCookieJsons
        storage.addCookies(
            url,
            listOf(
                Cookie(name = "cf_clearance", value = "cold-cf", domain = "bgm.tv", path = "/"),
                Cookie(name = "chii_auth", value = "cold-auth", domain = "bgm.tv", path = "/"),
                Cookie(name = "cf_clearance", value = "cold-cf-latest", domain = "bgm.tv", path = "/"),
            ),
        )
        assertEquals(0, storage.selectCalls.value)
        assertEquals(1, storage.transactionCalls.value)
        assertEquals(2, storage.deleteCalls.value)
        assertEquals(2, storage.insertCalls.value)

        // 缓存仍保持为 null，因此首次 get 仍会触发 1 次冷启动加载并读到已持久化的数据
        val loaded = storage.get(url)
        assertEquals(1, storage.selectCalls.value)
        assertEquals(
            mapOf("cf_clearance" to "cold-cf-latest", "chii_auth" to "cold-auth"),
            loaded.associate { it.name to it.value },
        )
    }

    @Test
    fun addCookiesAlwaysPersistsMaxAgeCookiesToRefreshExpirationTimestamp() = runBlocking {
        val t0 = 1_700_000_000_000L
        val storage = ControllableCookiesStorage(initialTimeMillis = t0)
        val url = Url("https://bgm.tv/")
        assertTrue(storage.get(url).isEmpty())

        val maxAgeCookie = Cookie(
            name = "session_cookie",
            value = "same-value",
            domain = "bgm.tv",
            path = "/",
            maxAge = 60,
        )
        storage.addCookies(url, listOf(maxAgeCookie))
        assertEquals(1, storage.transactionCalls.value)
        assertEquals(t0 + 60_000L, storage.storedRowsSnapshot().single().expires)

        // 推进时钟后再次写入字段完全相同的 maxAge Cookie，必须重新持久化以刷新相对过期时间
        val t1 = t0 + 15_000L
        storage.nowMillis.value = t1
        storage.addCookies(url, listOf(maxAgeCookie))
        assertEquals(2, storage.transactionCalls.value)
        assertEquals(2, storage.insertCalls.value)
        assertEquals(t1 + 60_000L, storage.storedRowsSnapshot().single().expires)
    }

    @Test
    fun batchedAddCookiesReducesTransactionsAndLatencyComparedToSequentialAddCookie() = runBlocking {
        val now = 1_700_000_000_000L
        val url = Url("https://bgm.tv/subject/1")
        val batchSize = 10
        val simulatedTransactionDelay = 15.milliseconds
        val cookies = (1..batchSize).map { index ->
            Cookie(
                name = if (index == 1) "cf_clearance" else "cookie_$index",
                value = "value_$index",
                domain = "bgm.tv",
                path = "/",
            )
        }

        // Before：模拟逐条 addCookie 循环（每条独立事务）
        val sequentialStorage = ControllableCookiesStorage(initialTimeMillis = now).apply {
            onTransaction = { runBlocking { delay(simulatedTransactionDelay) } }
        }
        assertTrue(sequentialStorage.get(url).isEmpty())
        val sequentialMark = TimeSource.Monotonic.markNow()
        cookies.forEach { cookie -> sequentialStorage.addCookie(url, cookie) }
        val sequentialElapsed = sequentialMark.elapsedNow()

        // After：批量 addCookies（首次 1 次事务，未变更重同步 0 次事务）
        val batchedStorage = ControllableCookiesStorage(initialTimeMillis = now).apply {
            onTransaction = { runBlocking { delay(simulatedTransactionDelay) } }
        }
        assertTrue(batchedStorage.get(url).isEmpty())
        val initialBatchMark = TimeSource.Monotonic.markNow()
        batchedStorage.addCookies(url, cookies)
        val initialBatchElapsed = initialBatchMark.elapsedNow()

        val unchangedSyncMark = TimeSource.Monotonic.markNow()
        batchedStorage.addCookies(url, cookies)
        val unchangedSyncElapsed = unchangedSyncMark.elapsedNow()

        println(
            "=== BaseCookiesStorage Batch Benchmark ($batchSize cookies, simulated tx=${simulatedTransactionDelay}) ===\n" +
                "sequential addCookie: tx=${sequentialStorage.transactionCalls.value}, elapsed=$sequentialElapsed\n" +
                "batched addCookies (initial): tx=${batchedStorage.transactionCalls.value}, elapsed=$initialBatchElapsed\n" +
                "batched addCookies (unchanged): tx=${batchedStorage.transactionCalls.value - 1}, elapsed=$unchangedSyncElapsed",
        )

        assertEquals(batchSize, sequentialStorage.transactionCalls.value)
        assertEquals(1, batchedStorage.transactionCalls.value)
        assertEquals(
            sequentialStorage.get(url).associate { it.name to it.value },
            batchedStorage.get(url).associate { it.name to it.value },
        )
        assertTrue(
            initialBatchElapsed < sequentialElapsed,
            "Expected batched sync ($initialBatchElapsed) to be faster than sequential ($sequentialElapsed)",
        )
        assertTrue(
            unchangedSyncElapsed < simulatedTransactionDelay,
            "Expected unchanged re-sync ($unchangedSyncElapsed) to skip IO transaction ($simulatedTransactionDelay)",
        )
    }

    /**
     * 可控时钟与 IO 阻塞钩子的 [BaseCookiesStorage] 测试替身，用于验证无锁快照与并发边界。
     *
     * @param initialTimeMillis 初始模拟时间戳（毫秒）。
     * @param preserveBlankDomain 是否在规范化时保留空白域名以便覆盖空白域名边界。
     */
    private class ControllableCookiesStorage(
        initialTimeMillis: Long,
        private val preserveBlankDomain: Boolean = false,
    ) : BaseCookiesStorage() {
        val nowMillis = atomic(initialTimeMillis)
        val selectCalls = atomic(0)
        val pruneCalls = atomic(0)
        val transactionCalls = atomic(0)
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

        fun storedRowsSnapshot(): List<InMemoryCookiesStorage.Row> = storedRows.toList()

        override fun currentTimeMillis(): Long = nowMillis.value

        override fun normalizeCookie(requestUrl: Url, cookie: Cookie): Cookie {
            if (preserveBlankDomain && cookie.domain?.isBlank() == true) {
                return cookie.copy(path = cookie.path ?: "/")
            }
            return super.normalizeCookie(requestUrl, cookie)
        }

        override fun storedCookieJsons(): List<String?> {
            selectCalls.incrementAndGet()
            onSelect?.invoke()
            return storedRows.map { it.json }
        }

        override fun inTransaction(block: () -> Unit) {
            transactionCalls.incrementAndGet()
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
