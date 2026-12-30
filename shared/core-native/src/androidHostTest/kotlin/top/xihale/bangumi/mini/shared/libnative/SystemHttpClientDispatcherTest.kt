package top.xihale.bangumi.mini.shared.libnative

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedInputStream
import java.io.Closeable
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.nio.charset.StandardCharsets
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.SynchronousQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.ceil
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue

class SystemHttpClientDispatcherTest {

    @Test
    fun createHttpClient_assignsDistinctDispatchersWithConfiguredLimitsAndSharedDaemonExecutor() = runBlocking {
        LocalTestHttpServer().use { server ->
            val criticalClient = createTestClient(
                poolKey = "unit_limits_critical",
                maxRequests = 32,
                maxRequestsPerHost = 12,
            )
            val backgroundClient = createTestClient(
                poolKey = "unit_limits_background",
                maxRequests = 16,
                maxRequestsPerHost = 4,
            )
            try {
                val criticalOkHttp = materializeOkHttpClient(criticalClient, server.url("/fast"))
                val backgroundOkHttp = materializeOkHttpClient(backgroundClient, server.url("/fast"))

                val criticalDispatcher = criticalOkHttp.dispatcher
                val backgroundDispatcher = backgroundOkHttp.dispatcher

                assertNotSame(criticalDispatcher, backgroundDispatcher)
                assertEquals(32, criticalDispatcher.maxRequests)
                assertEquals(12, criticalDispatcher.maxRequestsPerHost)
                assertEquals(16, backgroundDispatcher.maxRequests)
                assertEquals(4, backgroundDispatcher.maxRequestsPerHost)

                assertSame(criticalDispatcher.executorService, backgroundDispatcher.executorService)

                val executor = unwrapThreadPoolExecutor(criticalDispatcher.executorService)
                assertEquals(0, executor.corePoolSize)
                assertEquals(Int.MAX_VALUE, executor.maximumPoolSize)
                assertEquals(60L, executor.getKeepAliveTime(TimeUnit.SECONDS))
                assertTrue(executor.queue is SynchronousQueue)
                val workerThread = executor.threadFactory.newThread {}
                assertTrue(workerThread.isDaemon, "Shared OkHttp executor must create daemon threads")
            } finally {
                criticalClient.close()
                backgroundClient.close()
            }
        }
    }

    @Test
    fun createHttpClient_sanitizesInvalidConcurrencyLimits() = runBlocking {
        LocalTestHttpServer().use { server ->
            val zeroClient = createTestClient(
                poolKey = "unit_sanitize_zero",
                maxRequests = 0,
                maxRequestsPerHost = 0,
            )
            val negativeClient = createTestClient(
                poolKey = "unit_sanitize_negative",
                maxRequests = -8,
                maxRequestsPerHost = -3,
            )
            val clampedPerHostClient = createTestClient(
                poolKey = "unit_sanitize_clamped",
                maxRequests = 4,
                maxRequestsPerHost = 20,
            )
            try {
                val zeroDispatcher = materializeOkHttpClient(zeroClient, server.url("/fast")).dispatcher
                val negativeDispatcher = materializeOkHttpClient(negativeClient, server.url("/fast")).dispatcher
                val clampedDispatcher = materializeOkHttpClient(clampedPerHostClient, server.url("/fast")).dispatcher

                assertEquals(1, zeroDispatcher.maxRequests)
                assertEquals(1, zeroDispatcher.maxRequestsPerHost)

                assertEquals(1, negativeDispatcher.maxRequests)
                assertEquals(1, negativeDispatcher.maxRequestsPerHost)

                assertEquals(4, clampedDispatcher.maxRequests)
                assertEquals(4, clampedDispatcher.maxRequestsPerHost)
            } finally {
                zeroClient.close()
                negativeClient.close()
                clampedPerHostClient.close()
            }
        }
    }

    @Test
    fun createHttpClient_sharesConnectionPoolByPoolKeyWhileIsolatingDispatchers() = runBlocking {
        LocalTestHttpServer().use { server ->
            val sharedPoolKey = "unit_shared_pool_key"
            val otherPoolKey = "unit_other_pool_key"

            val foregroundClient = createTestClient(
                poolKey = sharedPoolKey,
                maxRequests = 32,
                maxRequestsPerHost = 12,
            )
            val backgroundClient = createTestClient(
                poolKey = sharedPoolKey,
                maxRequests = 16,
                maxRequestsPerHost = 4,
            )
            val imageClient = createTestClient(
                poolKey = otherPoolKey,
                maxRequests = 16,
                maxRequestsPerHost = 4,
            )
            try {
                val foregroundOkHttp = materializeOkHttpClient(foregroundClient, server.url("/fast"))
                val backgroundOkHttp = materializeOkHttpClient(backgroundClient, server.url("/fast"))
                val imageOkHttp = materializeOkHttpClient(imageClient, server.url("/fast"))

                assertSame(foregroundOkHttp.connectionPool, backgroundOkHttp.connectionPool)
                assertNotSame(foregroundOkHttp.dispatcher, backgroundOkHttp.dispatcher)
                assertNotSame(foregroundOkHttp.connectionPool, imageOkHttp.connectionPool)
            } finally {
                foregroundClient.close()
                backgroundClient.close()
                imageClient.close()
            }
        }
    }

    @Test
    fun createHttpClient_backgroundSaturationDoesNotBlockForegroundRequestsToSameHost() = runBlocking {
        val slowStarted = CountDownLatch(4)
        val releaseSlow = CountDownLatch(1)

        LocalTestHttpServer(
            onSlowRequestStart = { slowStarted.countDown() },
            slowReleaseLatch = releaseSlow,
        ).use { server ->
            val sharedPoolKey = "concurrency_shared_pool"
            val backgroundClient = createTestClient(
                poolKey = sharedPoolKey,
                maxRequests = 16,
                maxRequestsPerHost = 4,
            )
            val foregroundClient = createTestClient(
                poolKey = sharedPoolKey,
                maxRequests = 32,
                maxRequestsPerHost = 12,
            )
            try {
                val backgroundJobs = List(6) {
                    async(Dispatchers.IO) {
                        backgroundClient.get(server.url("/slow")).status
                    }
                }

                assertTrue(
                    slowStarted.await(5, TimeUnit.SECONDS),
                    "Expected 4 background requests to reach the server",
                )
                // 等待短时间确认第 5、6 个请求被背景客户端自身单域名上限排队，而不会突破上限
                delay(120)
                assertEquals(
                    4,
                    server.maxConcurrentSlowRequests.get(),
                    "Background client should cap concurrent requests per host at 4",
                )

                // 在后台请求持续占满其配额期间，前台客户端对同一主机发出的请求应立即完成
                val foregroundStatuses = withTimeout(3_000L) {
                    List(8) {
                        async(Dispatchers.IO) {
                            foregroundClient.get(server.url("/fast")).status
                        }
                    }.awaitAll()
                }
                assertTrue(foregroundStatuses.all { it == HttpStatusCode.OK })
                assertEquals(
                    1L,
                    releaseSlow.count,
                    "Foreground requests must finish before slow background requests are released",
                )

                releaseSlow.countDown()
                val backgroundStatuses = withTimeout(5_000L) {
                    backgroundJobs.awaitAll()
                }
                assertTrue(backgroundStatuses.all { it == HttpStatusCode.OK })
            } finally {
                releaseSlow.countDown()
                backgroundClient.close()
                foregroundClient.close()
            }
        }
    }

    @Test
    fun evictIdleConnections_evictsPooledConnectionsCleanlyOnSharedExecutor() = runBlocking {
        LocalTestHttpServer().use { server ->
            val client = createTestClient(
                poolKey = "unit_evict_idle_pool",
                maxRequests = 16,
                maxRequestsPerHost = 4,
            )
            try {
                val okHttp = materializeOkHttpClient(client, server.url("/fast"))
                assertTrue(
                    okHttp.connectionPool.idleConnectionCount() >= 1,
                    "Expected at least one idle keep-alive connection before eviction",
                )

                System.evictIdleConnections()

                val deadlineNanos = java.lang.System.nanoTime() + TimeUnit.SECONDS.toNanos(3)
                while (okHttp.connectionPool.idleConnectionCount() > 0 &&
                    java.lang.System.nanoTime() < deadlineNanos
                ) {
                    delay(20)
                }
                assertEquals(
                    0,
                    okHttp.connectionPool.idleConnectionCount(),
                    "Expected evictIdleConnections to evict all idle connections asynchronously",
                )
            } finally {
                client.close()
            }
        }
    }

    @Test
    fun updateSniHosts_updatesDnsSynchronouslyAndEvictsPoolsOnDispatcherThread() = runBlocking {
        LocalTestHttpServer().use { server ->
            val client = createTestClient(
                poolKey = "unit_update_sni_hosts_pool",
                maxRequests = 16,
                maxRequestsPerHost = 4,
            )
            val callerThread = Thread.currentThread()
            val targetEvictedLatch = CountDownLatch(1)
            val targetEvictionThreadNames = CopyOnWriteArrayList<String>()
            val targetEvictionThreads = CopyOnWriteArrayList<Thread>()
            try {
                val okHttp = materializeOkHttpClient(client, server.url("/fast"))
                assertTrue(
                    okHttp.connectionPool.idleConnectionCount() >= 1,
                    "Expected at least one idle keep-alive connection before updateSniHosts",
                )

                System.connectionPoolEvictor = { pool ->
                    if (pool === okHttp.connectionPool) {
                        targetEvictionThreads.add(Thread.currentThread())
                        targetEvictionThreadNames.add(Thread.currentThread().name)
                    }
                    pool.evictAll()
                    if (pool === okHttp.connectionPool) {
                        targetEvictedLatch.countDown()
                    }
                }

                val updatedHost = "sni-sync-check.example.test"
                val updatedIp = "198.51.100.42"
                System.updateSniHosts(mapOf(updatedHost to listOf(updatedIp)))

                // DNS 映射必须在 updateSniHosts 返回前同步生效
                val dnsField = System::class.java.getDeclaredField("sharedAntiSniDns").apply {
                    isAccessible = true
                }
                val sharedDns = dnsField.get(System) as okhttp3.Dns
                val resolvedIps = sharedDns.lookup(updatedHost).mapNotNull { it.hostAddress }
                assertEquals(
                    listOf(updatedIp),
                    resolvedIps,
                    "Expected sharedAntiSniDns to reflect updated hosts synchronously",
                )

                assertTrue(
                    targetEvictedLatch.await(3, TimeUnit.SECONDS),
                    "Expected updateSniHosts to evict connection pool asynchronously",
                )
                assertTrue(
                    targetEvictionThreads.isNotEmpty(),
                    "Expected target connection pool eviction callback to run",
                )
                assertTrue(
                    targetEvictionThreads.none { it === callerThread },
                    "Expected ConnectionPool.evictAll() to run off the calling thread (${callerThread.name})",
                )
                assertTrue(
                    targetEvictionThreadNames.all { it.startsWith("OkHttp Dispatcher-") },
                    "Expected eviction on OkHttp Dispatcher-* thread, got $targetEvictionThreadNames",
                )
                assertEquals(
                    0,
                    okHttp.connectionPool.idleConnectionCount(),
                    "Expected updateSniHosts to evict all idle connections in the target pool",
                )
            } finally {
                System.connectionPoolEvictor = { it.evictAll() }
                System.updateSniHosts(emptyMap())
                client.close()
            }
        }
    }

    @Test
    fun benchmark_perClientDispatchersReduceForegroundP95UnderBackgroundSaturation() = runBlocking {
        val slowDelayMs = 200L
        val backgroundBurstCount = 12
        val foregroundSampleCount = 24

        LocalTestHttpServer().use { server ->
            // 1. 改造前基线：所有客户端共享同一个 maxRequests=32 / maxRequestsPerHost=12 的 Dispatcher
            val baselineSharedDispatcher = Dispatcher().apply {
                maxRequests = DEFAULT_HTTP_MAX_REQUESTS
                maxRequestsPerHost = DEFAULT_HTTP_MAX_REQUESTS_PER_HOST
            }
            val baselineSharedPool = ConnectionPool(8, 2, TimeUnit.MINUTES)
            val baselineBgClient = OkHttpClient.Builder()
                .connectionPool(baselineSharedPool)
                .dispatcher(baselineSharedDispatcher)
                .build()
            val baselineFgClient = OkHttpClient.Builder()
                .connectionPool(baselineSharedPool)
                .dispatcher(baselineSharedDispatcher)
                .build()

            val beforeLatenciesMs = measureForegroundWaitUnderSaturation(
                backgroundBurstCount = backgroundBurstCount,
                foregroundSampleCount = foregroundSampleCount,
                launchBackground = {
                    executeAsyncOkHttp(baselineBgClient, server.url("/delay?ms=$slowDelayMs"))
                },
                runForeground = {
                    executeAsyncOkHttp(baselineFgClient, server.url("/fast"))
                },
            )
            baselineSharedDispatcher.executorService.shutdown()

            // 2. 改造后实现：通过 System.createHttpClient 为前台与后台客户端分配独立 Dispatcher
            val afterBgClient = createTestClient(
                poolKey = "benchmark_shared_pool",
                maxRequests = 16,
                maxRequestsPerHost = 4,
            )
            val afterFgClient = createTestClient(
                poolKey = "benchmark_shared_pool",
                maxRequests = 32,
                maxRequestsPerHost = 12,
            )
            try {
                // 预热底层引擎初始化，避免将首次类加载耗时计入基准样本
                afterBgClient.get(server.url("/fast")).bodyAsText()
                afterFgClient.get(server.url("/fast")).bodyAsText()

                val afterLatenciesMs = measureForegroundWaitUnderSaturation(
                    backgroundBurstCount = backgroundBurstCount,
                    foregroundSampleCount = foregroundSampleCount,
                    launchBackground = {
                        afterBgClient.get(server.url("/delay?ms=$slowDelayMs")).bodyAsText()
                    },
                    runForeground = {
                        afterFgClient.get(server.url("/fast")).bodyAsText()
                    },
                )

                val beforeP50 = percentile(beforeLatenciesMs, 50)
                val beforeP95 = percentile(beforeLatenciesMs, 95)
                val afterP50 = percentile(afterLatenciesMs, 50)
                val afterP95 = percentile(afterLatenciesMs, 95)

                println(
                    "BENCHMARK foreground wait under background saturation: " +
                        "before(sharedDispatcher) p50=${beforeP50}ms p95=${beforeP95}ms | " +
                        "after(perClientDispatcher) p50=${afterP50}ms p95=${afterP95}ms"
                )

                assertTrue(
                    beforeP95 >= slowDelayMs / 2,
                    "Baseline shared dispatcher should queue foreground requests behind slow background traffic (beforeP95=${beforeP95}ms)",
                )
                assertTrue(
                    afterP95 < beforeP95,
                    "Per-client dispatchers must reduce foreground p95 wait time (beforeP95=${beforeP95}ms, afterP95=${afterP95}ms)",
                )
                assertTrue(
                    afterP95 < slowDelayMs / 2,
                    "Per-client dispatchers should keep foreground p95 well below background request latency (afterP95=${afterP95}ms)",
                )
            } finally {
                afterBgClient.close()
                afterFgClient.close()
            }
        }
    }

    private suspend fun measureForegroundWaitUnderSaturation(
        backgroundBurstCount: Int,
        foregroundSampleCount: Int,
        launchBackground: suspend () -> Unit,
        runForeground: suspend () -> Unit,
    ): List<Long> = kotlinx.coroutines.coroutineScope {
        val bgJobs = List(backgroundBurstCount) {
            async(Dispatchers.IO) { launchBackground() }
        }
        // 等待后台突发请求全部进入调度器队列
        delay(30)
        val fgLatencies = List(foregroundSampleCount) {
            async(Dispatchers.IO) {
                val startNanos = java.lang.System.nanoTime()
                runForeground()
                TimeUnit.NANOSECONDS.toMillis(java.lang.System.nanoTime() - startNanos)
            }
        }.awaitAll()
        bgJobs.awaitAll()
        fgLatencies
    }

    private suspend fun executeAsyncOkHttp(client: OkHttpClient, url: String) {
        val latch = CountDownLatch(1)
        var failure: Throwable? = null
        client.newCall(Request.Builder().url(url).build()).enqueue(object : okhttp3.Callback {
            override fun onFailure(call: okhttp3.Call, e: java.io.IOException) {
                failure = e
                latch.countDown()
            }

            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                response.use { it.body.string() }
                latch.countDown()
            }
        })
        withTimeout(10_000L) {
            kotlinx.coroutines.withContext(Dispatchers.IO) {
                latch.await()
            }
        }
        failure?.let { throw it }
    }

    private fun percentile(samples: List<Long>, p: Int): Long {
        val sorted = samples.sorted()
        val index = (ceil(p / 100.0 * sorted.size).toInt() - 1).coerceIn(0, sorted.lastIndex)
        return sorted[index]
    }

    private fun createTestClient(
        poolKey: String,
        maxRequests: Int,
        maxRequestsPerHost: Int,
    ): HttpClient = System.createHttpClient(
        hosts = emptyMap(),
        tlsFragmentationDomains = emptySet(),
        customResolve = false,
        enableHttpCache = false,
        poolKey = poolKey,
        maxRequests = maxRequests,
        maxRequestsPerHost = maxRequestsPerHost,
        enableDebugEventListener = false,
        enableKeepAlivePing = false,
    ) {}

    private suspend fun materializeOkHttpClient(client: HttpClient, url: String): OkHttpClient {
        val response = client.get(url)
        assertEquals(HttpStatusCode.OK, response.status)
        response.bodyAsText()
        return extractOkHttpClient(client)
    }

    private fun unwrapThreadPoolExecutor(executorService: java.util.concurrent.ExecutorService): ThreadPoolExecutor {
        if (executorService is ThreadPoolExecutor) return executorService
        val delegateField = executorService.javaClass.getDeclaredField("delegate").apply {
            isAccessible = true
        }
        return delegateField.get(executorService) as ThreadPoolExecutor
    }

    private fun extractOkHttpClient(client: HttpClient): OkHttpClient {
        val engine = client.engine
        var currentClass: Class<*>? = engine.javaClass
        while (currentClass != null) {
            for (field in currentClass.declaredFields) {
                field.isAccessible = true
                val value = field.get(engine) ?: continue
                if (value is OkHttpClient) {
                    return value
                }
                if (value is Map<*, *>) {
                    val found = value.values.firstOrNull { it is OkHttpClient } as? OkHttpClient
                    if (found != null) {
                        return found
                    }
                }
            }
            currentClass = currentClass.superclass
        }
        error("Unable to locate OkHttpClient inside Ktor engine ${engine.javaClass.name}")
    }

    private class LocalTestHttpServer(
        private val onSlowRequestStart: () -> Unit = {},
        private val slowReleaseLatch: CountDownLatch = CountDownLatch(0),
    ) : Closeable {
        private val serverSocket = ServerSocket(0, 128, InetAddress.getByName("127.0.0.1"))
        private val activeSockets = CopyOnWriteArrayList<Socket>()
        private val activeSlowRequests = AtomicInteger(0)
        val maxConcurrentSlowRequests = AtomicInteger(0)

        @Volatile
        private var closed = false

        private val acceptThread = Thread({
            while (!closed) {
                val socket = try {
                    serverSocket.accept()
                } catch (_: SocketException) {
                    break
                } catch (_: Throwable) {
                    break
                }
                activeSockets.add(socket)
                Thread({
                    handleConnection(socket)
                }, "TestHttpServer-Worker").apply {
                    isDaemon = true
                    start()
                }
            }
        }, "TestHttpServer-Accept").apply {
            isDaemon = true
            start()
        }

        val port: Int
            get() = serverSocket.localPort

        fun url(path: String): String = "http://127.0.0.1:$port$path"

        private fun handleConnection(socket: Socket) {
            try {
                socket.soTimeout = 10_000
                val input = BufferedInputStream(socket.getInputStream())
                val output = socket.getOutputStream()

                while (!closed && !socket.isClosed) {
                    val requestLine = readLine(input) ?: break
                    if (requestLine.isEmpty()) continue
                    // 消费请求头直到空行
                    while (true) {
                        val headerLine = readLine(input) ?: return
                        if (headerLine.isEmpty()) break
                    }

                    val target = requestLine.split(' ').getOrNull(1).orEmpty()
                    val body = when {
                        target.startsWith("/slow") -> {
                            val current = activeSlowRequests.incrementAndGet()
                            maxConcurrentSlowRequests.accumulateAndGet(current, ::maxOf)
                            onSlowRequestStart()
                            try {
                                slowReleaseLatch.await(10, TimeUnit.SECONDS)
                            } finally {
                                activeSlowRequests.decrementAndGet()
                            }
                            "slow"
                        }

                        target.startsWith("/delay") -> {
                            val delayMs = target.substringAfter("ms=", "100").toLongOrNull() ?: 100L
                            Thread.sleep(delayMs)
                            "delay"
                        }

                        else -> "ok"
                    }

                    val bodyBytes = body.toByteArray(StandardCharsets.UTF_8)
                    val responseHeader =
                        "HTTP/1.1 200 OK\r\n" +
                            "Content-Type: text/plain\r\n" +
                            "Content-Length: ${bodyBytes.size}\r\n" +
                            "Connection: keep-alive\r\n" +
                            "\r\n"
                    output.write(responseHeader.toByteArray(StandardCharsets.US_ASCII))
                    output.write(bodyBytes)
                    output.flush()
                }
            } catch (_: Throwable) {
                // 客户端关闭或超时时正常退出
            } finally {
                activeSockets.remove(socket)
                try {
                    socket.close()
                } catch (_: Throwable) {
                }
            }
        }

        private fun readLine(input: BufferedInputStream): String? {
            val sb = StringBuilder()
            while (true) {
                val b = input.read()
                if (b == -1) {
                    return if (sb.isEmpty()) null else sb.toString()
                }
                if (b == '\n'.code) {
                    if (sb.isNotEmpty() && sb[sb.length - 1] == '\r') {
                        sb.setLength(sb.length - 1)
                    }
                    return sb.toString()
                }
                sb.append(b.toChar())
            }
        }

        override fun close() {
            closed = true
            try {
                serverSocket.close()
            } catch (_: Throwable) {
            }
            activeSockets.forEach { socket ->
                try {
                    socket.close()
                } catch (_: Throwable) {
                }
            }
            activeSockets.clear()
            acceptThread.interrupt()
        }
    }
}
