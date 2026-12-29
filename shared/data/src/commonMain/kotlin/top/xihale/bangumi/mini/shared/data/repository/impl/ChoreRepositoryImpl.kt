package top.xihale.bangumi.mini.shared.data.repository.impl

import coil3.SingletonImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import top.xihale.bangumi.mini.shared.core.types.settings.SettingUpdateChannel
import top.xihale.bangumi.mini.shared.core.utils.defaultJson
import top.xihale.bangumi.mini.shared.core.utils.isIpv4Address
import top.xihale.bangumi.mini.shared.core.utils.runResult
import top.xihale.bangumi.mini.shared.data.api.ChoreApi
import top.xihale.bangumi.mini.shared.data.api.client.ApiClient
import top.xihale.bangumi.mini.shared.data.constant.WebConstant
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeUploadImage
import top.xihale.bangumi.mini.shared.data.model.response.chore.CloudflareDnsResponse
import top.xihale.bangumi.mini.shared.data.model.response.chore.ComposeAppRelease
import top.xihale.bangumi.mini.shared.data.model.response.chore.ComposeBangumiStatus
import top.xihale.bangumi.mini.shared.data.model.response.trace.MicrosoftTranslate
import top.xihale.bangumi.mini.shared.data.repository.ChoreRepository
import top.xihale.bangumi.mini.shared.libnative.CloudflareProbeResult
import top.xihale.bangumi.mini.shared.libnative.System
import top.xihale.bangumi.mini.shared.libnative.platformContext
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.ImageFormat
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.cacheDir
import io.github.vinceglb.filekit.compressImage
import io.github.vinceglb.filekit.copyTo
import io.github.vinceglb.filekit.createDirectories
import io.github.vinceglb.filekit.div
import io.github.vinceglb.filekit.filesDir
import io.github.vinceglb.filekit.readBytes
import io.github.vinceglb.filekit.readString
import io.github.vinceglb.filekit.source
import io.github.vinceglb.filekit.write
import io.ktor.client.HttpClient
import io.ktor.client.plugins.timeout
import io.ktor.client.request.forms.InputProvider
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.get
import io.ktor.client.request.head
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import top.xihale.bangumi.mini.shared.core.exception.ApiHttpException
import top.xihale.bangumi.mini.shared.data.repository.DatabaseRepository
import kotlinx.io.buffered
import okio.ByteString.Companion.encodeUtf8
import kotlin.time.Clock

class ChoreRepositoryImpl(
    private val client: ApiClient,
    private val databaseRepository: DatabaseRepository,
) : ChoreRepository {

    override suspend fun fetchDns(hostname: String): Result<Pair<String, List<String>>> = runResult {
        val normalizedHostname = hostname.trim().lowercase().removeSuffix(".")
        require(normalizedHostname.isNotBlank()) { "Hostname cannot be blank" }

        val endpoints = listOf(WebConstant.CLOUDFLARE_DNS_ENDPOINT_1, WebConstant.CLOUDFLARE_DNS_ENDPOINT_2)
        var lastException: Throwable? = null

        for (endpoint in endpoints) {
            try {
                val httpResponse = client.dnsHttpClient.get(endpoint) {
                    parameter("name", normalizedHostname)
                    parameter("type", "A")
                    header(HttpHeaders.Accept, "application/dns-json")
                }
                if (httpResponse.status.value in 200..299) {
                    val response = defaultJson.decodeFromString<CloudflareDnsResponse>(httpResponse.bodyAsText())
                    if (response.status == 0) {
                        val addresses = response.answers
                            .asSequence()
                            .filter { it.type == 1 }
                            .map { it.data.trim() }
                            .filter { it.isIpv4Address() }
                            .distinct()
                            .toList()
                        if (addresses.isNotEmpty()) {
                            return@runResult normalizedHostname to addresses
                        }
                    }
                }
            } catch (e: Throwable) {
                lastException = e
            }
        }
        throw lastException ?: IllegalStateException("No IPv4 address found for $normalizedHostname via DoH")
    }

    override suspend fun checkHostReachable(
        hostUrl: String,
        timeoutMillis: Long,
    ): Boolean = withContext(Dispatchers.IO) {
        probeHostReachable(
            httpClient = client.dnsHttpClient,
            hostUrl = hostUrl,
            timeoutMillis = timeoutMillis,
        )
    }

    override suspend fun optimizeCloudflareIps(
        extraCandidates: List<String>,
    ): Result<List<CloudflareProbeResult>> = runResult {
        var remoteFetchError: Throwable? = null
        val remoteIps = try {
            val response = client.dnsHttpClient.get(WebConstant.CLOUDFLARE_BEST_IP_ENDPOINT)
            if (response.status.value !in 200..299) {
                throw IllegalStateException("CF IP endpoint returned HTTP ${response.status.value}")
            }
            IPV4_REGEX.findAll(response.bodyAsText())
                .map { it.value }
                .filter { it.isIpv4Address() && isOfficialCloudflareIpv4(it) }
                .distinct()
                .toList()
        } catch (e: Throwable) {
            remoteFetchError = e
            emptyList()
        }

        // 远端候选池拉取失败时直接返回失败，避免仅用旧默认慢 IP 探测后误标“优选成功”并锁死 7 天冷却期
        if (remoteIps.isEmpty()) {
            throw IllegalStateException(
                "Failed to fetch Cloudflare candidate IPs from ${WebConstant.CLOUDFLARE_BEST_IP_ENDPOINT}",
                remoteFetchError,
            )
        }

        val filteredExtra = extraCandidates
            .asSequence()
            .map { it.trim() }
            .filter { it.isIpv4Address() && isOfficialCloudflareIpv4(it) }
            .toList()

        val candidates = (remoteIps + filteredExtra)
            .distinct()
            .take(MAX_CF_CANDIDATE_COUNT)

        val probeResults = System.probeCloudflareIps(
            host = CF_PROBE_HOST,
            ips = candidates,
            timeoutMillis = CF_PROBE_TIMEOUT_MILLIS,
            probePath = CF_PROBE_PATH,
            verifyPath = CF_VERIFY_PATH,
        )
        require(probeResults.isNotEmpty()) { "No Cloudflare IP passed real API probe for $CF_PROBE_HOST" }
        probeResults
    }

    /**
     * 校验 IPv4 是否属于 Cloudflare 官方公开网段（`https://www.cloudflare.com/ips-v4`），
     * 防止外部列表混入第三方反代 IP。
     *
     * @param ip 待校验的 IPv4 地址。
     */
    private fun isOfficialCloudflareIpv4(ip: String): Boolean {
        val target = ipv4ToLong(ip) ?: return false
        return OFFICIAL_CF_CIDRS.any { (network, mask) -> (target and mask) == network }
    }

    private fun ipv4ToLong(ip: String): Long? {
        val parts = ip.split('.')
        if (parts.size != 4) return null
        var result = 0L
        for (part in parts) {
            val value = part.toIntOrNull() ?: return null
            if (value !in 0..255) return null
            result = (result shl 8) or value.toLong()
        }
        return result
    }

    private companion object {
        const val CF_PROBE_HOST = "next.bgm.tv"
        const val CF_PROBE_PATH = "/p1/subjects/1"
        const val CF_VERIFY_PATH = "/p1/subjects/400602/characters?limit=12&offset=0"
        const val CF_PROBE_TIMEOUT_MILLIS = 4_500L
        const val MAX_CF_CANDIDATE_COUNT = 48
        val IPV4_REGEX = Regex("""\b(?:\d{1,3}\.){3}\d{1,3}\b""")

        /**
         * Cloudflare 官方 IPv4 网段列表（网络地址，掩码）。
         */
        val OFFICIAL_CF_CIDRS: List<Pair<Long, Long>> = listOf(
            "173.245.48.0/20",
            "103.21.244.0/22",
            "103.22.200.0/22",
            "103.31.4.0/22",
            "141.101.64.0/18",
            "108.162.192.0/18",
            "190.93.240.0/20",
            "188.114.96.0/20",
            "197.234.240.0/22",
            "198.41.128.0/17",
            "162.158.0.0/15",
            "104.16.0.0/13",
            "104.24.0.0/14",
            "172.64.0.0/13",
            "131.0.72.0/22",
        ).map { cidr ->
            val (addr, prefixStr) = cidr.split('/')
            val prefix = prefixStr.toInt()
            val mask = if (prefix == 0) 0L else (0xFFFFFFFFL shl (32 - prefix)) and 0xFFFFFFFFL
            val parts = addr.split('.').map { it.toLong() }
            val network = (parts[0] shl 24) or (parts[1] shl 16) or (parts[2] shl 8) or parts[3]
            (network and mask) to mask
        }
    }

    @OptIn(ExperimentalCoilApi::class)
    override suspend fun fetchPictureFileByUrl(url: String): Result<PlatformFile> = runResult {
        val imageLoader = SingletonImageLoader.get(platformContext)

        val request = ImageRequest.Builder(platformContext)
            .data(url)
            .build()

        when (val result = imageLoader.execute(request)) {
            is ErrorResult -> throw result.throwable
            is SuccessResult -> {
                val diskCache = requireNotNull(imageLoader.diskCache)
                val cacheKey = request.diskCacheKey ?: result.request.data.toString()

                val snapshot = diskCache.openSnapshot(cacheKey)
                    ?: diskCache.openSnapshot(url)
                    ?: throw IllegalStateException("Failed to load image using Coil: $url")

                snapshot.use {
                    val extension = runCatching {
                        PlatformFile(it.metadata.toString()).readString()
                    }.map { metadataText ->
                        when {
                            metadataText.contains("image/jpeg") || metadataText.contains("image/jpg") -> "jpg"
                            metadataText.contains("image/png") -> "png"
                            metadataText.contains("image/gif") -> "gif"
                            metadataText.contains("image/webp") -> "webp"
                            metadataText.contains("image/avif") -> "avif"
                            else -> "jpg"
                        }
                    }.recover {
                        url.substringAfterLast(".", "jpg").substringBefore("?")
                    }.getOrThrow()

                    val cachedPath = it.data
                    val saveDir = FileKit.cacheDir.div("image_cache_download").apply { createDirectories() }
                    val fileName = "${url.encodeUtf8().md5().hex()}.$extension"
                    val destFile = saveDir.div(fileName)
                    PlatformFile(cachedPath.toString()).copyTo(destFile)
                    destFile
                }
            }
        }
    }

    override suspend fun compressImageAndUpload(file: PlatformFile): Result<ComposeUploadImage> =
        runResult {
            val compressFile = compressImage(file).getOrThrow()
            uploadImage(compressFile).getOrThrow()
        }

    override suspend fun compressImage(file: PlatformFile): Result<PlatformFile> {
        val compressedBytes = FileKit.compressImage(
            bytes = file.readBytes(),
            quality = 90,
            maxWidth = 1024,
            maxHeight = 1024,
            imageFormat = ImageFormat.JPEG
        )

        // Save the compressed image
        val compressedFile = PlatformFile(FileKit.filesDir, "compressed.jpg")
        compressedFile.write(compressedBytes)
        return Result.success(compressedFile)
    }

    override suspend fun uploadImage(file: PlatformFile): Result<ComposeUploadImage> = runResult {
        val provider = InputProvider { file.source().buffered() }
        val multipart = MultiPartFormDataContent(formData {
            append("file", provider, Headers.build {
                append(HttpHeaders.ContentType, "image/jpeg")
                append(HttpHeaders.ContentDisposition, "filename=\"blog_image.jpg\"")
            })
        })
        client.bgmWebApi.submitUploadImage(multipart)
    }

    override suspend fun translate(text: String, isHtml: Boolean): Result<String> =
        client.requestTraceApi {
            val responseString = submitMicrosoftTranslate(
                textType = if (isHtml) "html" else "plain",
                param = listOf(text)
            )
            defaultJson.decodeFromString<List<MicrosoftTranslate>>(responseString).joinToString("\n") {
                it.translations.joinToString(", ") { translation ->
                    translation.text
                }
            }
        }

    override suspend fun fetchBangumiStatus(): Result<ComposeBangumiStatus> =
        client.requestChoreApi { fetchBangumiStatus() }

    override suspend fun fetchAppRelease(
        @SettingUpdateChannel channel: Int,
        forceRefresh: Boolean,
    ): Result<ComposeAppRelease> = fetchAppReleaseWithCooldown(
        channel = channel,
        forceRefresh = forceRefresh,
        databaseRepository = databaseRepository,
        nowProvider = { Clock.System.now().toEpochMilliseconds() },
        requestChoreApi = { block -> client.requestChoreApi(block) },
    )
}

internal const val RELEASE_NOT_FOUND_COOLDOWN_MS = 6L * 60 * 60 * 1000
internal const val RELEASE_NOT_FOUND_KEY_PREFIX = "APP_RELEASE_404_"

/**
 * 按更新通道查询应用发布信息，并维护 HTTP 404 冷却期保护。
 *
 * 当 [forceRefresh] 为 `true` 时会清除并绕过该通道已缓存的 404 冷却期；
 * 若本次请求仍返回 HTTP 404，会重新写入冷却期以保护后续自动启动检查。
 *
 * @param channel 更新渠道。
 * @param forceRefresh 是否强制绕过并清除 404 冷却期。
 * @param databaseRepository 本地键值存储。
 * @param nowProvider 当前时间戳提供者（毫秒）。
 * @param requestChoreApi 执行 [ChoreApi] 请求的委托。
 */
internal suspend fun fetchAppReleaseWithCooldown(
    @SettingUpdateChannel channel: Int,
    forceRefresh: Boolean,
    databaseRepository: DatabaseRepository,
    nowProvider: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    requestChoreApi: suspend (suspend ChoreApi.() -> ComposeAppRelease) -> Result<ComposeAppRelease>,
): Result<ComposeAppRelease> {
    val now = nowProvider()
    val cacheKey = "$RELEASE_NOT_FOUND_KEY_PREFIX$channel"
    if (forceRefresh) {
        databaseRepository.put(cacheKey, 0L)
    } else {
        val cooldownUntil = databaseRepository.getLong(cacheKey, 0L)
        if (cooldownUntil > now) {
            return Result.failure(ApiHttpException(code = HttpStatusCode.NotFound.value))
        }
    }
    return requestChoreApi {
        try {
            when (channel) {
                SettingUpdateChannel.PREVIEW -> {
                    val candidates = fetchAppReleases().filterNot { it.isDraft }
                    candidates.maxWithOrNull(
                        compareBy<ComposeAppRelease>(
                            { it.releaseVersionCode() },
                            { it.publishedAt },
                        )
                    ) ?: throw ApiHttpException(code = HttpStatusCode.NotFound.value)
                }

                else -> fetchLatestAppRelease()
            }
        } catch (e: ApiHttpException) {
            if (e.code == HttpStatusCode.NotFound.value) {
                databaseRepository.put(cacheKey, nowProvider() + RELEASE_NOT_FOUND_COOLDOWN_MS)
            }
            throw e
        }
    }
}

/**
 * 使用指定免鉴权 [HttpClient] 探测目标域名是否可达。
 *
 * 收到任意 HTTP 状态码响应（含 2xx、3xx、4xx、5xx）均视为可达；
 * 仅在 DNS、连接、TLS 或超时失败时返回 `false`。
 *
 * @param httpClient 免鉴权 HTTP 客户端。
 * @param hostUrl 目标站点地址。
 * @param timeoutMillis 探测超时时间（毫秒）。
 */
internal suspend fun probeHostReachable(
    httpClient: HttpClient,
    hostUrl: String,
    timeoutMillis: Long = ChoreRepository.DEFAULT_HOST_PROBE_TIMEOUT_MILLIS,
): Boolean {
    val targetUrl = hostUrl.trim()
    if (targetUrl.isBlank()) return false
    return runCatching {
        withTimeout(timeoutMillis) {
            httpClient.head(targetUrl) {
                timeout {
                    connectTimeoutMillis = timeoutMillis
                    socketTimeoutMillis = timeoutMillis
                    requestTimeoutMillis = timeoutMillis
                }
            }
        }
        true
    }.getOrElse { error ->
        if (error is CancellationException && error !is TimeoutCancellationException) {
            throw error
        }
        false
    }
}
