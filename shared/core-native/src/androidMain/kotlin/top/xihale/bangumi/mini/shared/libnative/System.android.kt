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
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import okio.Path.Companion.toPath
import java.io.File
import java.lang.System
import java.net.InetAddress
import java.util.concurrent.TimeUnit
import kotlin.coroutines.CoroutineContext
import kotlin.time.ExperimentalTime

@Volatile
lateinit var application: AppApplication

actual val platformContext: coil3.PlatformContext
    get() = application

actual object System {

    actual val isDebugType: Boolean by lazy {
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

    @OptIn(ExperimentalTime::class)
    actual fun currentTimeMillis() = kotlin.time.Clock.System.now().toEpochMilliseconds()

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
        block: HttpClientConfig<*>.() -> Unit
    ): HttpClient {
        sharedAntiSniDns.updateHosts(hosts)
        return HttpClient(OkHttp) {
            if (customResolve || enableHttpCache) {
                engine {
                    config {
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
            }
            block()
        }
    }

    actual fun updateSniHosts(hosts: Map<String, List<String>>) {
        sharedAntiSniDns.updateHosts(hosts)
    }

    actual suspend fun probeCloudflareIps(
        host: String,
        ips: List<String>,
        timeoutMillis: Long,
    ): List<CloudflareProbeResult> = withContext(Dispatchers.IO) {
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

        // 第一阶段：高并发快筛所有候选 IP（单次建连 + /cdn-cgi/trace）
        val screened = coroutineScope {
            ips.distinct().map { ip ->
                async {
                    semaphore.withPermit {
                        probeSingleCloudflareIp(
                            host = host,
                            ip = ip,
                            baseClient = baseClient,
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

        // 第二阶段：对 Top 候选复测长连接稳态 TTFB，排除偶发低延迟抖动
        coroutineScope {
            screened.map { candidate ->
                async {
                    semaphore.withPermit {
                        val verified = probeSingleCloudflareIp(
                            host = host,
                            ip = candidate.ip,
                            baseClient = baseClient,
                            measureWarmTtfb = true,
                        )
                        if (verified.success) verified else candidate
                    }
                }
            }.awaitAll()
        }
            .filter { it.success }
            .sortedBy { it.rttMillis }
    }

    private fun probeSingleCloudflareIp(
        host: String,
        ip: String,
        baseClient: OkHttpClient,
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

        val url = "https://$host/cdn-cgi/trace"
        val request = Request.Builder()
            .url(url)
            .header("Host", host)
            .header("Connection", if (measureWarmTtfb) "keep-alive" else "close")
            .header("User-Agent", "mini-bangumi-cf-probe/1.0")
            .build()

        return runCatching {
            if (measureWarmTtfb) {
                // 先预热连接，再测量稳态 RTT
                client.newCall(request).execute().use { warmResp ->
                    if (!warmResp.isSuccessful) {
                        return@runCatching CloudflareProbeResult(
                            ip = ip,
                            rttMillis = Long.MAX_VALUE,
                            success = false,
                        )
                    }
                    warmResp.body.string()
                }
            }
            val startNanos = System.nanoTime()
            client.newCall(request).execute().use { response ->
                val body = response.body.string()
                val elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos)
                val colo = body.lineSequence()
                    .firstOrNull { it.startsWith("colo=") }
                    ?.substringAfter('=')
                    ?.trim()
                    .orEmpty()
                CloudflareProbeResult(
                    ip = ip,
                    rttMillis = elapsedMs,
                    colo = colo,
                    success = response.isSuccessful && colo.isNotBlank(),
                )
            }
        }.getOrElse {
            CloudflareProbeResult(ip = ip, rttMillis = Long.MAX_VALUE, success = false)
        }
    }

    private const val MAX_CF_PROBE_CONCURRENCY = 12
    private const val CF_WARM_VERIFY_COUNT = 8
}
