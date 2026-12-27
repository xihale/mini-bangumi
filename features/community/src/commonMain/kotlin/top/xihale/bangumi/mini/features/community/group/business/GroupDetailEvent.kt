package top.xihale.bangumi.mini.features.community.group.business

import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * 小组详情页事件定义，区分界面导航事件与业务动作事件。
 */
sealed class GroupDetailEvent {
    /**
     * 仅由 UI 层处理的导航事件。
     */
    sealed class UI : GroupDetailEvent() {
        /**
         * 返回上一级页面。
         */
        data object OnNavUp : UI()

        /**
         * 跳转到指定目标页面。
         *
         * @param screen 目标页面路由键。
         */
        data class OnNavScreen(val screen: Screen) : UI()
    }

    /**
     * 交由 ViewModel 处理的业务动作事件。
     */
    sealed class Action : GroupDetailEvent() {
        /**
         * 刷新小组详情与话题列表。
         *
         * @param loading 是否展示整页骨架加载状态。
         */
        data class OnRefresh(val loading: Boolean) : Action()

        /**
         * 切换当前用户对小组的加入或退出状态。
         */
        data object OnToggleMembership : Action()
    }
}
