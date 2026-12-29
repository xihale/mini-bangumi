package top.xihale.bangumi.mini.shared.ui.component.action

import io.ktor.http.Url
import kotlinx.collections.immutable.persistentListOf
import top.xihale.bangumi.mini.shared.core.types.BgmPathType
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.ProfileMenu
import top.xihale.bangumi.mini.shared.core.types.SubjectDetailTab
import top.xihale.bangumi.mini.shared.core.types.SubjectSortBrowserType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.core.utils.toUrl
import top.xihale.bangumi.mini.shared.data.constant.WebConstant
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectBrowserBody
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * Bangumi 链接路由解析结果。
 */
internal sealed interface BgmLinkRouteResult {
    /**
     * 命中原生页面目标。
     *
     * @param screen 目标原生路由页面。
     */
    data class Native(val screen: Screen) : BgmLinkRouteResult

    /**
     * 需要回退到网页承载的目标。
     *
     * @param url 规范化后的目标网页地址。
     */
    data class Web(val url: String) : BgmLinkRouteResult

    /**
     * 空链接或非法链接，不触发任何导航。
     */
    data object Invalid : BgmLinkRouteResult
}

/**
 * 无状态的 Bangumi 链接分段路由器。
 *
 * 严格按照规范化 URL 的路径分段数量与分段值匹配原生页面目标，
 * 避免子串匹配和末段截取导致的误路由与 ID 为 0 问题。
 */
internal object BgmLinkRouter {
    private val handleHosts = setOf("bgm.tv", "bangumi.tv", "chii.in")

    private const val CATEGORY_ANIME = "anime"
    private const val CATEGORY_BOOK = "book"
    private const val CATEGORY_MUSIC = "music"
    private const val CATEGORY_GAME = "game"
    private const val CATEGORY_REAL = "real"

    private const val SUB_PATH_CHARACTERS = "characters"
    private const val SUB_PATH_PERSONS = "persons"
    private const val SUB_PATH_REVIEWS = "reviews"
    private const val SUB_PATH_BOARD = "board"
    private const val SUB_PATH_COMMENTS = "comments"
    private const val SUB_PATH_INDEX = "index"
    private const val SUB_PATH_STATS = "stats"

    /**
     * 解析原始 Bangumi 链接或相对路径，返回对应的原生目标、网页回退目标或无效结果。
     *
     * @param rawLink 原始链接或相对路径字符串。
     * @return 解析后的路由结果 [BgmLinkRouteResult]。
     */
    fun resolve(rawLink: String): BgmLinkRouteResult {
        val url = parseNormalizedUrl(rawLink) ?: return BgmLinkRouteResult.Invalid
        val normalizedUrl = url.toString()

        if (url.host.lowercase() !in handleHosts) {
            return BgmLinkRouteResult.Web(normalizedUrl)
        }

        val segments = url.segments.filter { it.isNotEmpty() }
        val nativeScreen = resolveNativeScreen(segments)
        return if (nativeScreen != null) {
            BgmLinkRouteResult.Native(nativeScreen)
        } else {
            BgmLinkRouteResult.Web(normalizedUrl)
        }
    }

    /**
     * 规范化并安全解析 URL，防止空串或非法链接抛出未捕获异常。
     *
     * @param rawLink 原始链接或相对路径字符串。
     * @return 解析成功返回 [Url]，空串或解析失败返回 `null`。
     */
    private fun parseNormalizedUrl(rawLink: String): Url? {
        val trimmed = rawLink.trim()
        if (trimmed.isEmpty()) return null

        val normalized = when {
            trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true) -> {
                val afterScheme = trimmed.substringAfter("://")
                if (afterScheme.isBlank() || afterScheme.startsWith("/")) return null
                trimmed
            }
            trimmed.startsWith("//") -> {
                val afterSlashes = trimmed.removePrefix("//")
                if (afterSlashes.isBlank() || afterSlashes.startsWith("/")) return null
                "https:$trimmed"
            }
            trimmed.contains("://") -> trimmed
            else -> WebConstant.URL_BASE_WEB + trimmed.trimStart('/')
        }

        return try {
            normalized.toUrl().takeIf { isValidHost(it.host) }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * 校验解析后的主机名是否合法，拦截空白字符或未闭合的 IPv6 括号等畸形主机名。
     *
     * @param host URL 解析得到的主机名。
     * @return 主机名合法返回 `true`，否则返回 `false`。
     */
    private fun isValidHost(host: String): Boolean {
        if (host.isBlank()) return false
        if (host.any { it.isWhitespace() }) return false
        if (host.startsWith("[") != host.endsWith("]")) return false
        return true
    }

    /**
     * 按路径分段精确匹配原生页面目标。
     *
     * @param segments 已解码且去除空分段的 URL 路径分段列表。
     * @return 命中原生路由时返回对应 [Screen]，否则返回 `null`。
     */
    private fun resolveNativeScreen(segments: List<String>): Screen? {
        return when (segments.size) {
            2 -> resolveTwoSegmentRoute(segments[0], segments[1])
            3 -> resolveThreeSegmentRoute(segments[0], segments[1], segments[2])
            else -> null
        }
    }

    /**
     * 匹配 2 段路径的原生目标。
     *
     * @param first 第一段路径。
     * @param second 第二段路径。
     * @return 命中原生路由时返回对应 [Screen]，否则返回 `null`。
     */
    private fun resolveTwoSegmentRoute(first: String, second: String): Screen? {
        return when (first) {
            BgmPathType.TYPE_SUBJECT -> second.toPositiveLongOrNull()?.let { Screen.SubjectDetail(it) }
            BgmPathType.TYPE_CHARACTER -> second.toPositiveLongOrNull()?.let { Screen.MonoDetail(it, MonoType.CHARACTER) }
            BgmPathType.TYPE_PERSON -> second.toPositiveLongOrNull()?.let { Screen.MonoDetail(it, MonoType.PERSON) }
            BgmPathType.TYPE_USER -> second.takeIf { it.isNotBlank() }?.let { Screen.UserDetail(it) }
            BgmPathType.TYPE_INDEX -> second.toPositiveLongOrNull()?.let { Screen.IndexDetail(it) }
            BgmPathType.TYPE_GROUP -> second.takeIf { it.isNotBlank() }?.let { Screen.GroupDetail(it) }
            BgmPathType.TYPE_EP -> second.toPositiveLongOrNull()?.let { Screen.EpisodeDetail(it) }
            BgmPathType.TYPE_BLOG -> second.toPositiveLongOrNull()?.let { Screen.BlogDetail(it) }
            else -> {
                if (second == BgmPathType.TYPE_SEARCH_TAG) {
                    parseSubjectType(first)?.let { Screen.TagDetail(it) }
                } else {
                    null
                }
            }
        }
    }

    /**
     * 匹配 3 段路径的原生目标。
     *
     * @param first 第一段路径。
     * @param second 第二段路径。
     * @param third 第三段路径。
     * @return 命中原生路由时返回对应 [Screen]，否则返回 `null`。
     */
    private fun resolveThreeSegmentRoute(first: String, second: String, third: String): Screen? {
        return when {
            first == BgmPathType.TYPE_GROUP && second == BgmPathType.TYPE_TOPIC -> {
                third.toPositiveLongOrNull()?.let { Screen.TopicDetail(it, TopicType.TYPE_GROUP) }
            }
            first == BgmPathType.TYPE_SUBJECT && second == BgmPathType.TYPE_TOPIC -> {
                third.toPositiveLongOrNull()?.let { Screen.TopicDetail(it, TopicType.TYPE_SUBJECT) }
            }
            first == BgmPathType.TYPE_SUBJECT && second == BgmPathType.TYPE_EP -> {
                third.toPositiveLongOrNull()?.let { Screen.EpisodeDetail(it) }
            }
            first == BgmPathType.TYPE_SUBJECT -> {
                val subjectId = second.toPositiveLongOrNull() ?: return null
                val tab = parseSubjectDetailTab(third) ?: return null
                Screen.SubjectDetail(subjectId = subjectId, selectedTab = tab)
            }
            first == BgmPathType.TYPE_USER && second.isNotBlank() -> {
                val tab = parseUserProfileTab(third) ?: return null
                Screen.UserDetail(username = second, tab = tab)
            }
            second == BgmPathType.TYPE_SEARCH_TAG && third.isNotBlank() -> {
                val subjectType = parseSubjectType(first) ?: return null
                Screen.SubjectBrowser(
                    body = SubjectBrowserBody(
                        subjectType = subjectType,
                        sort = SubjectSortBrowserType.COLLECTS,
                        tags = persistentListOf(third),
                    )
                )
            }
            else -> null
        }
    }

    /**
     * 将路径中的条目分类分段解析为 [SubjectType]。
     *
     * @param segment 分类路径分段（如 `anime`、`book`、`music`、`game`、`real`）。
     * @return 对应的 [SubjectType] 常量，不支持时返回 `null`。
     */
    @SubjectType
    private fun parseSubjectType(segment: String): Int? {
        return when (segment.lowercase()) {
            CATEGORY_ANIME -> SubjectType.ANIME
            CATEGORY_BOOK -> SubjectType.BOOK
            CATEGORY_MUSIC -> SubjectType.MUSIC
            CATEGORY_GAME -> SubjectType.GAME
            CATEGORY_REAL -> SubjectType.REAL
            else -> null
        }
    }

    /**
     * 将条目子路径分段解析为 [SubjectDetailTab]。
     *
     * @param segment 条目子路径分段。
     * @return 对应的 [SubjectDetailTab] 常量，不支持时返回 `null`。
     */
    @SubjectDetailTab
    private fun parseSubjectDetailTab(segment: String): Int? {
        return when (segment) {
            SUB_PATH_CHARACTERS -> SubjectDetailTab.CHARACTER
            SUB_PATH_PERSONS -> SubjectDetailTab.PERSON
            SUB_PATH_REVIEWS -> SubjectDetailTab.BLOG
            SUB_PATH_BOARD -> SubjectDetailTab.TOPIC
            SUB_PATH_COMMENTS -> SubjectDetailTab.RANT
            SUB_PATH_INDEX -> SubjectDetailTab.INDEX
            SUB_PATH_STATS -> SubjectDetailTab.CHART
            else -> null
        }
    }

    /**
     * 将用户子路径分段解析为 [ProfileMenu]。
     *
     * @param segment 用户子路径分段。
     * @return 对应的 [ProfileMenu] 常量，不支持时返回 `null`。
     */
    @ProfileMenu
    private fun parseUserProfileTab(segment: String): Int? {
        return when (segment) {
            BgmPathType.TYPE_TIMELINE -> ProfileMenu.TIMELINE
            BgmPathType.TYPE_FRIEND -> ProfileMenu.FRIEND
            else -> null
        }
    }

    /**
     * 将字符串解析为严格大于 0 的正整数 ID。
     *
     * @return 正整数 ID，非法或非正值时返回 `null`。
     */
    private fun String.toPositiveLongOrNull(): Long? {
        return toLongOrNull()?.takeIf { it > 0L }
    }
}
