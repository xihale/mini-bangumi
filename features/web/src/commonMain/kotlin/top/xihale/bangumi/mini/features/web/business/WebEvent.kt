package top.xihale.bangumi.mini.features.web.business

import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * [WebEvent]
 *
 * @author why
 * @since 2025/1/12
 */
sealed class WebEvent {
    sealed class UI : WebEvent() {
        data object OnNavUp : UI()
        data class OnNavScreen(val screen: Screen) : UI()
    }

    sealed class Action : WebEvent() {
        data class OnRefresh(val loading: Boolean) : Action()
        data object OnReload : Action()
        data class OnPageStarted(val url: String) : Action()
        data class OnLoadError(val error: WebLoadError) : Action()
        data class OnHandleProtocol(val url: String) : Action()
        data class OnTitleChange(val title: String?) : Action()
        data class OnUrlChange(val url: String) : Action()
        data class OnSyncWebCookieToApiStorge(val url: String) : Action()
    }
}
