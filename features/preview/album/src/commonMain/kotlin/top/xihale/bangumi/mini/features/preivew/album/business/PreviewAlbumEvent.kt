package top.xihale.bangumi.mini.features.preivew.album.business

import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * [PreviewAlbumEvent]
 *
 * @author why
 * @since 2025/1/12
 */
sealed class PreviewAlbumEvent {
    sealed class UI : PreviewAlbumEvent() {
        data class OnNavScreen(val screen: Screen) : UI()
    }

    sealed class Action : PreviewAlbumEvent() {
        data class OnRefresh(val loading: Boolean) : Action()
    }
}