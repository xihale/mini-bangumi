package top.xihale.bangumi.mini.features.web.business

import androidx.compose.runtime.Immutable
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import io.ktor.http.Cookie
import io.ktor.http.Url
import kotlinx.collections.immutable.persistentListOf

/**
 * 主文档加载失败类型。
 */
@Immutable
sealed interface WebLoadError {
    @Immutable
    data class Network(val description: String? = null) : WebLoadError

    @Immutable
    data class Http(
        val statusCode: Int,
        val reasonPhrase: String? = null,
    ) : WebLoadError

    @Immutable
    data class Ssl(val primaryError: Int? = null) : WebLoadError
}

/**
 * [WebState]
 *
 * @author why
 * @since 2025/1/12
 */
@Immutable
data class WebState(
    val title: String? = null,
    val url: String = "about:blank",
    val cookies: SerializeList<Cookie> = persistentListOf(),
    val loadError: WebLoadError? = null,
) {
    /**
     * 优先返回非空网页标题，否则回退到当前 URL 的主机名。
     */
    fun displayTitleOrHost(): String? {
        return title?.trim()?.takeIf { it.isNotBlank() } ?: extractUrlHost(url)
    }
}

internal fun extractUrlHost(rawUrl: String?): String? {
    val trimmed = rawUrl?.trim().orEmpty()
    if (trimmed.isBlank() || trimmed.equals("about:blank", ignoreCase = true)) {
        return null
    }
    if (trimmed.startsWith("chrome-error://", ignoreCase = true)) {
        return null
    }
    if (!trimmed.contains("://")) {
        return null
    }
    return runCatching {
        Url(trimmed).host.trim().takeIf { host ->
            host.isNotBlank() && (
                !host.equals("localhost", ignoreCase = true) ||
                    trimmed.contains("localhost", ignoreCase = true)
                )
        }
    }.getOrNull()
}
