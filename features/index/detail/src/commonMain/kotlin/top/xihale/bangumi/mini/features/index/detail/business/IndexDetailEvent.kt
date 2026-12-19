package top.xihale.bangumi.mini.features.index.detail.business

import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * [IndexDetailEvent]
 *
 * @author why
 * @since 2025/1/12
 */
sealed class IndexDetailEvent {
    sealed class UI : IndexDetailEvent() {
        data object OnNavUp : UI()
        data class OnNavScreen(val screen: Screen) : UI()
    }

    sealed class Action : IndexDetailEvent() {
        data class OnRefresh(
            val loading: Boolean,
            val broadcastUpdate: Boolean = false,
        ) : Action()

        data object OnToggleBookmarkIndex : Action()
        data object OnAppendComment : Action()
        data class OnUpdateIndex(
            val title: String,
            val desc: String,
            val isPrivate: Boolean,
        ) : Action()

        data object OnDeleteIndex : Action()
    }
}