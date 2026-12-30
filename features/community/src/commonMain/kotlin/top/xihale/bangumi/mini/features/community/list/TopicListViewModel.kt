package top.xihale.bangumi.mini.features.community.list

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import kotlinx.coroutines.flow.Flow
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import top.xihale.bangumi.mini.shared.data.model.request.list.topic.ListTopicParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.topic.ComposeTopicDetail
import top.xihale.bangumi.mini.shared.data.repository.TopicRepository

/**
 * 按 [ListTopicParam.uniqueKey] 获取绑定分页参数的 [TopicListViewModel]。
 *
 * @param param 话题列表请求参数。
 */
@Composable
fun koinTopicListViewModel(param: ListTopicParam): TopicListViewModel {
    return koinViewModel(
        key = param.uniqueKey,
        parameters = { parametersOf(param) },
    )
}

/**
 * 可复用话题分页列表 ViewModel，支撑超展开小组话题与条目话题流。
 *
 * @param param 话题列表分页参数。
 * @param topicRepository 话题数据仓库。
 */
class TopicListViewModel(
    val param: ListTopicParam,
    topicRepository: TopicRepository,
) : ViewModel() {
    val topics: Flow<PagingData<ComposeTopicDetail>> = topicRepository
        .fetchTopicPager(param)
        .flow
        .cachedIn(viewModelScope)
}
