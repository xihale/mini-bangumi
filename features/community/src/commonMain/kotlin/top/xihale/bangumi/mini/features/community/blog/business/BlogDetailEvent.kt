package top.xihale.bangumi.mini.features.community.blog.business

import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * 日志详情页事件定义，区分界面导航事件与业务动作事件。
 */
sealed class BlogDetailEvent {
    /**
     * 仅由 UI 层处理的导航事件。
     */
    sealed class UI : BlogDetailEvent() {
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
    sealed class Action : BlogDetailEvent() {
        /**
         * 刷新日志详情、评论和关联条目。
         *
         * @param loading 是否展示整页骨架加载状态。
         */
        data class OnRefresh(val loading: Boolean) : Action()

        /**
         * 发表或回复评论成功后重新拉取评论列表。
         */
        data object OnAppendComment : Action()

        /**
         * 删除当前用户发表的日志回复。
         *
         * @param commentId 目标评论 ID。
         */
        data class OnDeleteComment(val commentId: Long) : Action()
    }
}
