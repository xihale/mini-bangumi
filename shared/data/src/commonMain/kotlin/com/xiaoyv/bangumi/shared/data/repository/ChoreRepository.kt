package com.xiaoyv.bangumi.shared.data.repository

import com.xiaoyv.bangumi.shared.core.types.settings.SettingUpdateChannel
import com.xiaoyv.bangumi.shared.data.model.response.bgm.ComposeUploadImage
import com.xiaoyv.bangumi.shared.data.model.response.chore.ComposeAppRelease
import com.xiaoyv.bangumi.shared.data.model.response.chore.ComposeBangumiStatus
import com.xiaoyv.bangumi.shared.libnative.CloudflareProbeResult
import io.github.vinceglb.filekit.PlatformFile

interface ChoreRepository {
    suspend fun fetchDns(hostname: String): Result<Pair<String, List<String>>>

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
     */
    suspend fun fetchAppRelease(@SettingUpdateChannel channel: Int): Result<ComposeAppRelease>
}
