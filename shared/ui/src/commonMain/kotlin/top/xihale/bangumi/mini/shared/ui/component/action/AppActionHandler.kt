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

    fun openBgmLink(titleLink: String, jumpWeb: Boolean = true): Boolean {
        debugLog { "Handle Url: $titleLink" }

        val trimmedLink = titleLink.trim()
        val url = if (trimmedLink.startsWith("http", true)) {
            trimmedLink.toUrl()
        } else {
            (WebConstant.URL_BASE_WEB + trimmedLink.trimStart('/')).toUrl()
        }
        val pathSegments = url.encodedPath
            .split('/')
            .filter { it.isNotBlank() }
        val id = trimmedLink.substringAfterLast("/")
            .substringBefore("#")
            .substringBefore("?")

        val longId = id.toLongValue()

        // 无法处理的 URL 直接跳转内置浏览器
        if (!handleHosts.contains(url.host)) {
            if (jumpWeb) {
                onNavScreen(Screen.Web(url.toString()))
                return true
            }
            return false
        }

        when {
            // 章节讨论
            isEpisodePath(pathSegments) -> {
                if (jumpWeb) {
                    onNavScreen(Screen.Web(url.toString()))
                    return true
                }
                return false
            }
            // 话题
            trimmedLink.contains(BgmPathType.TYPE_TOPIC) -> {
                onNavScreen(Screen.Web(url.toString()))
                return true
            }
            // 日志
            trimmedLink.contains(BgmPathType.TYPE_BLOG) -> {
                onNavScreen(Screen.Web(url.toString()))
                return true
            }
            // 标签
            trimmedLink.contains(BgmPathType.TYPE_SEARCH_TAG) -> {
                onNavScreen(Screen.TagDetail())
                return true
            }
            // 虚拟角色
            trimmedLink.contains(BgmPathType.TYPE_CHARACTER) -> {
                onNavScreen(Screen.MonoDetail(longId, MonoType.CHARACTER))
                return true
            }
            // 现实人物
            trimmedLink.contains(BgmPathType.TYPE_PERSON) -> {
                onNavScreen(Screen.MonoDetail(longId, MonoType.PERSON))
                return true
            }
            // 用户
            trimmedLink.contains(BgmPathType.TYPE_USER) -> {
                onNavScreen(Screen.UserDetail(id))
                return true
            }
            // 条目
            trimmedLink.contains(BgmPathType.TYPE_SUBJECT) -> {
                when {
                    // 章节详情
                    pathSegments.contains(BgmPathType.TYPE_EP) -> {
                        if (jumpWeb) {
                            onNavScreen(Screen.Web(url.toString()))
                            return true
                        }
                        return false
                    }
                    // 条目详情
                    else -> {
                        onNavScreen(Screen.SubjectDetail(longId))
                        return true
                    }
                }
            }
            // 小组
            trimmedLink.contains(BgmPathType.TYPE_GROUP) -> {
                onNavScreen(Screen.Web(url.toString()))
                return true
            }
            // 目录
            trimmedLink.contains(BgmPathType.TYPE_INDEX) -> {
                onNavScreen(Screen.IndexDetail(longId))
                return true
            }
        }

        return false
    }

    /**
     * 判断解析后的路径分段是否为有效的顶级剧集讨论路径（`/ep/<id>`）。
     *
     * @param pathSegments 规范化后的 URL 路径分段列表。
     */
    private fun isEpisodePath(pathSegments: List<String>): Boolean {
        if (pathSegments.size < 2 || pathSegments.first() != BgmPathType.TYPE_EP) {
            return false
        }
        return (pathSegments[1].toLongOrNull() ?: 0L) > 0L
    }

    internal fun registerScreenRouter(currentOnNavScreen: (Screen) -> Unit) {
        onNavScreen = currentOnNavScreen
    }

    internal fun unRegisterScreenRouter() {
        onNavScreen = EmptyAppActionHandlerScreenRouter
    }
}