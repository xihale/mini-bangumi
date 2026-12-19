package top.xihale.bangumi.mini.features.tag.detail.business

import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * [TagDetailEvent]
 *
 * @author why
 * @since 2025/1/12
 */
sealed class TagDetailEvent {
    sealed class UI : TagDetailEvent() {
        data object OnNavUp : UI()
        data class OnNavScreen(val screen: Screen) : UI()
    }

    sealed class Action : TagDetailEvent() {
        data class OnRefresh(val loading: Boolean) : Action()
    }
}