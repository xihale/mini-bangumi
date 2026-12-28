package top.xihale.bangumi.mini.features.index.detail.page

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.index_detail_remove_related_success
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.postToast
import top.xihale.bangumi.mini.shared.core.mvi.withActionLoading
import top.xihale.bangumi.mini.shared.core.utils.toUiError
import top.xihale.bangumi.mini.shared.data.model.request.list.index.ListIndexRelatedParam
import top.xihale.bangumi.mini.shared.data.repository.IndexRepository
import org.jetbrains.compose.resources.getString
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun koinIndexDetailPageViewModel(param: ListIndexRelatedParam): IndexDetailPageViewModel {
    return koinViewModel(
        key = param.uniqueKey,
        parameters = { parametersOf(param) }
    )
}

/**
 * 目录详情关联内容分页 ViewModel。
 *
 * @param param 分页请求参数
 * @param indexRepository 目录数据仓储
 */
class IndexDetailPageViewModel(
    private val param: ListIndexRelatedParam,
    private val indexRepository: IndexRepository,
) : BaseViewModel<IndexDetailPageState, Any, IndexDetailPageEvent>() {
    private val indexRelatedPager = indexRepository.fetchIndexRelatePager(param)

    val indexRelated = indexRelatedPager.flow.cachedIn(viewModelScope)

    override fun initBaseState(): UiState<IndexDetailPageState> = UiState(createInitialState())

    override fun createInitialState(): IndexDetailPageState {
        return IndexDetailPageState(type = param.type)
    }

    override fun onEvent(event: IndexDetailPageEvent) {
        when (event) {
            is IndexDetailPageEvent.OnRemoveRelated -> onRemoveRelated(event.relatedId, event.onRemoved)
        }
    }

    private fun onRemoveRelated(relatedId: Long, onRemoved: () -> Unit) = intent {
        withActionLoading {
            indexRepository.submitDeleteIndexRelated(indexId = param.indexId, relatedId = relatedId)
        }.onFailure {
            postToast { it.toUiError().resolve() }
        }.onSuccess {
            indexRelatedPager.removeById(relatedId)
            postToast { getString(Res.string.index_detail_remove_related_success) }
            onRemoved()
        }
    }
}

/**
 * 目录详情分页事件。
 */
sealed interface IndexDetailPageEvent {
    /**
     * 移除目录中的一条关联内容。
     *
     * @param relatedId 关联记录 ID
     * @param onRemoved 移除成功后的回调
     */
    data class OnRemoveRelated(
        val relatedId: Long,
        val onRemoved: () -> Unit = {},
    ) : IndexDetailPageEvent
}