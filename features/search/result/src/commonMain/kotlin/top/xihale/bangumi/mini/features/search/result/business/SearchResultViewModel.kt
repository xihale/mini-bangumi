package top.xihale.bangumi.mini.features.search.result.business

import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_character
import top.xihale.bangumi.mini.core_resource.resources.global_index
import top.xihale.bangumi.mini.core_resource.resources.global_person
import top.xihale.bangumi.mini.core_resource.resources.global_sort_bookmark
import top.xihale.bangumi.mini.core_resource.resources.global_sort_match
import top.xihale.bangumi.mini.core_resource.resources.global_sort_rank
import top.xihale.bangumi.mini.core_resource.resources.global_sort_rating
import top.xihale.bangumi.mini.core_resource.resources.global_subject
import top.xihale.bangumi.mini.core_resource.resources.global_tag
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.types.CollectionViewMode
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.SearchType
import top.xihale.bangumi.mini.shared.core.types.SubjectSortSearchType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.list.ListIndexType
import top.xihale.bangumi.mini.shared.core.types.list.ListMonoType
import top.xihale.bangumi.mini.shared.core.types.list.ListSubjectType
import top.xihale.bangumi.mini.shared.core.types.list.ListTagType
import top.xihale.bangumi.mini.shared.core.types.list.ListTopicType
import top.xihale.bangumi.mini.shared.data.model.request.list.index.IndexSearchBody
import top.xihale.bangumi.mini.shared.data.model.request.list.index.ListIndexParam
import top.xihale.bangumi.mini.shared.data.model.request.list.mono.ListMonoParam
import top.xihale.bangumi.mini.shared.data.model.request.list.mono.MonoSearchBody
import top.xihale.bangumi.mini.shared.data.model.request.list.mono.MonoSearchFilter
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.ListSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectSearchBody
import top.xihale.bangumi.mini.shared.data.model.request.list.tag.ListTagParam
import top.xihale.bangumi.mini.shared.data.model.request.list.tag.TagSearchBody
import top.xihale.bangumi.mini.shared.data.model.request.list.topic.ListTopicParam
import top.xihale.bangumi.mini.shared.data.model.request.list.topic.TopicSearchBody
import top.xihale.bangumi.mini.shared.data.model.ui.PageUI
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import kotlinx.collections.immutable.persistentListOf

/**
 * [SearchResultViewModel]
 *
 * @author why
 * @since 2025/1/12
 */
class SearchResultViewModel(
    private val args: Screen.SearchResult,
) : BaseViewModel<SearchResultState, SearchResultSideEffect, SearchResultEvent.Action>() {
    override fun createInitialState() = SearchResultState(
        query = args.query,
        tabs = persistentListOf(
            ComposeTextTab(SearchType.SUBJECT, Res.string.global_subject),
            ComposeTextTab(SearchType.CHARACTER, Res.string.global_character),
            ComposeTextTab(SearchType.PERSON, Res.string.global_person),
            ComposeTextTab(SearchType.INDEX, Res.string.global_index),
            ComposeTextTab(SearchType.TAG, Res.string.global_tag),
        ),
        filterSubjectSort = persistentListOf(
            ComposeTextTab(SubjectSortSearchType.MATCH, Res.string.global_sort_match),
            ComposeTextTab(SubjectSortSearchType.RANK, Res.string.global_sort_rank),
            ComposeTextTab(SubjectSortSearchType.SCORE, Res.string.global_sort_rating),
            ComposeTextTab(SubjectSortSearchType.COLLECTS, Res.string.global_sort_bookmark),
        ),
        subjectParam = ListSubjectParam(
            type = ListSubjectType.SEARCH,
            search = SubjectSearchBody(
                keyword = args.query,
                filter = SubjectSearchBody.SubjectSearchFilter(
                    type = persistentListOf(SubjectType.ANIME),
                    nsfw = true
                )
            )
        ),
        characterParam = ListMonoParam(
            type = ListMonoType.SEARCH_CHARACTER,
            search = MonoSearchBody(
                keyword = args.query,
                filter = MonoSearchFilter(nsfw = true)
            )
        ),
        personParam = ListMonoParam(
            type = ListMonoType.SEARCH_PERSON,
            search = MonoSearchBody(
                keyword = args.query,
                filter = MonoSearchFilter(career = persistentListOf())
            )
        ),
        topicParam = ListTopicParam(
            type = ListTopicType.SEARCH,
            search = TopicSearchBody(
                keyword = args.query,
                exact = false,
                order = "time_date"
            )
        ),
        indexParam = ListIndexParam(
            type = ListIndexType.SEARCH,
            search = IndexSearchBody(
                keyword = args.query,
                exact = false,
                order = "updated_at"
            )
        ),
        tagParam = ListTagParam(
            type = ListTagType.SEARCH,
            search = TagSearchBody(
                keyword = args.query,
                subjectType = SubjectType.ANIME
            )
        )
    )

    override fun onEvent(event: SearchResultEvent.Action) {
        when (event) {
            is SearchResultEvent.Action.OnRefresh -> refresh(event.loading)
            is SearchResultEvent.Action.OnUpdateLayout -> onUpdateLayout(event.ui)
            is SearchResultEvent.Action.OnUpdateSearchSubjectParam -> onUpdateSearchSubjectParam(event.body)
            is SearchResultEvent.Action.OnUpdateSubjectViewMode -> onUpdateSubjectViewMode(event.viewMode)
            is SearchResultEvent.Action.OnApplySubjectPreferences -> onApplySubjectPreferences(event)
            is SearchResultEvent.Action.OnUpdateSearchMonoParam -> onUpdateSearchCharacterParam(event.body, event.type)
            is SearchResultEvent.Action.OnUpdateSearchTopicParam -> onUpdateSearchTopicParam(event.body)
            is SearchResultEvent.Action.OnUpdateSearchIndexParam -> onUpdateSearchIndexParam(event.body)
            is SearchResultEvent.Action.OnUpdateSearchTagParam -> onUpdateSearchTagParam(event.body)
        }
    }

    private fun onUpdateLayout(ui: PageUI) = intent {
        reduceData {
            state.copy(
                subjectParam = state.subjectParam.copy(ui = ui),
                characterParam = state.characterParam.copy(ui = ui),
                personParam = state.personParam.copy(ui = ui),
                topicParam = state.topicParam.copy(ui = ui)
            )
        }
    }

    private fun onUpdateSearchCharacterParam(body: MonoSearchBody, @MonoType type: Int) = intent {
        if (type == MonoType.CHARACTER) {
            reduceData { state.copy(characterParam = state.characterParam.copy(search = body)) }
        } else {
            reduceData { state.copy(personParam = state.personParam.copy(search = body)) }
        }
    }

    private fun onUpdateSearchTagParam(body: TagSearchBody) = intent {
        reduceData { state.copy(tagParam = state.tagParam.copy(search = body)) }
    }


    private fun onUpdateSearchIndexParam(body: IndexSearchBody) = intent {
        reduceData { state.copy(indexParam = state.indexParam.copy(search = body)) }
    }

    private fun onUpdateSearchTopicParam(body: TopicSearchBody) = intent {
        reduceData { state.copy(topicParam = state.topicParam.copy(search = body)) }
    }

    private fun onUpdateSearchSubjectParam(body: SubjectSearchBody) = intent {
        reduceData { state.copy(subjectParam = state.subjectParam.copy(search = body)) }
    }

    private fun onUpdateSubjectViewMode(@CollectionViewMode viewMode: Int) = intent {
        reduceData { state.copy(subjectViewMode = viewMode) }
    }

    private fun onApplySubjectPreferences(event: SearchResultEvent.Action.OnApplySubjectPreferences) = intent {
        reduceData {
            state.copy(
                subjectParam = state.subjectParam.copy(search = event.body),
                subjectViewMode = event.viewMode,
                showSubjectRank = event.showRank,
                showSubjectScore = event.showScore,
                showSubjectDate = event.showDate,
                showSubjectComment = event.showComment,
                showSubjectTags = event.showTags,
            )
        }
    }
}