package top.xihale.bangumi.mini.shared.libnative.sni

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.io.BufferedInputStream
import java.io.Closeable
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.nio.charset.StandardCharsets
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.SynchronousQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.CoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class AntiSniWebProxyTest {

    @Test
    fun startAsync_bindsOffCallerThreadAndSuspendsUntilOverrideCompletes(): Unit = runBlocking {
        val callerThread = Thread.currentThread()
        val ioExecutor = Executors.newSingleThreadExecutor { task ->
            Thread(task, "test-anti-sni-io").apply { isDaemon = true }
        }
        val recordedBindThread = AtomicReference<Thread?>(null)
        val recordingIoDispatcher = object : CoroutineDispatcher() {
            override fun dispatch(context: CoroutineContext, block: Runnable) {
                ioExecutor.execute {
                    recordedBindThread.compareAndSet(null, Thread.currentThread())
                    block.run()
                }
            }
        }
        val bridge = FakeWebViewProxyBridge(autoCompleteOverride = false)
        val errors = CopyOnWriteArrayList<Throwable>()
        val proxy = AntiSniWebProxy(
            initialHosts = emptyMap(),
            tlsFragmentationDomains = emptySet(),
            connectTimeoutMillis = 3_000,
            headerTimeoutMillis = 3_000,
            errorHandler = { errors.add(it) },
        ).apply {
            proxyBridge = bridge
            ioDispatcher = recordingIoDispatcher
        }

        try {
            val startDeferred = async { proxy.startAsync() }

            withTimeout(3_000L) {
                bridge.overrideRequested.await()
            }
            assertFalse(
                startDeferred.isCompleted,
                "startAsync() must suspend until setProxyOverride invokes its completion callback",
            )
            val bindThread = recordedBindThread.get()
            assertNotNull(bindThread, "Expected socket bind to dispatch on ioDispatcher")
            assertNotEquals(
                callerThread,
                bindThread,
                "Expected socket bind to execute off the caller thread",
            )
            assertTrue(proxy.isRunning, "Expected proxy server socket to be bound")

            bridge.completePendingOverride()

            val port = withTimeout(3_000L) { startDeferred.await() }
            assertTrue(port > 0, "Expected valid bound port, got $port")
            assertEquals(port, bridge.lastOverridePort.get())
            assertTrue(errors.isEmpty(), "Expected no errors, got $errors")
        } finally {
            proxy.close()
            ioExecutor.shutdownNow()
        }

        assertFalse(proxy.isRunning, "Expected proxy to stop after close()")
        assertEquals(0, proxy.boundPort)
        assertEquals(1, bridge.clearOverrideCalls.get(), "Expected close() to clear proxy override")
    }

    @Test
    fun startAsync_reportsErrorAndReturnsZeroWhenProxyOverrideUnsupported(): Unit = runBlocking {
        val bridge = FakeWebViewProxyBridge(supported = false)
        val errors = CopyOnWriteArrayList<Throwable>()
        val proxy = AntiSniWebProxy(
            initialHosts = emptyMap(),
            tlsFragmentationDomains = emptySet(),
            connectTimeoutMillis = 3_000,
            headerTimeoutMillis = 3_000,
            errorHandler = { errors.add(it) },
        ).apply {
            proxyBridge = bridge
        }

        val port = proxy.startAsync()

        assertEquals(0, port)
        assertFalse(proxy.isRunning)
        assertEquals(0, bridge.setOverrideCalls.get())
        assertEquals(1, errors.size)
        assertIs<IllegalStateException>(errors.first())
    }

    @Test
    fun startAsync_cancellingWhileOverridePendingStopsServerAndClearsStaleOverride(): Unit = runBlocking {
        val bridge = FakeWebViewProxyBridge(autoCompleteOverride = false)
        val errors = CopyOnWriteArrayList<Throwable>()
        val proxy = AntiSniWebProxy(
            initialHosts = emptyMap(),
            tlsFragmentationDomains = emptySet(),
            connectTimeoutMillis = 3_000,
            headerTimeoutMillis = 3_000,
            errorHandler = { errors.add(it) },
        ).apply {
            proxyBridge = bridge
        }

        val startJob = launch {
            proxy.startAsync()
        }

        withTimeout(3_000L) {
            bridge.overrideRequested.await()
        }
        startJob.cancelAndJoin()

        assertFalse(proxy.isRunning, "Expected cancelled startAsync() to stop server socket")
        assertEquals(0, proxy.boundPort)

        // 模拟 WebView 在协程取消后才回调 setProxyOverride 完成事件
        bridge.completePendingOverride()

        assertEquals(
            1,
            bridge.clearOverrideCalls.get(),
            "Expected stale setProxyOverride callback to clear process-wide proxy override",
        )
        assertTrue(errors.isEmpty(), "Expected no errors on cancellation, got $errors")
    }

    @Test
    fun boundedWorkerPool_enforcesThreadCapAndRelaysConcurrentTunnelsWithoutDeadlock(): Unit = runBlocking {
        val holdReached = CountDownLatch(2)
        val releaseHold = CountDownLatch(1)

        LocalUpstreamHttpServer(
            onHoldStart = { holdReached.countDown() },
            releaseHoldLatch = releaseHold,
        ).use { upstream ->
            val bridge = FakeWebViewProxyBridge(autoCompleteOverride = true)
            val errors = CopyOnWriteArrayList<Throwable>()
            val proxy = AntiSniWebProxy(
                initialHosts = mapOf("proxy-cap.test" to listOf("127.0.0.1")),
                tlsFragmentationDomains = emptySet(),
                connectTimeoutMillis = 3_000,
                headerTimeoutMillis = 3_000,
                errorHandler = { errors.add(it) },
            ).apply {
                proxyBridge = bridge
                maxConcurrentTunnels = 2
            }

            try {
                val proxyPort = proxy.startAsync()
                assertTrue(proxyPort > 0)

                val executor = assertIs<ThreadPoolExecutor>(proxy.activeWorkerPool)
                assertEquals(0, executor.corePoolSize)
                assertEquals(4, executor.maximumPoolSize)
                assertTrue(executor.queue is SynchronousQueue, "Worker pool must use SynchronousQueue")

                // 并发发起 5 个代理请求，超过 maxConcurrentTunnels=2 与最大工作线程数 4
                val requestJobs = List(5) { index ->
                    async(Dispatchers.IO) {
                        sendHttpViaProxy(
                            proxyPort = proxyPort,
                            targetHost = "proxy-cap.test",
                            targetPort = upstream.port,
                            path = "/hold?id=$index",
                        )
                    }
                }

                assertTrue(
                    holdReached.await(5, TimeUnit.SECONDS),
                    "Expected 2 concurrent tunnels to reach upstream server",
                )
                delay(120)

                assertTrue(
                    upstream.maxConcurrentRequests.get() <= 2,
                    "Expected at most 2 concurrent tunnels, observed ${upstream.maxConcurrentRequests.get()}",
                )
                assertTrue(
                    executor.poolSize <= 4 && executor.largestPoolSize <= 4,
                    "Expected worker thread count <= 4, observed poolSize=${executor.poolSize}, largest=${executor.largestPoolSize}",
                )

                releaseHold.countDown()
                val responses = withTimeout(5_000L) {
                    requestJobs.awaitAll()
                }
                assertEquals(5, responses.size)
                assertTrue(
                    responses.all { it.contains("HTTP/1.1 200 OK") && it.contains("ok-hold") },
                    "Expected all 5 proxied requests to succeed without deadlock, got $responses",
                )
                assertTrue(
                    executor.largestPoolSize <= 4,
                    "Expected peak worker threads <= 4, observed ${executor.largestPoolSize}",
                )
                assertTrue(errors.isEmpty(), "Expected no proxy errors, got $errors")
            } finally {
                releaseHold.countDown()
                proxy.close()
            }
        }
    }

    @Test
    fun stop_closesActiveTunnelSocketsCleanly(): Unit = runBlocking {
        val holdReached = CountDownLatch(1)
        val releaseHold = CountDownLatch(1)

        LocalUpstreamHttpServer(
            onHoldStart = { holdReached.countDown() },
            releaseHoldLatch = releaseHold,
        ).use { upstream ->
            val bridge = FakeWebViewProxyBridge(autoCompleteOverride = true)
            val proxy = AntiSniWebProxy(
                initialHosts = mapOf("proxy-stop.test" to listOf("127.0.0.1")),
                tlsFragmentationDomains = emptySet(),
                connectTimeoutMillis = 3_000,
                headerTimeoutMillis = 3_000,
                errorHandler = {},
            ).apply {
                proxyBridge = bridge
            }

            try {
                val proxyPort = proxy.startAsync()
                assertTrue(proxyPort > 0)

                val clientJob = async(Dispatchers.IO) {
                    runCatching {
                        sendHttpViaProxy(
                            proxyPort = proxyPort,
                            targetHost = "proxy-stop.test",
                            targetPort = upstream.port,
                            path = "/hold?id=stop",
                        )
                    }
                }

                assertTrue(
                    holdReached.await(5, TimeUnit.SECONDS),
                    "Expected active tunnel to reach upstream before stop()",
                )

                proxy.close()
                assertFalse(proxy.isRunning)

                withTimeout(3_000L) {
                    clientJob.await()
                }
            } finally {
                releaseHold.countDown()
                proxy.close()
            }
        }
    }

    private fun sendHttpViaProxy(
        proxyPort: Int,
        targetHost: String,
        targetPort: Int,
        path: String,
    ): String {
        Socket("127.0.0.1", proxyPort).use { socket ->
            socket.soTimeout = 5_000
            val request = "GET http://$targetHost:$targetPort$path HTTP/1.1\r\n" +
                "Host: $targetHost:$targetPort\r\n" +
                "Proxy-Connection: close\r\n" +
                "\r\n"
            socket.getOutputStream().write(request.toByteArray(StandardCharsets.US_ASCII))
            socket.getOutputStream().flush()
            return socket.getInputStream().readBytes().toString(StandardCharsets.UTF_8)
        }
    }

    private class FakeWebViewProxyBridge(
        private val supported: Boolean = true,
        private val autoCompleteOverride: Boolean = true,
    ) : WebViewProxyBridge {
        val setOverrideCalls = AtomicInteger(0)
        val clearOverrideCalls = AtomicInteger(0)
        val lastOverridePort = AtomicInteger(0)
        val overrideRequested = CompletableDeferred<Unit>()
        private val pendingCallback = AtomicReference<(() -> Unit)?>(null)

        override fun isProxyOverrideSupported(): Boolean = supported

        override fun setProxyOverride(port: Int, onApplied: () -> Unit) {
            setOverrideCalls.incrementAndGet()
            lastOverridePort.set(port)
            pendingCallback.set(onApplied)
            overrideRequested.complete(Unit)
            if (autoCompleteOverride) {
                completePendingOverride()
            }
        }

        override fun clearProxyOverride(onCleared: () -> Unit) {
            clearOverrideCalls.incrementAndGet()
            onCleared()
        }

        fun completePendingOverride() {
            pendingCallback.getAndSet(null)?.invoke()
        }
    }

    private class LocalUpstreamHttpServer(
        private val onHoldStart: () -> Unit = {},
        private val releaseHoldLatch: CountDownLatch = CountDownLatch(0),
    ) : Closeable {
        private val serverSocket = ServerSocket(0, 128, InetAddress.getByName("127.0.0.1"))
        private val activeSockets = CopyOnWriteArrayList<Socket>()
        private val activeRequests = AtomicInteger(0)
        val maxConcurrentRequests = AtomicInteger(0)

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
                }, "TestUpstream-Worker").apply {
                    isDaemon = true
                    start()
                }
            }
        }, "TestUpstream-Accept").apply {
            isDaemon = true
            start()
        }

        val port: Int
            get() = serverSocket.localPort

        private fun handleConnection(socket: Socket) {
            try {
                socket.soTimeout = 5_000
                val input = BufferedInputStream(socket.getInputStream())
                val requestLine = readLine(input) ?: return
                while (true) {
                    val headerLine = readLine(input) ?: return
                    if (headerLine.isEmpty()) break
                }

                val current = activeRequests.incrementAndGet()
                maxConcurrentRequests.accumulateAndGet(current, ::maxOf)
                try {
                    if (requestLine.contains("/hold")) {
                        onHoldStart()
                        releaseHoldLatch.await(5, TimeUnit.SECONDS)
                    }
                    val body = "ok-hold".toByteArray(StandardCharsets.UTF_8)
                    val response = "HTTP/1.1 200 OK\r\n" +
                        "Content-Type: text/plain\r\n" +
                        "Content-Length: ${body.size}\r\n" +
                        "Connection: close\r\n" +
                        "\r\n"
                    socket.getOutputStream().write(response.toByteArray(StandardCharsets.US_ASCII))
                    socket.getOutputStream().write(body)
                    socket.getOutputStream().flush()
                } finally {
                    activeRequests.decrementAndGet()
                }
            } catch (_: Throwable) {
                // 连接被代理或测试关闭时正常退出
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
                if (b == -1) return if (sb.isEmpty()) null else sb.toString()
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
            activeSockets.forEach {
                try {
                    it.close()
                } catch (_: Throwable) {
                }
            }
            activeSockets.clear()
            acceptThread.interrupt()
        }
    }
}
