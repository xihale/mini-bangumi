package top.xihale.bangumi.mini.shared.data.api

import top.xihale.bangumi.mini.shared.data.constant.WebConstant
import top.xihale.bangumi.mini.shared.data.marker.AppApiDsl
import top.xihale.bangumi.mini.shared.data.model.response.db.ComposeDoubanPhoto
import top.xihale.bangumi.mini.shared.data.model.response.db.ComposeDoubanSearch
import top.xihale.bangumi.mini.shared.data.model.response.db.ComposeDoubanSuggest
import de.jensklingenberg.ktorfit.http.GET
import de.jensklingenberg.ktorfit.http.Path
import de.jensklingenberg.ktorfit.http.Query

/**
 * [DouBanApi]
 *
 * @author why
 * @since 2025/1/25
 */
@AppApiDsl
interface DouBanApi {

    @GET("https://frodo.douban.com/api/v2/search/suggestion")
    suspend fun queryDouBanSuggestion(
        @Query("q") q: String,
        @Query("apikey") apikey: String = WebConstant.DOUBAN_API_KEY,
    ): ComposeDoubanSuggest

    @GET("https://frodo.douban.com/api/v2/search/subjects")
    suspend fun queryDouBanSubjects(
        @Query("q") q: String,
        @Query("sort") sort: String = "relevance",
        @Query("need_types") needTypes: Int = 0,
        @Query("count") count: Int = 20,
        @Query("apikey") apikey: String = WebConstant.DOUBAN_API_KEY,
    ): ComposeDoubanSearch

    @GET("https://frodo.douban.com/api/v2/{type}/{mediaId}/photos")
    suspend fun queryDouBanPhotoList(
        @Path("mediaId") mediaId: String,
        @Path("type") type: String,
        @Query("start") start: Int = 0,
        @Query("count") count: Int = 10,
        @Query("apikey") apikey: String = WebConstant.DOUBAN_API_KEY,
    ): ComposeDoubanPhoto
}