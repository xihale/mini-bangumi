package top.xihale.bangumi.mini.shared.test.fixtures

import io.github.vinceglb.filekit.PlatformFile
import top.xihale.bangumi.mini.shared.core.types.settings.SettingUpdateChannel
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeUploadImage
import top.xihale.bangumi.mini.shared.data.model.response.chore.ComposeAppRelease
import top.xihale.bangumi.mini.shared.data.model.response.chore.ComposeBangumiStatus
import top.xihale.bangumi.mini.shared.data.repository.ChoreRepository
import top.xihale.bangumi.mini.shared.libnative.CloudflareProbeResult

/**
 * [ChoreRepository] 开放桩基类，所有未覆写方法均抛出 `error("Unused")`。
 */
open class StubChoreRepository : ChoreRepository {
    override suspend fun fetchDns(hostname: String): Result<Pair<String, List<String>>> = error("Unused")

    override suspend fun checkHostReachable(hostUrl: String, timeoutMillis: Long): Boolean = error("Unused")

    override suspend fun optimizeCloudflareIps(
        extraCandidates: List<String>,
    ): Result<List<CloudflareProbeResult>> = error("Unused")

    override suspend fun fetchPictureFileByUrl(url: String): Result<PlatformFile> = error("Unused")

    override suspend fun compressImageAndUpload(file: PlatformFile): Result<ComposeUploadImage> = error("Unused")

    override suspend fun compressImage(file: PlatformFile): Result<PlatformFile> = error("Unused")

    override suspend fun uploadImage(file: PlatformFile): Result<ComposeUploadImage> = error("Unused")

    override suspend fun translate(text: String, isHtml: Boolean): Result<String> = error("Unused")

    override suspend fun fetchBangumiStatus(): Result<ComposeBangumiStatus> = error("Unused")

    override suspend fun fetchAppRelease(
        @SettingUpdateChannel channel: Int,
        forceRefresh: Boolean,
    ): Result<ComposeAppRelease> = error("Unused")
}
