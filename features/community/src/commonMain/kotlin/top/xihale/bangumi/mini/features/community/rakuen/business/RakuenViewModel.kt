package top.xihale.bangumi.mini.features.community.rakuen.business

import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.reduceData

/**
 * 超展开社区聚合页 ViewModel，管理小组话题筛选模式与频道日志筛选状态。
 */
class RakuenViewModel : BaseViewModel<RakuenState, RakuenSideEffect, RakuenEvent.Action>() {
    override fun createInitialState(): RakuenState = RakuenState()

    override fun onEvent(event: RakuenEvent.Action) {
        when (event) {
            is RakuenEvent.Action.OnSelectGroupTopicFilter -> {
                intent {
                    if (state.data.selectedGroupTopicFilter == event.filter) return@intent
                    reduceData { state.copy(selectedGroupTopicFilter = event.filter) }
                }
            }

            is RakuenEvent.Action.OnSelectBlogSubjectType -> {
                intent {
                    if (state.data.selectedBlogSubjectType == event.subjectType) return@intent
                    reduceData { state.copy(selectedBlogSubjectType = event.subjectType) }
                }
            }
        }
    }
}
