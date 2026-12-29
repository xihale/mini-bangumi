package top.xihale.bangumi.mini.features.search.result.business

import top.xihale.bangumi.mini.shared.core.types.CollectionViewMode
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.data.model.request.list.index.IndexSearchBody
import top.xihale.bangumi.mini.shared.data.model.request.list.mono.MonoSearchBody
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectSearchBody
import top.xihale.bangumi.mini.shared.data.model.request.list.tag.TagSearchBody
import top.xihale.bangumi.mini.shared.data.model.request.list.topic.TopicSearchBody
import top.xihale.bangumi.mini.shared.data.model.ui.PageUI
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * 搜索结果页事件定义。
 */
sealed class SearchResultEvent {
    sealed class UI : SearchResultEvent() {
        data object OnNavUp : UI()
        data class OnNavScreen(val screen: Screen) : UI()
    }

    sealed class Action : SearchResultEvent() {
        data class OnRefresh(val loading: Boolean) : Action()
        data class OnUpdateLayout(val ui: PageUI) : Action()
        data class OnUpdateSearchSubjectParam(val body: SubjectSearchBody) : Action()

        /**
         * 切换条目搜索结果的视图模式。
         *
         * @param viewMode 目标视图模式，取值见 [CollectionViewMode]
         */
        data class OnUpdateSubjectViewMode(@field:CollectionViewMode val viewMode: Int) : Action()

        /**
         * 一并应用条目搜索筛选条件、视图模式与显示项开关。
         *
         * @param body 更新后的搜索请求体
         * @param viewMode 目标视图模式，取值见 [CollectionViewMode]
         * @param showRank 是否显示排名
         * @param showScore 是否显示评分
         * @param showDate 是否显示日期
         * @param showComment 是否显示吐槽/简介预览
         * @param showTags 是否显示标签
         */
        data class OnApplySubjectPreferences(
            val body: SubjectSearchBody,
            @field:CollectionViewMode val viewMode: Int,
            val showRank: Boolean,
            val showScore: Boolean,
            val showDate: Boolean,
            val showComment: Boolean,
            val showTags: Boolean,
        ) : Action()

        data class OnUpdateSearchMonoParam(val body: MonoSearchBody, @field:MonoType val type: Int) : Action()
        data class OnUpdateSearchTopicParam(val body: TopicSearchBody) : Action()
        data class OnUpdateSearchIndexParam(val body: IndexSearchBody) : Action()
        data class OnUpdateSearchTagParam(val body: TagSearchBody) : Action()

        /**
         * 懒加载当前关键词对应的用户精确查询结果。
         */
        data object OnLoadUser : Action()

        /**
         * 重试当前关键词对应的用户精确查询。
         */
        data object OnRetryUser : Action()
    }
}