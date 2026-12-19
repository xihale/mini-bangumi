package top.xihale.bangumi.mini.features.notification.business

import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * [NotificationSideEffect]
 *
 * @author why
 * @since 2025/1/12
 */
sealed class NotificationSideEffect {
    data class OnNavScreen(val screen: Screen) : NotificationSideEffect()

    data object OnRefreshNotificationCount : NotificationSideEffect()
}