package top.xihale.bangumi.mini.features.tag.page.business

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.types.list.ListTagType
import top.xihale.bangumi.mini.shared.data.model.request.list.tag.ListTagParam
import top.xihale.bangumi.mini.shared.data.repository.SubjectRepository
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun koinTagPageViewModel(param: ListTagParam): TagPageViewModel {
    return koinViewModel(
        key = param.uniqueKey,
        parameters = { parametersOf(param) }
    )
}

/**
 * [TagPageViewModel]
 *
 * @author why
 * @since 2025/1/12
 */
class TagPageViewModel(
    private val param: ListTagParam,
    private val subjectRepository: SubjectRepository,
) : BaseViewModel<TagPageState, TagPageSideEffect, TagPageEvent.Action>() {
    private val tagPager = subjectRepository.fetchSubjectTagPager(param)

    val tags = tagPager.flow.cachedIn(viewModelScope)

    override fun createInitialState() = TagPageState(
        keyword = param.search.keyword,
        subjectType = if (param.type == ListTagType.SEARCH) param.search.subjectType else param.subjectType,
    )

    override fun onEvent(event: TagPageEvent.Action) {
        when (event) {
            is TagPageEvent.Action.OnRefresh -> refresh(contentLoading = event.loading)
        }
    }
}