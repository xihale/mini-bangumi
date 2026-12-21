package top.xihale.bangumi.mini.features.main.tab.profile.business

import top.xihale.bangumi.mini.features.user.collection.ZenCollectionAction
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * 个人中心 Tab 页 UI 与业务事件集合。
 */
sealed class ProfileEvent {
    sealed class UI : ProfileEvent() {
        data object OnNavUp : UI()
        data class OnNavScreen(val screen: Screen) : UI()
    }

    sealed class Action : ProfileEvent() {
        data object OnRefresh : Action()
        data object OnLogout : Action()
        data class OnCollectionAction(val action: ZenCollectionAction) : Action()
    }
}
