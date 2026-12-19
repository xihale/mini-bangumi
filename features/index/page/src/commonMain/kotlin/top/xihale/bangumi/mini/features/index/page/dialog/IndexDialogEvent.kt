package top.xihale.bangumi.mini.features.index.page.dialog

import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * [IndexDialogEvent]
 *
 * @author why
 * @since 2025/1/12
 */
sealed class IndexDialogEvent {
    sealed class UI : IndexDialogEvent() {
        data class OnNavScreen(val screen: Screen) : UI()
    }

    sealed class Action : IndexDialogEvent() {
        data class OnRefresh(val loading: Boolean) : Action()
        data object OnRefreshCollection : Action()

        data class OnSaveToCollection(
            val indexId: Long,
            val comment: String = "",
        ) : Action()

        data class OnCreateIndex(
            val title: String,
            val desc: String,
            val isPrivate: Boolean,
        ) : Action()
    }
}