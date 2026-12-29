package top.xihale.bangumi.mini.shared.data.api

import top.xihale.bangumi.mini.shared.data.constant.WebConstant
import top.xihale.bangumi.mini.shared.data.marker.AppApiDsl
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeAuthToken
import de.jensklingenberg.ktorfit.http.Field
import de.jensklingenberg.ktorfit.http.FormUrlEncoded
import de.jensklingenberg.ktorfit.http.POST
import kotlin.time.Clock

/**
 * 在 Auth 插件中刷新 Token 用的
 *
 * 此 API 所在的 HttpClient 是匿名的，仅做数据请求使用，未包含任何用户信息
 */
@AppApiDsl
interface AuthApi {
    /**
     * 番组计划
     *
     * - 获取 Token 和 Refresh Token
     */
    @FormUrlEncoded
    @POST("oauth/access_token")
    suspend fun sendBgmAuthToken(
        @Field("code") code: String? = null,
        @Field("grant_type") grantType: String,
        @Field("refresh_token") refreshToken: String? = null,
        @Field("redirect_uri") redirectUri: String = WebConstant.APP_CALLBACK,
        @Field("state") state: String = Clock.System.now().toEpochMilliseconds().toString(),
        @Field("client_id") clientId: String = WebConstant.APP_ID,
        @Field("client_secret") clientSecret: String = WebConstant.APP_SECRET,
    ): ComposeAuthToken
}