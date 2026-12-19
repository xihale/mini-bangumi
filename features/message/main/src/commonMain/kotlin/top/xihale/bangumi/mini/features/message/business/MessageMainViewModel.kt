package top.xihale.bangumi.mini.features.message.business

import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_friend
import top.xihale.bangumi.mini.core_resource.resources.global_inbox
import top.xihale.bangumi.mini.features.message.TAB_FRIEND
import top.xihale.bangumi.mini.features.message.TAB_INBOX
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.data.repository.UserRepository
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import kotlinx.collections.immutable.persistentListOf

/**
 * [MessageMainViewModel]
 *
 * @author why
 * @since 2025/1/12
 */
class MessageMainViewModel(
    userRepository: UserRepository,
) : BaseViewModel<MessageMainState, MessageMainSideEffect, MessageMainEvent.Action>() {

    private val messageInboxPager = userRepository.fetchUserPmConversationPager()

    val messageInbox = messageInboxPager.flow.cachedIn(viewModelScope)

    override fun createInitialState() = MessageMainState(
        tabs = persistentListOf(
            ComposeTextTab(TAB_INBOX, Res.string.global_inbox),
            ComposeTextTab(TAB_FRIEND, Res.string.global_friend),
        )
    )

    override fun onEvent(event: MessageMainEvent.Action) {
        when (event) {
            is MessageMainEvent.Action.OnRefresh -> refresh(event.loading)
        }
    }
}