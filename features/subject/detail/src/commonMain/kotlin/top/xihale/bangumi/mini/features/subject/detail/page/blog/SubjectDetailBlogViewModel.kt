package top.xihale.bangumi.mini.features.subject.detail.page.blog

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.types.PublishPostType
import top.xihale.bangumi.mini.shared.core.types.list.ListBlogType
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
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
 * @param personalStateStore 全局个人状态事件存储，用于监听日志发布成功事件。
 */
class SubjectDetailBlogViewModel(
    private val subjectId: Long,
    blogRepository: BlogRepository,
    private val personalStateStore: PersonalStateStore,
) : BaseViewModel<Any, Any, Any>() {

    private val blogController = blogRepository.fetchBlogPager(
        ListBlogParam(
            type = ListBlogType.SUBJECT_RELATED,
            subjectId = subjectId,
        ),
    )

    internal val blogs = blogController.flow.cachedIn(viewModelScope)

    init {
        viewModelScope.launch {
            personalStateStore.publishSuccess
                .filter {
                    it.type == PublishPostType.BLOG &&
                        it.publishAttachId.toLongOrNull() == subjectId
                }
                .collect {
                    blogController.refresh()
                }
        }
    }

    override fun createInitialState() = Unit

    override fun onEvent(event: Any) = Unit
}
