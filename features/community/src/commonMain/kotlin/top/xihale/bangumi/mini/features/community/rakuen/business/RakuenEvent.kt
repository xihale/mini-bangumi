package top.xihale.bangumi.mini.features.community.rakuen.business

import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.data.model.request.bgm.GroupTopicFilter
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * 超展开社区聚合页事件定义。
 */
sealed interface RakuenEvent {
    /**
     * 页面导航等 UI 事件。
     */
    sealed interface UI : RakuenEvent {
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
     * 业务状态变更事件。
     */
    sealed interface Action : RakuenEvent {
        /**
         * 切换小组话题筛选模式。
         *
         * @param filter 目标小组话题筛选模式，见 [GroupTopicFilter]。
         */
        data class OnSelectGroupTopicFilter(@field:GroupTopicFilter val filter: String) : Action

        /**
         * 切换全站日志频道类型。
         *
         * @param subjectType 目标条目频道类型，见 [SubjectType]。
         */
        data class OnSelectBlogSubjectType(@field:SubjectType val subjectType: Int) : Action
    }
}
