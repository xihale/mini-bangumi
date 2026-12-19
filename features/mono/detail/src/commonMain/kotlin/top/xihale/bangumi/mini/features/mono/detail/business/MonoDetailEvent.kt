package top.xihale.bangumi.mini.features.mono.detail.business

import top.xihale.bangumi.mini.shared.core.types.MonoDetailTab
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.ComposeReaction
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * [MonoDetailEvent]
 *
 * @author why
 * @since 2025/1/12
 */
sealed class MonoDetailEvent {
    sealed class UI : MonoDetailEvent() {
        data object OnNavUp : UI()
        data class OnNavScreen(val screen: Screen) : UI()
        data class OnSelectedPageType(@field:MonoDetailTab val page: Int) : UI()
    }

    sealed class Action : MonoDetailEvent() {
        data class OnRefresh(val loading: Boolean) : Action()
        data object OnToggleBookmarkMono : Action()

        data class OnReactionClick(val comment: ComposeReply, val reaction: ComposeReaction) : Action()
    }
}