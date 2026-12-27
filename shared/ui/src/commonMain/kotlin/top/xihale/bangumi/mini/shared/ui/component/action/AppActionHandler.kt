@file:Suppress("SpellCheckingInspection")

package top.xihale.bangumi.mini.shared.ui.component.action

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import top.xihale.bangumi.mini.shared.core.types.BgmPathType
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.core.utils.debugLog
import top.xihale.bangumi.mini.shared.core.utils.toLongValue
import top.xihale.bangumi.mini.shared.core.utils.toUrl
import top.xihale.bangumi.mini.shared.data.constant.WebConstant
import top.xihale.bangumi.mini.shared.libnative.component.ActionHandler
import top.xihale.bangumi.mini.shared.libnative.component.EmptyActionHandler
import top.xihale.bangumi.mini.shared.libnative.component.rememberActionHandler
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import io.github.vinceglb.filekit.PlatformFile
import kotlinx.collections.immutable.persistentListOf

/**
 * 默认空实现
 */
private val EmptyAppActionHandler = AppActionHandler(EmptyActionHandler)
private val EmptyAppActionHandlerScreenRouter: ((Screen) -> Unit) = {}

val LocalActionHandler = staticCompositionLocalOf { EmptyAppActionHandler }

@Composable
fun rememberAppActionHandler(onNavScreen: (Screen) -> Unit): AppActionHandler {
    val currentOnNavScreen by rememberUpdatedState(onNavScreen)
    val actionHandler = rememberActionHandler()
    val handler = remember(actionHandler, currentOnNavScreen) { AppActionHandler(actionHandler) }

    DisposableEffect(handler, currentOnNavScreen) {
        handler.registerScreenRouter(currentOnNavScreen)
        onDispose {
            handler.unRegisterScreenRouter()
        }
    }
    return handler
}

@Stable
class AppActionHandler(val actionHandler: ActionHandler) {
    private var onNavScreen: (Screen) -> Unit = EmptyAppActionHandlerScreenRouter

    private val handleHosts = persistentListOf("bgm.tv", "bangumi.tv", "chii.in")

    fun openInBrowser(link: String) = actionHandler.openInBrowser(link)

    fun copyContent(content: String) = actionHandler.copyContent(content)

    fun shareContent(content: String) = actionHandler.shareContent(content)

    fun shareImage(file: PlatformFile) = actionHandler.shareImage(file)

    fun openImage(url: String) = onNavScreen.invoke(Screen.PreviewMain(url))

    fun openImages(urls: List<String>, index: Int = 0) = onNavScreen.invoke(Screen.PreviewMain(index, urls))

    fun openVideo(url: String, headers: Map<String, String> = emptyMap()) =
        actionHandler.openInBrowser(url)

    /**
     * 处理 Bangumi 链接路由：原生支持的目标直接导航，仅网页承载的目标按 [jumpWeb] 决定新开 [Screen.Web] 或留给当前 WebView 加载。
     *
     * @param titleLink 目标链接或相对路径
     * @param jumpWeb 是否允许为网页目标新开 [Screen.Web] 页面；在 WebView 内拦截时应传 `false`
     * @return 已由原生导航接管返回 `true`，交由当前 WebView 页内加载返回 `false`
     */
    fun openBgmLink(titleLink: String, jumpWeb: Boolean = true): Boolean {
        debugLog { "Handle Url: $titleLink" }

        val url = if (titleLink.startsWith("http", true)) {
            titleLink.toUrl()
        } else {
            (WebConstant.URL_BASE_WEB + titleLink.trimStart('/')).toUrl()
        }
        val segments = url.segments.filter { it.isNotBlank() }
        val id = titleLink.substringAfterLast("/")
            .substringBefore("#")
            .substringBefore("?")

        val longId = id.toLongValue()

        // 无法处理的 URL 按 jumpWeb 决定是否新开内置浏览器
        if (!handleHosts.contains(url.host)) {
            return openWebIfAllowed(url.toString(), jumpWeb)
        }

        // 优先匹配精确的社区原生路径（忽略查询参数与锚点）
        when {
            // 小组话题: /group/topic/<id>
            segments.size == 3 && segments[0] == BgmPathType.TYPE_GROUP && segments[1] == BgmPathType.TYPE_TOPIC -> {
                val topicId = segments[2].toLongValue()
                return if (topicId > 0L) {
                    onNavScreen(Screen.TopicDetail(topicId, TopicType.TYPE_GROUP))
                    true
                } else {
                    openWebIfAllowed(url.toString(), jumpWeb)
                }
            }
            // 条目话题: /subject/topic/<id>
            segments.size == 3 && segments[0] == BgmPathType.TYPE_SUBJECT && segments[1] == BgmPathType.TYPE_TOPIC -> {
                val topicId = segments[2].toLongValue()
                return if (topicId > 0L) {
                    onNavScreen(Screen.TopicDetail(topicId, TopicType.TYPE_SUBJECT))
                    true
                } else {
                    openWebIfAllowed(url.toString(), jumpWeb)
                }
            }
            // 剧集讨论: /ep/<id>
            segments.size == 2 && segments[0] == BgmPathType.TYPE_EP -> {
                val epId = segments[1].toLongValue()
                return if (epId > 0L) {
                    onNavScreen(Screen.EpisodeDetail(epId))
                    true
                } else {
                    openWebIfAllowed(url.toString(), jumpWeb)
                }
            }
            // 剧集讨论: /subject/ep/<id>
            segments.size == 3 && segments[0] == BgmPathType.TYPE_SUBJECT && segments[1] == BgmPathType.TYPE_EP -> {
                val epId = segments[2].toLongValue()
                return if (epId > 0L) {
                    onNavScreen(Screen.EpisodeDetail(epId))
                    true
                } else {
                    openWebIfAllowed(url.toString(), jumpWeb)
                }
            }
            // 日志: /blog/<id>
            segments.size == 2 && segments[0] == BgmPathType.TYPE_BLOG -> {
                val blogId = segments[1].toLongValue()
                return if (blogId > 0L) {
                    onNavScreen(Screen.BlogDetail(blogId))
                    true
                } else {
                    openWebIfAllowed(url.toString(), jumpWeb)
                }
            }
            // 小组主页: /group/<name>（子路径如 /forum、/members 等保留给 WebView）
            segments.size == 2 && segments[0] == BgmPathType.TYPE_GROUP && segments[1].isNotBlank() -> {
                onNavScreen(Screen.GroupDetail(segments[1]))
                return true
            }
        }

        when {
            // 话题
            titleLink.contains(BgmPathType.TYPE_TOPIC) -> {
                return openWebIfAllowed(url.toString(), jumpWeb)
            }
            // 日志
            titleLink.contains(BgmPathType.TYPE_BLOG) -> {
                return openWebIfAllowed(url.toString(), jumpWeb)
            }
            // 标签
            titleLink.contains(BgmPathType.TYPE_SEARCH_TAG) -> {
                onNavScreen(Screen.TagDetail())
                return true
            }
            // 虚拟角色
            titleLink.contains(BgmPathType.TYPE_CHARACTER) -> {
                onNavScreen(Screen.MonoDetail(longId, MonoType.CHARACTER))
                return true
            }
            // 现实人物
            titleLink.contains(BgmPathType.TYPE_PERSON) -> {
                onNavScreen(Screen.MonoDetail(longId, MonoType.PERSON))
                return true
            }
            // 用户
            titleLink.contains(BgmPathType.TYPE_USER) -> {
                onNavScreen(Screen.UserDetail(id))
                return true
            }
            // 条目
            titleLink.contains(BgmPathType.TYPE_SUBJECT) -> {
                return when {
                    // 章节详情
                    titleLink.contains(TopicType.TYPE_EP) -> {
                        openWebIfAllowed(url.toString(), jumpWeb)
                    }
                    // 条目详情
                    else -> {
                        onNavScreen(Screen.SubjectDetail(longId))
                        true
                    }
                }
            }
            // 小组
            titleLink.contains(BgmPathType.TYPE_GROUP) -> {
                return openWebIfAllowed(url.toString(), jumpWeb)
            }
            // 目录
            titleLink.contains(BgmPathType.TYPE_INDEX) -> {
                onNavScreen(Screen.IndexDetail(longId))
                return true
            }
        }

        return false
    }

    /**
     * 在允许跳转内置浏览器时新开 [Screen.Web]，否则交由当前 WebView 页内加载。
     *
     * @param url 目标网页地址
     * @param jumpWeb 是否允许新开 [Screen.Web] 页面
     * @return 已通过新开页面接管返回 `true`，交由当前 WebView 继续加载返回 `false`
     */
    private fun openWebIfAllowed(url: String, jumpWeb: Boolean): Boolean {
        if (!jumpWeb) return false
        onNavScreen(Screen.Web(url))
        return true
    }

    internal fun registerScreenRouter(currentOnNavScreen: (Screen) -> Unit) {
        onNavScreen = currentOnNavScreen
    }

    internal fun unRegisterScreenRouter() {
        onNavScreen = EmptyAppActionHandlerScreenRouter
    }
}