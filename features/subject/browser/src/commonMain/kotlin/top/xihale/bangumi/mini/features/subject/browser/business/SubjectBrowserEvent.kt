package top.xihale.bangumi.mini.features.subject.browser.business

import top.xihale.bangumi.mini.shared.core.types.CollectionViewMode
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectBrowserBody
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * 条目浏览页事件定义。
 */
sealed class SubjectBrowserEvent {
    sealed class UI : SubjectBrowserEvent() {
        data object OnNavUp : UI()
        data class OnNavScreen(val screen: Screen) : UI()
    }

    sealed class Action : SubjectBrowserEvent() {
        data class OnRefresh(val loading: Boolean) : Action()
        data class OnUpdateBrowserSubjectParam(val body: SubjectBrowserBody) : Action()
        data object OnChangeLayoutMode : Action()

        /**
         * 切换列表视图模式。
         *
         * @param viewMode 目标视图模式，取值见 [CollectionViewMode]
         */
        data class OnUpdateViewMode(@field:CollectionViewMode val viewMode: Int) : Action()

        /**
         * 更新条目元数据展示开关。
         *
         * @param showRank 是否显示排名
         * @param showScore 是否显示评分
         * @param showDate 是否显示日期
         * @param showComment 是否显示吐槽/简介预览
         * @param showTags 是否显示标签
         */
        data class OnUpdateDisplayOptions(
            val showRank: Boolean,
            val showScore: Boolean,
            val showDate: Boolean,
            val showComment: Boolean,
            val showTags: Boolean,
        ) : Action()

        /**
         * 一并应用筛选条件、视图模式与显示开关并持久化缓存。
         *
         * @param body 更新后的浏览查询参数
         * @param viewMode 目标视图模式，取值见 [CollectionViewMode]
         * @param showRank 是否显示排名
         * @param showScore 是否显示评分
         * @param showDate 是否显示日期
         * @param showComment 是否显示吐槽/简介预览
         * @param showTags 是否显示标签
         */
        data class OnApplyPreferences(
            val body: SubjectBrowserBody,
            @field:CollectionViewMode val viewMode: Int,
            val showRank: Boolean,
            val showScore: Boolean,
            val showDate: Boolean,
            val showComment: Boolean,
            val showTags: Boolean,
        ) : Action()
    }
}