package top.xihale.bangumi.mini.features.web.business

import androidx.compose.runtime.Immutable
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import io.ktor.http.Cookie
import kotlinx.collections.immutable.persistentListOf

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
)
