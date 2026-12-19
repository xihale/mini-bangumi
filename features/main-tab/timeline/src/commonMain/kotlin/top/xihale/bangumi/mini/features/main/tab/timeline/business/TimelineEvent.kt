package top.xihale.bangumi.mini.features.main.tab.timeline.business

import top.xihale.bangumi.mini.shared.core.types.TimelineTab
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * [TimelineEvent]
 *
 * @author why
 * @since 2025/1/12
 */
sealed class TimelineEvent {
    sealed class UI : TimelineEvent() {
        data object OnNavUp : UI()
        data class OnNavScreen(val screen: Screen) : UI()
    }

    sealed class Action : TimelineEvent() {
        data class OnRefresh(val loading: Boolean) : Action()
        data class OnChangeTimeline(@TimelineTab val mode: Int) : Action()
    }
}