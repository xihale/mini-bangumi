package top.xihale.bangumi.mini.shared.libnative

import androidx.compose.runtime.Immutable
import androidx.compose.ui.platform.ClipEntry
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import top.xihale.bangumi.mini.shared.native.AppDatabase
import io.github.vinceglb.filekit.PlatformFile
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.coroutines.CoroutineContext

/**
 * Cloudflare 节点探测结果。
 *
 * @param ip 探测的节点 IPv4 地址。
 * @param rttMillis 完成 TLS 握手与 HTTP 探测的总耗时（毫秒）。
 * @param colo Cloudflare 返回的边缘机房代码（如 HKG、LAX）。
 * @param success 是否通过 TLS 与 `/cdn-cgi/trace` 校验。
 */
@Immutable
data class CloudflareProbeResult(
    val ip: String,
    val rttMillis: Long,
    val colo: String = "",
    val success: Boolean = false,
)

const val DEFAULT_HTTP_POOL_KEY = "api_critical"
const val DEFAULT_HTTP_MAX_REQUESTS = 32
const val DEFAULT_HTTP_MAX_REQUESTS_PER_HOST = 12
const val DEFAULT_HTTP_MAX_IDLE_CONNECTIONS = 8

/**
 * 全局应用前后台状态跟踪器，用于控制后台轮询等非必要任务。
 */
object AppForegroundState {
    private val _isForeground = MutableStateFlow(true)

    /**
     * 当前应用是否处于前台可见状态。
     */
    val isForeground: StateFlow<Boolean> = _isForeground.asStateFlow()

    /**
     * 更新应用前后台状态。
     *
     * @param foreground 是否处于前台可见状态。
     */
    fun setForeground(foreground: Boolean) {
        _isForeground.value = foreground
    }
}

expect val platformContext: coil3.PlatformContext

expect object System {
    val isDebugType: Boolean
    val uiDispatcher: CoroutineContext
    val database: AppDatabase
    val datastore: DataStore<Preferences>

    suspend fun cleanCache(): Result<Boolean>

    /**
     * 安全清空 HTTP 磁盘缓存。
     *
     * 若当前进程持有打开的 OkHttp `Cache` 单例，则通过 `evictAll()` 清理以避免破坏索引日志；
     * 否则直接清空 HTTP 缓存目录。
     */
    suspend fun clearHttpCache(): Result<Boolean>

    suspend fun setWallpaper(file: PlatformFile)

    fun createClipEntry(text: String): ClipEntry

    fun userAgent(): String

    fun launchDeeplinkSettings()

    fun log(tag: String, message: String)

    fun shareText(text: String)

    fun finish()

    /**
     * 创建跨平台 [HttpClient] 实例。
     *
     * @param hosts 自定义 DNS Hosts 映射表。
     * @param tlsFragmentationDomains 需要启用 TLS 分片的域名集合。
     * @param customResolve 是否启用自定义 DNS 与 TLS 分片解析。
     * @param enableHttpCache 是否启用受控的 HTTP 磁盘缓存（遵守 `Cache-Control`/`Vary` 响应头，不缓存 `POST` 请求）。
     * @param httpCacheMaxBytes HTTP 磁盘缓存最大字节数。
     * @param poolKey 连接池隔离键名，不同键名的客户端拥有独立的连接池，默认使用 [DEFAULT_HTTP_POOL_KEY]。
     * @param maxRequests 调度器全局最大并发请求数，默认使用 [DEFAULT_HTTP_MAX_REQUESTS]。
     * @param maxRequestsPerHost 调度器单域名最大并发请求数，默认使用 [DEFAULT_HTTP_MAX_REQUESTS_PER_HOST]。
     * @param maxIdleConnections 连接池最大空闲连接数，默认使用 [DEFAULT_HTTP_MAX_IDLE_CONNECTIONS]。
     * @param enableDebugEventListener Debug 构建下是否挂载网络耗时事件监听器。
     * @param enableKeepAlivePing 是否启用 HTTP/2 心跳保活（仅建议用于关键长连接池）。
     * @param block Ktor 客户端附加插件配置。
     */
    fun createHttpClient(
        hosts: Map<String, List<String>>,
        tlsFragmentationDomains: Set<String> = hosts.keys,
        customResolve: Boolean,
        enableHttpCache: Boolean = false,
        httpCacheMaxBytes: Long = 64L * 1024 * 1024,
        poolKey: String = DEFAULT_HTTP_POOL_KEY,
        maxRequests: Int = DEFAULT_HTTP_MAX_REQUESTS,
        maxRequestsPerHost: Int = DEFAULT_HTTP_MAX_REQUESTS_PER_HOST,
        maxIdleConnections: Int = DEFAULT_HTTP_MAX_IDLE_CONNECTIONS,
        enableDebugEventListener: Boolean = true,
        enableKeepAlivePing: Boolean = true,
        block: HttpClientConfig<*>.() -> Unit
    ): HttpClient

    /**
     * 热更新全局共享的自定义 DNS Hosts 映射表。
     *
     * @param hosts 最新的域名到 IPv4 列表映射。
     */
    fun updateSniHosts(hosts: Map<String, List<String>>)

    /**
     * 回收所有 HTTP 连接池中的空闲连接及临时系统 DNS 缓存。
     *
     * 建议在应用切入后台或收到系统内存回收信号时调用，不创建新的网络对象。
     */
    fun evictIdleConnections()

    /**
     * 预热自定义抗 SNI 阻断所需的 TLS 引擎（加载 Conscrypt 与系统信任库）。
     *
     * 该操作幂等，建议在应用启动阶段于后台 IO 线程调用，避免首次网络请求阻塞。
     */
    fun warmupTlsEngine()

    /**
     * 复用 TLS 分片策略并发探测指定 Cloudflare 候选 IP 的真实业务请求耗时。
     *
     * @param host 用于 SNI 与 `Host` 校验的目标域名。
     * @param ips 待探测的候选 IPv4 列表。
     * @param timeoutMillis 单个节点探测超时时间（毫秒）。
     * @param probePath 第一阶段快筛及预热使用的请求路径。
     * @param verifyPath 第二阶段稳态复测使用的中等载荷请求路径。
     */
    suspend fun probeCloudflareIps(
        host: String,
        ips: List<String>,
        timeoutMillis: Long = 3_500L,
        probePath: String = "/cdn-cgi/trace",
        verifyPath: String = probePath,
    ): List<CloudflareProbeResult>
}
