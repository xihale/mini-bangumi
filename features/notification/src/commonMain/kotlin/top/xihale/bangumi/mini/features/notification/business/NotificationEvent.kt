package top.xihale.bangumi.mini.features.notification.business

import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeNotice
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * [NotificationEvent]
 *
 * @author why
 * @since 2025/1/12
 */
sealed class NotificationEvent {
    sealed class UI : NotificationEvent() {
        data object OnNavUp : UI()
        data class OnNavScreen(val screen: Screen) : UI()
    }

    sealed class Action : NotificationEvent() {
        data class OnClickItem(val item: ComposeNotice) : Action()
        data class OnRefresh(val loading: Boolean) : Action()
        data class OnMarkRead(val item: ComposeNotice, val showLoading: Boolean = true) : Action()
        data object OnMarkAllRead : Action()
        data class OnAgreeFriendRequest(val item: ComposeNotice) : Action()
    }
}