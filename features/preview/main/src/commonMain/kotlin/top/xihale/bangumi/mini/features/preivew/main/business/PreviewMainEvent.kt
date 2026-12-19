package top.xihale.bangumi.mini.features.preivew.main.business

import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * [PreviewMainEvent]
 *
 * @author why
 * @since 2025/1/12
 */
sealed class PreviewMainEvent {
    sealed class UI : PreviewMainEvent() {
        data object OnNavUp : UI()
        data class OnNavScreen(val screen: Screen) : UI()
    }

    sealed class Action : PreviewMainEvent() {
        data class OnRefresh(val loading: Boolean) : Action()
        data class OnPageSelected(val index: Int) : Action()

        data object OnSaveMedia : Action()
        data object OnShareMedia : Action()
        data object OnSetWallpaper : Action()
        data object OnCopyLink : Action()
        data object OnOpenInBrowser : Action()
    }
}

/**
 * 图片预览菜单操作标识常量。
 */
object PreviewMainMenu {
    const val SAVE = 0
    const val SHARE = 1
    const val SET_WALLPAPER = 2
    const val COPY_LINK = 3
    const val OPEN_BROWSER = 4
}