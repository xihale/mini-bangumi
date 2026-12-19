package top.xihale.bangumi.mini.features.search.result.business

import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.data.model.request.list.index.IndexSearchBody
import top.xihale.bangumi.mini.shared.data.model.request.list.mono.MonoSearchBody
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectSearchBody
import top.xihale.bangumi.mini.shared.data.model.request.list.tag.TagSearchBody
import top.xihale.bangumi.mini.shared.data.model.request.list.topic.TopicSearchBody
import top.xihale.bangumi.mini.shared.data.model.ui.PageUI
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * [SearchResultEvent]
 *
 * @author why
 * @since 2025/1/12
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
        data class OnUpdateSearchMonoParam(val body: MonoSearchBody, @field:MonoType val type: Int) : Action()
        data class OnUpdateSearchTopicParam(val body: TopicSearchBody) : Action()
        data class OnUpdateSearchIndexParam(val body: IndexSearchBody) : Action()
        data class OnUpdateSearchTagParam(val body: TagSearchBody) : Action()
    }
}