package top.xihale.bangumi.mini.features.mono.page.business

import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * [MonoPageEvent]
 *
 * @author why
 * @since 2025/1/12
 */
sealed class MonoPageEvent {
    sealed class UI : MonoPageEvent() {
        data object OnNavUp : UI()
        data class OnNavScreen(val screen: Screen) : UI()
    }

    sealed class Action : MonoPageEvent() {
        data class OnRefresh(val loading: Boolean) : Action()
    }
}