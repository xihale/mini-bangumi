package top.xihale.bangumi.mini.features.tag.page.business

import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * [TagPageEvent]
 *
 * @author why
 * @since 2025/1/12
 */
sealed class TagPageEvent {
    sealed class UI : TagPageEvent() {
        data class OnNavScreen(val screen: Screen) : UI()
    }

    sealed class Action : TagPageEvent() {
        data class OnRefresh(val loading: Boolean) : Action()
    }
}