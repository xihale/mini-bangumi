package top.xihale.bangumi.mini.features.community.group.browser.business

import top.xihale.bangumi.mini.shared.data.model.emnu.GroupFilterMode
import top.xihale.bangumi.mini.shared.data.model.emnu.GroupSortType
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * 小组目录浏览页事件定义。
 */
sealed interface GroupBrowserEvent {
    /**
     * 页面导航等 UI 事件。
     */
    sealed interface UI : GroupBrowserEvent {
        /**
         * 返回上一级页面。
         */
        data object OnNavUp : UI

        /**
         * 跳转至目标路由。
         *
         * @param screen 目标页面路由键。
         */
        data class OnNavScreen(val screen: Screen) : UI
    }

    /**
     * 业务筛选动作事件。
     */
    sealed interface Action : GroupBrowserEvent {
        /**
         * 切换小组筛选模式。
         *
         * @param mode 目标筛选模式。
         */
        data class OnSelectMode(val mode: GroupFilterMode) : Action

        /**
         * 切换小组排序方式。
         *
         * @param sort 目标排序方式，见 [GroupSortType]。
         */
        data class OnSelectSort(@field:GroupSortType val sort: String) : Action
    }
}
