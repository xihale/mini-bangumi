package top.xihale.bangumi.mini.shared.core.utils


/**
 * Image size semantic variants
 *
 * Approx max edge (px):
 * - GRID      ~100   (grid / tiny thumb)
 * - S         ~200   (default cover)
 * - M         ~400   (detail page)
 * - L         ~800   (large preview)
 * - XL        ~1200  (high resolution)
 * - ORIGINAL
 */
enum class BgmImageVariant {
    GRID,
    S,
    M,
    L,
    XL,
    ORIGINAL
}

private val removeResizeRegex = "/lain.bgm.tv/r/\\d+".toRegex()
private val removeResizeXRegex = "/lain.bgm.tv/r/\\d+x\\d+".toRegex()
private val removeModeRegex = "/pic/(.*?)/[gcsml]/".toRegex()
private val apiUserAvatarRegex = "^https://api\\.bgm\\.tv/v0/users/[^/?#]+/avatar$".toRegex()
private val apiSubjectImageRegex = "^https://api\\.bgm\\.tv/v0/subjects/[^/?#]+/image$".toRegex()
private val queryTypeParamRegex = "(^|&)type=[^&]*".toRegex()

/**
 * 图片连接变体
 *
 * 人像格子可以用这个，会识别头部 https://lain.bgm.tv/pic/crt/g/
 *
 * - https://lain.bgm.tv/pic/cover/l/3f/22/523141_ifKkU.jpg
 * - https://lain.bgm.tv/pic/crt/l/28/e5/181459_crt_a8ITi.jpg
 * - https://lain.bgm.tv/pic/crt/g/28/e5/181459_crt_a8ITi.jpg
 * - https://api.bgm.tv/v0/users/sai/avatar?type=medium
 * - https://api.bgm.tv/v0/subjects/1/image?type=small
 *
 * @param variant 目标尺寸变体。
 */
fun String.bgmImageUrl(variant: BgmImageVariant = BgmImageVariant.S): String {
    if (isBlank()) return this
    if (contains("lain.bgm.tv")) {
        val url = replace("http://", "https://")
            .substringBeforeLast("?")
            .replace(removeResizeXRegex, "/lain.bgm.tv")
            .replace(removeResizeRegex, "/lain.bgm.tv")
            .replace(removeModeRegex, "/pic/$1/l/")

        return when (variant) {
            BgmImageVariant.GRID -> if (contains("crt")) url.replace("/l/", "/g/") else url.replace("/pic/", "/r/100/pic/")
            BgmImageVariant.S -> url.replace("/pic/", "/r/200/pic/")
            BgmImageVariant.M -> url.replace("/pic/", "/r/400/pic/")
            BgmImageVariant.L -> url.replace("/pic/", "/r/800/pic/")
            BgmImageVariant.XL -> url.replace("/pic/", "/r/1200/pic/")
            BgmImageVariant.ORIGINAL -> url
        }
    }
    if (contains("api.bgm.tv")) {
        return rewriteApiBgmImageUrl(variant)
    }
    return this
}

/**
 * 重写 `api.bgm.tv` 用户头像与条目封面重定向地址的 `type` 查询参数。
 *
 * @param variant 目标尺寸变体。
 */
private fun String.rewriteApiBgmImageUrl(variant: BgmImageVariant): String {
    val normalized = replace("http://", "https://")
    val fragmentIndex = normalized.indexOf('#')
    val beforeFragment = if (fragmentIndex >= 0) normalized.substring(0, fragmentIndex) else normalized
    val fragment = if (fragmentIndex >= 0) normalized.substring(fragmentIndex) else ""

    val queryIndex = beforeFragment.indexOf('?')
    val baseUrl = if (queryIndex >= 0) beforeFragment.substring(0, queryIndex) else beforeFragment
    val query = if (queryIndex >= 0) beforeFragment.substring(queryIndex + 1) else ""

    val targetType = when {
        apiUserAvatarRegex.matches(baseUrl) -> when (variant) {
            BgmImageVariant.GRID -> "small"
            BgmImageVariant.S,
            BgmImageVariant.M -> "medium"
            BgmImageVariant.L,
            BgmImageVariant.XL,
            BgmImageVariant.ORIGINAL -> "large"
        }

        apiSubjectImageRegex.matches(baseUrl) -> when (variant) {
            BgmImageVariant.GRID -> "grid"
            BgmImageVariant.S -> "small"
            BgmImageVariant.M -> "common"
            BgmImageVariant.L -> "medium"
            BgmImageVariant.XL,
            BgmImageVariant.ORIGINAL -> "large"
        }

        else -> return this
    }

    val updatedQuery = when {
        query.isEmpty() -> "type=$targetType"
        queryTypeParamRegex.containsMatchIn(query) -> query.replace(queryTypeParamRegex, "$1type=$targetType")
        else -> "$query&type=$targetType"
    }
    return "$baseUrl?$updatedQuery$fragment"
}

