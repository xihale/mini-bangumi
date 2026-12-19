package top.xihale.bangumi.mini.features.subject.detail.page.chart

import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

sealed class SubjectDetailChartEvent {
    sealed class UI : SubjectDetailChartEvent() {
        data class OnNavScreen(val screen: Screen) : UI()
    }

    sealed class Action : SubjectDetailChartEvent() {
        data class OnRefresh(val loading: Boolean) : Action()
    }
}