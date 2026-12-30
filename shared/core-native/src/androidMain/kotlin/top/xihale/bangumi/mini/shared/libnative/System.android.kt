package top.xihale.bangumi.mini.shared.libnative

import android.content.ClipData
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.compose.ui.platform.AndroidUiDispatcher
import androidx.compose.ui.platform.ClipEntry
import androidx.core.net.toUri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import top.xihale.bangumi.mini.shared.libnative.cache.CacheStoragePaths
import top.xihale.bangumi.mini.shared.libnative.database.DatabaseDriverFactory
import top.xihale.bangumi.mini.shared.libnative.sni.AntiSniDns
import top.xihale.bangumi.mini.shared.libnative.sni.AntiSniSocketFactory
import top.xihale.bangumi.mini.shared.libnative.sni.DomainTlsFragmentationPolicy
import top.xihale.bangumi.mini.shared.libnative.sni.antiSniTlsEngine
import top.xihale.bangumi.mini.shared.native.AppDatabase
import io.github.vinceglb.filekit.readBytes
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.Call
import okhttp3.Connection
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.Dns
import okhttp3.EventListener
import okhttp3.Handshake
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okio.Path.Companion.toPath
import java.io.File
import java.io.IOException
import java.lang.System
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.ProxySelector
import java.net.URI
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutorService
import java.util.concurrent.SynchronousQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.CoroutineContext

@Volatile
lateinit var application: AppApplication

actual val platformContext: coil3.PlatformContext
    get() = application

actual object System {

    actual val isDebugType: Boolean by lazy {
        ::application.isInitialized &&
            (application.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }

    actual val uiDispatcher: CoroutineContext by lazy { AndroidUiDispatcher.Main }

    actual val database: AppDatabase by lazy {
        AppDatabase(DatabaseDriverFactory.createDriver())
    }

    actual val datastore: DataStore<Preferences> by lazy {
        PreferenceDataStoreFactory.createWithPath(
            produceFile = {
                application.filesDir.resolve("bgm.preferences_pb").absolutePath.toPath()
            }
        )
    }

    actual fun log(tag: String, message: String) {
        Log.d(tag, message)
    }

    actual fun launchDeeplinkSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(
                Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS,
                "package:${application.packageName}".toUri()
            )
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            application.startActivity(intent)
        }
    }

    actual fun userAgent(): String {
        return System.getProperty("http.agent").orEmpty()
    }

    actual fun createClipEntry(text: String): ClipEntry {
        return ClipEntry(ClipData.newPlainText("Copy", text))
    }

    actual fun finish() {
        application.exitApp()
    }

    actual fun shareText(text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(intent, "分享内容")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        application.startActivity(chooser)
    }

    actual suspend fun cleanCache(): Result<Boolean> {
        return withContext(Dispatchers.IO) {
            runCatching { application.cacheDir.deleteRecursively() }
        }
    }

    actual suspend fun clearHttpCache(): Result<Boolean> {
        return withContext(Dispatchers.IO) {
            runCatching {
                val activeCache = synchronized(this@System) { sharedHttpCache }
                if (activeCache != null) {
                    activeCache.evictAll()
                } else {
                    CacheStoragePaths.deleteDirectoryContents(CacheStoragePaths.httpCacheDir())
                }
                true
            }
        }
    }

    @androidx.annotation.RequiresPermission(android.Manifest.permission.SET_WALLPAPER)
    actual suspend fun setWallpaper(file: io.github.vinceglb.filekit.PlatformFile) {
        withContext(Dispatchers.IO) {
            val bytes = file.readBytes()
            val bitmap = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            android.app.WallpaperManager.getInstance(application).setBitmap(bitmap)
            bitmap.recycle()
        }
    }

    private val sharedAntiSniDns = AntiSniDns()

    /**
     * 防止单个 Ktor [HttpClient.close] 关闭进程级共享线程池的包装器。
     *
     * Ktor `OkHttpEngine.close()` 会在关闭单个客户端时调用 `dispatcher.executorService.shutdown()`；
     * 屏蔽单客户端关闭信号可避免影响其他仍在运行的客户端与后台驱逐任务，底层线程池仍会通过
     * 60 秒空闲超时自动回收守护线程。
     *
     * @param delegate 实际执行任务的进程级共享线程池。
     */
    private class NonShutdownExecutorService(
        val delegate: ThreadPoolExecutor,
    ) : ExecutorService by delegate {
        override fun shutdown() = Unit

        override fun shutdownNow(): MutableList<Runnable> = mutableListOf()
    }

    /**
     * 全局共享的 OkHttp 后台调度线程池。
     *
     * 所有客户端的独立 [Dispatcher] 复用同一底层无界移交线程池，既保留各客户端独立的
     * 全局与单域名并发上限，又避免多客户端各自维护空闲工作线程。
     */
    private val sharedHttpExecutor: ExecutorService by lazy {
        val threadIndex = AtomicInteger(0)
        val threadPool = ThreadPoolExecutor(
            0,
            Int.MAX_VALUE,
            HTTP_EXECUTOR_KEEP_ALIVE_SECONDS,
            TimeUnit.SECONDS,
            SynchronousQueue(),
        ) { runnable ->
            Thread(runnable, "OkHttp Dispatcher-${threadIndex.incrementAndGet()}").apply {
                isDaemon = true
            }
        }
        NonShutdownExecutorService(threadPool)
    }

    /**
     * 为单个 [HttpClient] 构造独立的 OkHttp [Dispatcher]，并规范化并发上限参数。
     *
     * @param maxRequests 期望的全局最大并发请求数，最小收敛为 1。
     * @param maxRequestsPerHost 期望的单域名最大并发请求数，收敛到 `1..maxRequests` 区间。
     */
    private fun createHttpDispatcher(
        maxRequests: Int,
        maxRequestsPerHost: Int,
    ): Dispatcher {
        val safeMaxRequests = maxRequests.coerceAtLeast(1)
        val safeMaxRequestsPerHost = maxRequestsPerHost.coerceIn(1, safeMaxRequests)
        return Dispatcher(sharedHttpExecutor).apply {
            this.maxRequests = safeMaxRequests
            this.maxRequestsPerHost = safeMaxRequestsPerHost
        }
    }

    private val connectionPools = ConcurrentHashMap<String, ConnectionPool>()

    private fun getOrCreateConnectionPool(
        poolKey: String,
        maxIdleConnections: Int,
    ): ConnectionPool {
        return connectionPools.computeIfAbsent(poolKey) {
            ConnectionPool(maxIdleConnections, CONNECTION_KEEP_ALIVE_MINUTES, TimeUnit.MINUTES)
        }
    }

    @Volatile
    private var sharedHttpCache: Cache? = null

    private fun getOrCreateHttpCache(maxBytes: Long): Cache {
        return sharedHttpCache ?: synchronized(this) {
            sharedHttpCache ?: Cache(
                directory = File(CacheStoragePaths.httpCacheDir()).apply { mkdirs() },
                maxSize = maxBytes,
            ).also { sharedHttpCache = it }
        }
    }

    actual fun createHttpClient(
        hosts: Map<String, List<String>>,
        tlsFragmentationDomains: Set<String>,
        customResolve: Boolean,
        enableHttpCache: Boolean,
        httpCacheMaxBytes: Long,
        poolKey: String,
        maxRequests: Int,
        maxRequestsPerHost: Int,
        maxIdleConnections: Int,
        enableDebugEventListener: Boolean,
        enableKeepAlivePing: Boolean,
        block: HttpClientConfig<*>.() -> Unit
    ): HttpClient {
        sharedAntiSniDns.updateHosts(hosts)
        return HttpClient(OkHttp) {
            engine {
                config {
                    connectionPool(getOrCreateConnectionPool(poolKey, maxIdleConnections))
                    if (enableKeepAlivePing && H2_PING_INTERVAL_SECONDS > 0L) {
                        pingInterval(H2_PING_INTERVAL_SECONDS, TimeUnit.SECONDS)
                    }
                    dispatcher(createHttpDispatcher(maxRequests, maxRequestsPerHost))
                    if (enableDebugEventListener && isDebugType) {
                        eventListenerFactory { call -> DebugNetworkEventListener(call) }
                    }
                    if (enableHttpCache) {
                        cache(getOrCreateHttpCache(httpCacheMaxBytes))
                    }
                    if (customResolve) {
                        socketFactory(AntiSniSocketFactory(DomainTlsFragmentationPolicy(tlsFragmentationDomains)))
                        dns(sharedAntiSniDns)
                        sslSocketFactory(antiSniTlsEngine.socketFactory, antiSniTlsEngine.trustManager)
                    }
                }
            }
            block()
        }
    }

    @Volatile
    internal var connectionPoolEvictor: (ConnectionPool) -> Unit = { it.evictAll() }

    /**
     * 异步驱逐当前所有已注册连接池中的空闲连接。
     *
     * OkHttp 的 [ConnectionPool.evictAll] 在关闭 TLS socket 时可能触发同步写出，
     * 不能在主线程执行，因此统一切换到后台线程池中逐个驱逐。
     */
    private fun evictConnectionPoolsAsync() {
        val pools = connectionPools.values.toList()
        if (pools.isEmpty()) return
        try {
            sharedHttpExecutor.execute {
                pools.forEach { pool ->
                    try {
                        connectionPoolEvictor(pool)
                    } catch (e: Throwable) {
                        Log.w(TAG, "evictAll failed for connection pool", e)
                    }
                }
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Failed to schedule connection pool eviction", e)
        }
    }

    actual fun updateSniHosts(hosts: Map<String, List<String>>) {
        sharedAntiSniDns.updateHosts(hosts)
        // 异步清理所有连接池的空闲连接，确保新优选的 IP 立即生效且不在调用线程触发 TLS socket 关闭 I/O
        evictConnectionPoolsAsync()
    }

    /**
     * 异步驱逐所有连接池中的空闲连接并清理系统 DNS 缓存。
     *
     * OkHttp 的 [ConnectionPool.evictAll] 在关闭 TLS socket 时可能触发同步写出，
     * 不能在主线程执行，因此统一切换到后台线程池中逐个驱逐。
     */
    actual fun evictIdleConnections() {
        evictConnectionPoolsAsync()
        sharedAntiSniDns.clearSystemDnsCache()
    }

    actual fun warmupTlsEngine() {
        antiSniTlsEngine
    }

    actual suspend fun probeCloudflareIps(
        host: String,
        ips: List<String>,
        timeoutMillis: Long,
        probePath: String,
        verifyPath: String,
    ): List<CloudflareProbeResult> = withContext(Dispatchers.IO) {
        val activeProxy = runCatching {
            ProxySelector.getDefault()?.select(URI("https://$host/"))?.firstOrNull()
        }.getOrNull()
        if (activeProxy != null && activeProxy.type() != Proxy.Type.DIRECT) {
            throw IllegalStateException(
                "当前正通过系统代理 ${activeProxy.address()} 连接，CF 优选 IP 不会生效"
            )
        }

        val semaphore = Semaphore(MAX_CF_PROBE_CONCURRENCY)
        val socketFactory = AntiSniSocketFactory(DomainTlsFragmentationPolicy(setOf(host)))
        val baseClient = OkHttpClient.Builder()
            .socketFactory(socketFactory)
            .sslSocketFactory(antiSniTlsEngine.socketFactory, antiSniTlsEngine.trustManager)
            .connectTimeout(timeoutMillis, TimeUnit.MILLISECONDS)
            .readTimeout(timeoutMillis, TimeUnit.MILLISECONDS)
            .callTimeout(timeoutMillis, TimeUnit.MILLISECONDS)
            .followRedirects(false)
            .retryOnConnectionFailure(false)
            .build()

        // 第一阶段：高并发用真实 API 快筛所有候选 IP（单次建连 + 完整读取响应体）
        val screened = coroutineScope {
            ips.distinct().map { ip ->
                async {
                    semaphore.withPermit {
                        probeSingleCloudflareIp(
                            host = host,
                            ip = ip,
                            baseClient = baseClient,
                            probePath = probePath,
                            verifyPath = verifyPath,
                            measureWarmTtfb = false,
                        )
                    }
                }
            }.awaitAll()
        }
            .filter { it.success }
            .sortedBy { it.rttMillis }
            .take(CF_WARM_VERIFY_COUNT)

        if (screened.isEmpty()) return@withContext emptyList()

        // 第二阶段：对 Top 候选在长连接上复测真实 API + 中等载荷接口，失败节点直接淘汰
        coroutineScope {
            screened.map { candidate ->
                async {
                    semaphore.withPermit {
                        probeSingleCloudflareIp(
                            host = host,
                            ip = candidate.ip,
                            baseClient = baseClient,
                            probePath = probePath,
                            verifyPath = verifyPath,
                            measureWarmTtfb = true,
                        )
                    }
                }
            }.awaitAll()
        }
            .filter { it.success }
            .sortedBy { it.rttMillis }
    }

    private fun extractColo(response: Response, body: String): String {
        val fromHeader = response.header("cf-ray")
            ?.substringAfterLast('-', missingDelimiterValue = "")
            ?.trim()
            .orEmpty()
        if (fromHeader.isNotBlank()) return fromHeader
        return body.lineSequence()
            .firstOrNull { it.startsWith("colo=") }
            ?.substringAfter('=')
            ?.trim()
            .orEmpty()
    }

    private fun probeSingleCloudflareIp(
        host: String,
        ip: String,
        baseClient: OkHttpClient,
        probePath: String,
        verifyPath: String,
        measureWarmTtfb: Boolean,
    ): CloudflareProbeResult {
        val singleIpDns = object : Dns {
            override fun lookup(hostname: String): List<InetAddress> = listOf(
                InetAddress.getByAddress(hostname, InetAddress.getByName(ip).address)
            )
        }
        val client = baseClient.newBuilder()
            .dns(singleIpDns)
            .build()

        fun buildRequest(path: String, keepAlive: Boolean): Request {
            val normalizedPath = if (path.startsWith("/")) path else "/$path"
            return Request.Builder()
                .url("https://$host$normalizedPath")
                .header("Host", host)
                .header("Connection", if (keepAlive) "keep-alive" else "close")
                .header("User-Agent", "mini-bangumi-cf-probe/1.0")
                .build()
        }

        return runCatching {
            if (measureWarmTtfb) {
                // 先预热长连接，再连续测真实 API 与中等载荷请求（避免只测边缘节点或单次抖动）
                client.newCall(buildRequest(probePath, keepAlive = true)).execute().use { warmResp ->
                    if (!warmResp.isSuccessful || warmResp.body.bytes().isEmpty()) {
                        return@runCatching CloudflareProbeResult(
                            ip = ip,
                            rttMillis = Long.MAX_VALUE,
                            success = false,
                        )
                    }
                }
                val samplePaths = listOf(probePath, verifyPath)
                var totalElapsedMs = 0L
                var lastColo = ""
                for (samplePath in samplePaths) {
                    val startNanos = System.nanoTime()
                    client.newCall(buildRequest(samplePath, keepAlive = true)).execute().use { response ->
                        val body = response.body.string()
                        val elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos)
                        val colo = extractColo(response, body)
                        if (!response.isSuccessful || body.isBlank()) {
                            return@runCatching CloudflareProbeResult(
                                ip = ip,
                                rttMillis = Long.MAX_VALUE,
                                success = false,
                            )
                        }
                        totalElapsedMs += elapsedMs
                        if (colo.isNotBlank()) lastColo = colo
                    }
                }
                CloudflareProbeResult(
                    ip = ip,
                    rttMillis = totalElapsedMs / samplePaths.size,
                    colo = lastColo,
                    success = true,
                )
            } else {
                val startNanos = System.nanoTime()
                client.newCall(buildRequest(probePath, keepAlive = false)).execute().use { response ->
                    val body = response.body.string()
                    val elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos)
                    val colo = extractColo(response, body)
                    CloudflareProbeResult(
                        ip = ip,
                        rttMillis = elapsedMs,
                        colo = colo,
                        success = response.isSuccessful && body.isNotBlank(),
                    )
                }
            }
        }.getOrElse { error ->
            if (isDebugType) {
                Log.d("NetTiming", "CF_PROBE FAIL host=$host ip=$ip warm=$measureWarmTtfb err=${error.javaClass.simpleName}: ${error.message}")
            }
            CloudflareProbeResult(ip = ip, rttMillis = Long.MAX_VALUE, success = false)
        }.also { res ->
            if (isDebugType && res.success) {
                Log.d("NetTiming", "CF_PROBE OK host=$host ip=$ip warm=$measureWarmTtfb rtt=${res.rttMillis}ms colo=${res.colo}")
            }
        }
    }

    private class DebugNetworkEventListener(call: Call) : EventListener() {
        private val url = call.request().url.toString()
        private val startNanos = System.nanoTime()
        private var dnsStart = 0L
        private var dnsDurationMs = -1L
        private var connectStart = 0L
        private var tlsStart = 0L
        private var reqHeadersStart = 0L
        private var respHeadersStart = 0L
        private var respHeadersEndNanos = 0L
        private var preTcpMs = -1L
        private var resolvedIps = ""
        private var remoteAddr = ""
        private var protocol = ""
        private var reused = false

        private fun ms(since: Long) = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - since)

        override fun dnsStart(call: Call, domainName: String) {
            dnsStart = System.nanoTime()
        }

        override fun dnsEnd(call: Call, domainName: String, inetAddressList: List<InetAddress>) {
            dnsDurationMs = ms(dnsStart)
            resolvedIps = inetAddressList.joinToString(",") { it.hostAddress.orEmpty() }
            Log.d("NetTiming", "DNS $domainName -> [$resolvedIps] (${dnsDurationMs}ms)")
        }

        override fun connectStart(call: Call, inetSocketAddress: InetSocketAddress, proxy: Proxy) {
            connectStart = System.nanoTime()
            preTcpMs = ms(startNanos)
            remoteAddr = "${inetSocketAddress.address?.hostAddress}:${inetSocketAddress.port}"
        }

        override fun secureConnectStart(call: Call) {
            tlsStart = System.nanoTime()
        }

        override fun secureConnectEnd(call: Call, handshake: Handshake?) {
            Log.d("NetTiming", "TLS $remoteAddr ${handshake?.tlsVersion} (${ms(tlsStart)}ms) url=$url")
        }

        override fun connectEnd(call: Call, inetSocketAddress: InetSocketAddress, proxy: Proxy, protocol: Protocol?) {
            this.protocol = protocol?.toString().orEmpty()
            Log.d("NetTiming", "CONN $remoteAddr proto=$protocol (${ms(connectStart)}ms) url=$url")
        }

        override fun connectFailed(
            call: Call,
            inetSocketAddress: InetSocketAddress,
            proxy: Proxy,
            protocol: Protocol?,
            ioe: IOException,
        ) {
            Log.d("NetTiming", "CONN_FAIL $remoteAddr (${ms(connectStart)}ms) err=${ioe.javaClass.simpleName}: ${ioe.message} url=$url")
        }

        override fun connectionAcquired(call: Call, connection: Connection) {
            reused = connectStart == 0L
            remoteAddr = connection.route().socketAddress.address?.hostAddress.orEmpty()
            protocol = connection.protocol().toString()
        }

        override fun requestHeadersEnd(call: Call, request: Request) {
            reqHeadersStart = System.nanoTime()
        }

        override fun responseHeadersStart(call: Call) {
            respHeadersStart = System.nanoTime()
        }

        override fun responseHeadersEnd(call: Call, response: Response) {
            respHeadersEndNanos = System.nanoTime()
            val ttfb = if (reqHeadersStart > 0L) ms(reqHeadersStart) else -1L
            val fromCache = response.cacheResponse != null
            val fromNet = response.networkResponse != null
            Log.d(
                "NetTiming",
                "RESP code=${response.code} proto=$protocol ip=$remoteAddr reused=$reused cache=$fromCache net=$fromNet dns=${dnsDurationMs}ms preTcp=${preTcpMs}ms ttfb=${ttfb}ms total=${ms(startNanos)}ms url=$url"
            )
        }

        override fun callEnd(call: Call) {
            val bodyMs = if (respHeadersEndNanos > 0L) ms(respHeadersEndNanos) else -1L
            Log.d("NetTiming", "DONE total=${ms(startNanos)}ms dns=${dnsDurationMs}ms preTcp=${preTcpMs}ms body=${bodyMs}ms ip=$remoteAddr reused=$reused url=$url")
        }

        override fun callFailed(call: Call, ioe: IOException) {
            Log.d("NetTiming", "FAIL total=${ms(startNanos)}ms ip=$remoteAddr reused=$reused err=${ioe.javaClass.simpleName}: ${ioe.message} url=$url")
        }
    }

    private const val TAG = "System"
    private const val MAX_CF_PROBE_CONCURRENCY = 12
    private const val CF_WARM_VERIFY_COUNT = 8
    private const val CONNECTION_KEEP_ALIVE_MINUTES = 2L
    private const val HTTP_EXECUTOR_KEEP_ALIVE_SECONDS = 60L
    private const val H2_PING_INTERVAL_SECONDS = 0L
}
