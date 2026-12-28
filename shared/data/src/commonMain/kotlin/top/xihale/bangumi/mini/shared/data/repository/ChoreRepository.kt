package top.xihale.bangumi.mini.shared.data.repository

import top.xihale.bangumi.mini.shared.core.types.settings.SettingUpdateChannel
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeUploadImage
import top.xihale.bangumi.mini.shared.data.model.response.chore.ComposeAppRelease
import top.xihale.bangumi.mini.shared.data.model.response.chore.ComposeBangumiStatus
import top.xihale.bangumi.mini.shared.libnative.CloudflareProbeResult
import io.github.vinceglb.filekit.PlatformFile

interface ChoreRepository {
    suspend fun fetchDns(hostname: String): Result<Pair<String, List<String>>>

    /**
     * 使用免鉴权 HTTP 客户端探测目标域名连通性。
     *
     * 只要收到任意 HTTP 响应（包括 2xx、3xx、4xx 等状态码）即视为域名可达；
     * 仅在 DNS、连接、TLS 或超时失败时返回 `false`。
     *
     * @param hostUrl 待探测的目标地址（如 `https://bgm.tv/`）。
     * @param timeoutMillis 单次探测的超时时间（毫秒）。
     */
    suspend fun checkHostReachable(
        hostUrl: String,
        timeoutMillis: Long = DEFAULT_HOST_PROBE_TIMEOUT_MILLIS,
    ): Boolean

    /**
     * 拉取并校验 Cloudflare 官方候选优选 IP 列表，随后复用 TLS 分片探测并按耗时升序返回。
     *
     * @param extraCandidates 额外合并探测的候选 IPv4（如当前已配置的 IP 或 DoH 解析结果）。
     */
    suspend fun optimizeCloudflareIps(
        extraCandidates: List<String> = emptyList(),
    ): Result<List<CloudflareProbeResult>>

    suspend fun fetchPictureFileByUrl(url: String): Result<PlatformFile>

    suspend fun compressImageAndUpload(file: PlatformFile): Result<ComposeUploadImage>

    suspend fun compressImage(file: PlatformFile): Result<PlatformFile>

    suspend fun uploadImage(file: PlatformFile): Result<ComposeUploadImage>

    suspend fun translate(text: String, isHtml: Boolean): Result<String>

    suspend fun fetchBangumiStatus(): Result<ComposeBangumiStatus>

    /**
     * 根据更新渠道获取应用发布信息。
     *
     * @param channel 更新渠道
     * @param forceRefresh 是否强制刷新并绕过/清除 404 冷却期
     */
    suspend fun fetchAppRelease(
        @SettingUpdateChannel channel: Int,
        forceRefresh: Boolean = false,
    ): Result<ComposeAppRelease>

    companion object {
        const val DEFAULT_HOST_PROBE_TIMEOUT_MILLIS = 4_000L
    }
}
