package top.xihale.bangumi.mini.features.user.business

import top.xihale.bangumi.mini.features.user.collection.ZenCollectionAction
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * 用户主页 UI 与业务事件集合。
 */
sealed class UserEvent {
    sealed class UI : UserEvent() {
        data object OnNavUp : UI()
        data class OnNavScreen(val screen: Screen) : UI()
    }

    sealed class Action : UserEvent() {
        data class OnRefresh(val loading: Boolean) : Action()
        data class OnChangeSubjectTypeFilter(@field:SubjectType val type: Int) : Action()
        data class OnCollectionAction(val action: ZenCollectionAction) : Action()
        data object OnAddFriend : Action()
        data object OnRemoveFriend : Action()
        data object OnBlockUser : Action()
        data object OnUnblockUser : Action()
        data object OnRetryRelationship : Action()
        data class OnSendPrivateMessage(val title: String, val body: String) : Action()
        /**
         * 切换到统计标签页时按需懒加载用户评分分布统计。
         */
        data object OnLoadRatingStats : Action()
    }
}
