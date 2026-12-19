@file:Suppress("SpellCheckingInspection")

package top.xihale.bangumi.mini.shared.data.api

import top.xihale.bangumi.mini.shared.data.marker.AppApiDsl
import de.jensklingenberg.ktorfit.http.Body
import de.jensklingenberg.ktorfit.http.POST
import de.jensklingenberg.ktorfit.http.Query

/**
 * [TraceApi]
 *
 * @author why
 * @since 2025/1/25
 */
@AppApiDsl
interface TraceApi {

    /**
     * 翻译
     */
    @POST("https://edge.microsoft.com/translate/translatetext")
    suspend fun submitMicrosoftTranslate(
        @Query("from") from: String = "",
        @Query("to") to: String = "zh-Hans",
        @Query("textType") textType: String = "plain",
        @Query("isEnterpriseClient") isEnterpriseClient: Boolean = false,
        @Body param: List<String>,
    ): String
}