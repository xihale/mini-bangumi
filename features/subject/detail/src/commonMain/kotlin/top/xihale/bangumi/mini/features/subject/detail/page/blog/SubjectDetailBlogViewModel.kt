package top.xihale.bangumi.mini.features.subject.detail.page.blog

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.types.list.ListBlogType
import top.xihale.bangumi.mini.shared.data.model.request.list.blog.ListBlogParam
import top.xihale.bangumi.mini.shared.data.repository.BlogRepository

/**
 * 按条目 ID 获取或复用 [SubjectDetailBlogViewModel] 实例。
 *
 * @param subjectId 条目 ID。
 */
@Composable
fun koinSubjectDetailBlogViewModel(subjectId: Long): SubjectDetailBlogViewModel {
    return koinViewModel(
        key = subjectId.toString(),
        parameters = { parametersOf(subjectId) },
    )
}

/**
 * 条目详情长评（日志）列表 ViewModel。
 *
 * @param subjectId 条目 ID。
 * @param blogRepository 日志数据仓库。
 */
class SubjectDetailBlogViewModel(
    subjectId: Long,
    blogRepository: BlogRepository,
) : BaseViewModel<Any, Any, Any>() {

    private val blogController = blogRepository.fetchBlogPager(
        ListBlogParam(
            type = ListBlogType.SUBJECT_RELATED,
            subjectId = subjectId,
        ),
    )

    internal val blogs = blogController.flow.cachedIn(viewModelScope)

    override fun createInitialState() = Unit

    override fun onEvent(event: Any) = Unit
}
