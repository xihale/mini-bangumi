package top.xihale.bangumi.mini.features.community.group.browser.business

import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.reduceData

/**
 * 小组目录浏览页 ViewModel，管理小组过滤模式与排序方式状态。
 */
class GroupBrowserViewModel :
    BaseViewModel<GroupBrowserState, GroupBrowserSideEffect, GroupBrowserEvent.Action>() {
    override fun createInitialState(): GroupBrowserState = GroupBrowserState()

    override fun onEvent(event: GroupBrowserEvent.Action) {
        when (event) {
            is GroupBrowserEvent.Action.OnSelectMode -> {
                intent {
                    if (state.data.selectedMode == event.mode) return@intent
                    reduceData { state.copy(selectedMode = event.mode) }
                }
            }

            is GroupBrowserEvent.Action.OnSelectSort -> {
                intent {
                    if (state.data.selectedSort == event.sort) return@intent
                    reduceData { state.copy(selectedSort = event.sort) }
                }
            }
        }
    }
}
