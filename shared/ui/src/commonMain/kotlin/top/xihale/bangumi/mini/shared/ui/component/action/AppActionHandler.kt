@file:Suppress("SpellCheckingInspection")

package top.xihale.bangumi.mini.shared.ui.component.action

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import top.xihale.bangumi.mini.shared.core.utils.debugLog
import top.xihale.bangumi.mini.shared.libnative.component.ActionHandler
import top.xihale.bangumi.mini.shared.libnative.component.EmptyActionHandler
import top.xihale.bangumi.mini.shared.libnative.component.rememberActionHandler
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import io.github.vinceglb.filekit.PlatformFile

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
     * @return 已由原生导航接管返回 `true`，交由当前 WebView 页内加载或链接无效时返回 `false`
     */
    fun openBgmLink(titleLink: String, jumpWeb: Boolean = true): Boolean {
        debugLog { "Handle Url: $titleLink" }

        return when (val route = BgmLinkRouter.resolve(titleLink)) {
            is BgmLinkRouteResult.Native -> {
                onNavScreen(route.screen)
                true
            }
            is BgmLinkRouteResult.Web -> openWebIfAllowed(route.url, jumpWeb)
            BgmLinkRouteResult.Invalid -> false
        }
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