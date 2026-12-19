package top.xihale.bangumi.mini.features.index.page.page

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.model.request.list.index.ListIndexParam
import top.xihale.bangumi.mini.shared.data.repository.IndexRepository
import top.xihale.bangumi.mini.shared.data.repository.datasource.bindIndexPersonalState
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun koinIndexPageViewModel(param: ListIndexParam): IndexPageViewModel {
    return koinViewModel(
        key = param.uniqueKey,
        parameters = { parametersOf(param) }
    )
}

/**
 * 目录分页列表 ViewModel，订阅全局目录更新与删除事件保持各列表实时同步。
 *
 * @param indexRepository 目录数据仓储
 * @param personalStateStore 全局个人状态存储
 * @param param 分页查询参数
 */
class IndexPageViewModel(
    indexRepository: IndexRepository,
    personalStateStore: PersonalStateStore,
    param: ListIndexParam,
) : ViewModel() {
    private val indexPager = indexRepository.fetchIndexPager(param)
    val index = indexPager.flow.cachedIn(viewModelScope)

    init {
        indexPager.bindIndexPersonalState(viewModelScope, personalStateStore)
    }
}
