package top.xihale.bangumi.mini.features.community.list

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import kotlinx.coroutines.flow.Flow
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import top.xihale.bangumi.mini.shared.data.model.request.list.group.ListGroupParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeGroup
import top.xihale.bangumi.mini.shared.data.repository.GroupRepository

/**
 * 按 [ListGroupParam.uniqueKey] 获取绑定分页参数的 [GroupListViewModel]。
 *
 * @param param 小组列表请求参数。
 */
@Composable
fun koinGroupListViewModel(param: ListGroupParam): GroupListViewModel {
    return koinViewModel(
        key = param.uniqueKey,
        parameters = { parametersOf(param) },
    )
}

/**
 * 可复用小组分页列表 ViewModel，支撑小组目录浏览与用户已加入小组列表。
 *
 * @param param 小组列表分页参数。
 * @param groupRepository 小组数据仓库。
 */
class GroupListViewModel(
    val param: ListGroupParam,
    groupRepository: GroupRepository,
) : ViewModel() {
    val groups: Flow<PagingData<ComposeGroup>> = groupRepository
        .fetchGroupPager(param)
        .flow
        .cachedIn(viewModelScope)
}
