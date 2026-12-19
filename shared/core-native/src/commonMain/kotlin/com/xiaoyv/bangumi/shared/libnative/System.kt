package com.xiaoyv.bangumi.shared.libnative

import androidx.compose.runtime.Immutable
import androidx.compose.ui.platform.ClipEntry
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.xiaoyv.bangumi.shared.native.AppDatabase
import io.github.vinceglb.filekit.PlatformFile
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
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

val systemDevice by lazy { SystemDevice() }
expect val platformContext: coil3.PlatformContext

expect object System {
    val isDebugType: Boolean
    val uiDispatcher: CoroutineContext
    val database: AppDatabase
    val datastore: DataStore<Preferences>

    suspend fun cleanCache(): Result<Boolean>

    suspend fun setWallpaper(file: PlatformFile)

    fun createClipEntry(text: String): ClipEntry

    fun userAgent(): String

    fun currentTimeMillis(): Long

    fun launchDeeplinkSettings()

    fun log(tag: String, message: String)

    fun shareText(text: String)

    fun finish()

    fun createHttpClient(
        hosts: Map<String, List<String>>,
        tlsFragmentationDomains: Set<String> = hosts.keys,
        customResolve: Boolean,
        block: HttpClientConfig<*>.() -> Unit
    ): HttpClient

    /**
     * 热更新全局共享的自定义 DNS Hosts 映射表。
     *
     * @param hosts 最新的域名到 IPv4 列表映射。
     */
    fun updateSniHosts(hosts: Map<String, List<String>>)

    /**
     * 复用 TLS 分片策略并发探测指定 Cloudflare 候选 IP。
     *
     * @param host 用于 SNI 与 `Host` 校验的目标域名。
     * @param ips 待探测的候选 IPv4 列表。
     * @param timeoutMillis 单个节点探测超时时间（毫秒）。
     */
    suspend fun probeCloudflareIps(
        host: String,
        ips: List<String>,
        timeoutMillis: Long = 3_500L,
    ): List<CloudflareProbeResult>
}
