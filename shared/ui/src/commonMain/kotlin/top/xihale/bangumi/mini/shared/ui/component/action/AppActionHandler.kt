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

    fun openBgmLink(titleLink: String, jumpWeb: Boolean = true): Boolean {
        debugLog { "Handle Url: $titleLink" }

        val url = if (titleLink.startsWith("http", true)) titleLink.toUrl() else (WebConstant.URL_BASE_WEB + titleLink).toUrl()
        val id = titleLink.substringAfterLast("/")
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
            // 话题
            titleLink.contains(BgmPathType.TYPE_TOPIC) -> {
                onNavScreen(Screen.Web(url.toString()))
                return true
            }
            // 日志
            titleLink.contains(BgmPathType.TYPE_BLOG) -> {
                onNavScreen(Screen.Web(url.toString()))
                return true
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
                when {
                    // 章节详情
                    titleLink.contains(TopicType.TYPE_EP) -> {
                        onNavScreen(Screen.Web(url.toString()))
                    }
                    // 条目详情
                    else -> onNavScreen(Screen.SubjectDetail(longId))
                }
                return true
            }
            // 小组
            titleLink.contains(BgmPathType.TYPE_GROUP) -> {
                onNavScreen(Screen.Web(url.toString()))
                return true
            }
            // 目录
            titleLink.contains(BgmPathType.TYPE_INDEX) -> {
                onNavScreen(Screen.IndexDetail(longId))
                return true
            }
        }

        return false
    }

    internal fun registerScreenRouter(currentOnNavScreen: (Screen) -> Unit) {
        onNavScreen = currentOnNavScreen
    }

    internal fun unRegisterScreenRouter() {
        onNavScreen = EmptyAppActionHandlerScreenRouter
    }
}