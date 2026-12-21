package top.xihale.bangumi.mini.shared.data.api

import top.xihale.bangumi.mini.shared.data.constant.WebConstant
import top.xihale.bangumi.mini.shared.data.marker.AppJsonApiDsl
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeParade
import top.xihale.bangumi.mini.shared.data.model.response.chore.ComposeAppRelease
import top.xihale.bangumi.mini.shared.data.model.response.chore.ComposeBangumiStatus
import de.jensklingenberg.ktorfit.http.GET
import de.jensklingenberg.ktorfit.http.Path

@AppJsonApiDsl
interface ChoreApi {
    @GET(WebConstant.URL_BGM_STATUS_API)
    suspend fun fetchBangumiStatus(): ComposeBangumiStatus

    /**
     * 获取最新正式版本。
     */
    @GET(WebConstant.URL_GITHUB_RELEASE_LATEST)
    suspend fun fetchLatestAppRelease(): ComposeAppRelease

    /**
     * 获取滚动预发布版本。
     */
    @GET(WebConstant.URL_GITHUB_RELEASE_PRE_RELEASE)
    suspend fun fetchPreReleaseAppRelease(): ComposeAppRelease

    /**
     * 获取近期发布列表（含预发布版本，如 `v0.0.1-beta.1`）。
     */
    @GET(WebConstant.URL_GITHUB_RELEASES)
    suspend fun fetchAppReleases(): List<ComposeAppRelease>

    /**
     * 获取条目巡礼
     *
     * @param subjectId 条目 ID
     */
    @GET("https://api.anitabi.cn/bangumi/{subjectId}/lite")
    suspend fun fetchSubjectParade(@Path("subjectId") subjectId: Long): ComposeParade
}
