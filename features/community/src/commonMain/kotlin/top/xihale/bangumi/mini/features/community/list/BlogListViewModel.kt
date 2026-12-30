package top.xihale.bangumi.mini.features.community.list

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import kotlinx.coroutines.flow.Flow
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import top.xihale.bangumi.mini.shared.data.model.request.list.blog.ListBlogParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeBlogDisplay
import top.xihale.bangumi.mini.shared.data.repository.BlogRepository

/**
 * 按 [ListBlogParam.uniqueKey] 获取绑定分页参数的 [BlogListViewModel]。
 *
 * @param param 日志列表请求参数。
 */
@Composable
fun koinBlogListViewModel(param: ListBlogParam): BlogListViewModel {
    return koinViewModel(
        key = param.uniqueKey,
        parameters = { parametersOf(param) },
    )
}

/**
 * 可复用日志分页列表 ViewModel，支撑超展开全站频道日志、用户主页日志与个人中心日志。
 *
 * @param param 日志列表分页参数。
 * @param blogRepository 日志数据仓库。
 */
class BlogListViewModel(
    val param: ListBlogParam,
    blogRepository: BlogRepository,
) : ViewModel() {
    val blogs: Flow<PagingData<ComposeBlogDisplay>> = blogRepository
        .fetchBlogPager(param)
        .flow
        .cachedIn(viewModelScope)
}
