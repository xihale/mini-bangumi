package top.xihale.bangumi.mini.shared.data.constant

import top.xihale.bangumi.mini.shared.core.types.BgmPathType

/**
 * [WebConstant]
 *
 * @author why
 * @since 2025/1/14
 */
object WebConstant {
    const val APP_ID = BuildSecrets.BGM_APP_ID
    const val APP_SECRET = BuildSecrets.BGM_APP_SECRET
    const val APP_CALLBACK = BuildSecrets.BGM_APP_CALLBACK
    const val DOUBAN_API_KEY = BuildSecrets.DOUBAN_API_KEY
    const val DOUBAN_KEY = BuildSecrets.DOUBAN_KEY
    const val DOUBAN_UA = BuildSecrets.DOUBAN_UA
    const val URL_BASE_NEXT_API = "https://next.bgm.tv/"
    const val URL_BASE_APP_API = "https://api.xiaoyv.com.cn/"
    const val URL_BASE_API_DOUBAN = "https://frodo.douban.com/"
    const val URL_BASE_WEB = "https://bgm.tv/"
    const val URL_BGM_STATUS_WEB = "https://bgm-status.ry.mk/"
    const val URL_BGM_STATUS_API = "https://bgm-status.ry.mk/api/mini"
    const val URL_BGM_TURNSTILE = "https://next.bgm.tv/p1/turnstile?theme=auto&redirect_uri=bangumi://"
    const val URL_BGM_SIGN = "https://bgm.tv/signup"
    const val URL_BGM_PROXY = "https://01b8c1cd4205405eb3d1d4d9850cec7a.xiaoyv.com.cn/"
    const val URL_FORK_REPO = "https://github.com/xihale/mini-bangumi"
    const val URL_FORK_ISSUES = "$URL_FORK_REPO/issues"
    const val URL_UPSTREAM_REPO = "https://github.com/xiaoyvyv/bangumi"
    const val URL_UPSTREAM_AUTHOR = "https://github.com/xiaoyvyv"
    const val URL_GITHUB_RELEASE_LATEST = "https://api.github.com/repos/xihale/mini-bangumi/releases/latest"
    const val URL_GITHUB_RELEASE_PRE_RELEASE = "https://api.github.com/repos/xihale/mini-bangumi/releases/tags/pre-release"
    const val URL_GITHUB_RELEASES = "https://api.github.com/repos/xihale/mini-bangumi/releases?per_page=10"

    const val CLOUDFLARE_DNS_ENDPOINT_1 = "https://xwfpeb16ii.cloudflare-gateway.com/dns-query"
    const val CLOUDFLARE_DNS_ENDPOINT_2 = "${URL_BGM_PROXY}dns-query"
    const val CLOUDFLARE_BEST_IP_ENDPOINT = "https://ipdb.api.030101.xyz/?type=bestcf"
}

fun subjectImage(id: Long, type: String = "large") = "https://api.bgm.tv/v0/subjects/$id/image?type=$type"
fun userImage(username: String, type: String = "large") = "https://api.bgm.tv/v0/users/$username/avatar?type=$type"
fun blogCover(id: Long) = WebConstant.URL_BGM_PROXY + "p1/blogs/$id/cover"

/**
 * 构建剧集讨论页的网页链接，自动规范化站点末尾斜杠并在站点为空时回退至默认域名。
 *
 * @param episodeId 剧集 ID。
 * @param bgmHost 用户配置的 Bangumi 站点地址。
 */
fun episodeWebUrl(
    episodeId: Long,
    bgmHost: String = WebConstant.URL_BASE_WEB,
): String {
    val normalizedHost = bgmHost.trim()
        .trimEnd('/')
        .ifBlank { WebConstant.URL_BASE_WEB.trimEnd('/') }
    return "$normalizedHost/${BgmPathType.TYPE_EP}/$episodeId"
}
