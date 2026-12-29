package top.xihale.bangumi.mini.features.notification.business

import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.notification_no_data
import top.xihale.bangumi.mini.shared.core.exception.UiMessageException
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.postEffect
import top.xihale.bangumi.mini.shared.core.mvi.postToast
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.mvi.reduceError
import top.xihale.bangumi.mini.shared.core.mvi.withActionLoading
import top.xihale.bangumi.mini.shared.core.types.NoticeType
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.core.utils.UiError
import top.xihale.bangumi.mini.shared.core.utils.toUiError
import top.xihale.bangumi.mini.shared.data.constant.WebConstant
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeNotice
import top.xihale.bangumi.mini.shared.data.repository.UserRepository
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlinx.collections.immutable.toPersistentList
import org.orbitmvi.orbit.syntax.Syntax

/**
 * [NotificationViewModel]
 *
 * @author why
 * @since 2025/1/12
 */
class NotificationViewModel(
    private val userRepository: UserRepository,
) : BaseViewModel<NotificationState, NotificationSideEffect, NotificationEvent.Action>() {
    override fun initBaseState(): UiState<NotificationState> = initBaseLoadingState()

    override fun createInitialState() = NotificationState(
        pageUrl = WebConstant.URL_BASE_WEB + "notify/all"
    )

    override fun onEvent(event: NotificationEvent.Action) {
        when (event) {
            is NotificationEvent.Action.OnRefresh -> refresh(event.loading)
            is NotificationEvent.Action.OnMarkRead -> onMarkRead(event.item, event.showLoading)
            is NotificationEvent.Action.OnAgreeFriendRequest -> onAgreeFriendRequest(event.item)
            is NotificationEvent.Action.OnClickItem -> onClickItem(event.item)
        }
    }

    override suspend fun Syntax<UiState<NotificationState>, UiSideEffect<NotificationSideEffect>>.refreshSync() {
        userRepository.fetchUserNotify(null)
            .mapCatching { it.ifEmpty { throw UiMessageException(UiError.Resource(Res.string.notification_no_data)) } }
            .onFailure { reduceError { it } }
            .onSuccess { reduceData { state.copy(notifications = it.toPersistentList()) } }
    }

    private fun onClickItem(item: ComposeNotice) = intent {
        val screen = when (item.type) {
            // 小组
            NoticeType.GROUP_TOPIC_REPLY -> Screen.Empty
            NoticeType.GROUP_TOPIC_AT -> Screen.Empty
            NoticeType.GROUP_POST_REPLY -> Screen.Empty

            // 日志
            NoticeType.BLOG_REPLY -> Screen.Empty
            NoticeType.BLOG_POST_REPLY -> Screen.Empty

            // 角色
            NoticeType.CHARACTER_TOPIC_REPLY -> Screen.Empty
            NoticeType.CHARACTER_POST_REPLY -> Screen.Empty
            NoticeType.CHARACTER_POST_AT -> Screen.Empty

            // 人物
            NoticeType.PERSON_POST_REPLY -> Screen.Empty
            NoticeType.PERSON_POST_AT -> Screen.Empty

            // 条目
            NoticeType.SUBJECT_TOPIC_REPLY -> Screen.Empty
            NoticeType.SUBJECT_TOPIC_AT -> Screen.Empty
            NoticeType.SUBJECT_POST_REPLY -> Screen.Empty

            // 目录
            NoticeType.INDEX_REPLY -> Screen.Empty
            NoticeType.INDEX_POST_REPLY -> Screen.Empty

            // 章节
            NoticeType.EP_POST_REPLY -> Screen.Empty
            NoticeType.EP_POST_AT -> Screen.Empty

            // 时间线的吐槽
            NoticeType.TIMELINE_SAY_REPLY -> Screen.Empty
            NoticeType.TIMELINE_SAY_AT -> Screen.Empty

            // 好友
            NoticeType.REQUEST_FRIEND -> Screen.Empty
            NoticeType.ACCEPT_FRIEND -> Screen.Empty

            // 条目修订
            NoticeType.SUBJECT_PATCH_ACCEPTED -> Screen.Empty
            NoticeType.SUBJECT_PATCH_REJECTED -> Screen.Empty
            NoticeType.SUBJECT_PATCH_EXPIRED -> Screen.Empty
            NoticeType.SUBJECT_PATCH_REPLY -> Screen.Empty

            // 章节修订
            NoticeType.EPISODE_PATCH_ACCEPTED -> Screen.Empty
            NoticeType.EPISODE_PATCH_REJECTED -> Screen.Empty
            NoticeType.EPISODE_PATCH_EXPIRED -> Screen.Empty
            NoticeType.EPISODE_PATCH_REPLY -> Screen.Empty

            // 角色修订
            NoticeType.CHARACTER_PATCH_ACCEPTED -> Screen.Empty
            NoticeType.CHARACTER_PATCH_REJECTED -> Screen.Empty
            NoticeType.CHARACTER_PATCH_EXPIRED -> Screen.Empty
            NoticeType.CHARACTER_PATCH_REPLY -> Screen.Empty

            // 人物修订
            NoticeType.PERSON_PATCH_ACCEPTED -> Screen.Empty
            NoticeType.PERSON_PATCH_REJECTED -> Screen.Empty
            NoticeType.PERSON_PATCH_EXPIRED -> Screen.Empty
            NoticeType.PERSON_PATCH_REPLY -> Screen.Empty

            else -> Screen.Empty
        }

        if (screen != Screen.Empty) {
            postEffect { NotificationSideEffect.OnNavScreen(screen) }
        }
    }

    private fun onAgreeFriendRequest(item: ComposeNotice) = intent {
        withActionLoading {
            userRepository.submitMarkNotificationRead(item.id)
                .mapCatching { userRepository.fetchUserNotify(null).getOrThrow() }
        }.onFailure {
            postToast { it.toUiError().resolve() }
        }.onSuccess {
            reduceData { state.copy(notifications = it.toPersistentList()) }
            postEffect { NotificationSideEffect.OnRefreshNotificationCount }
        }
    }

    private fun onMarkRead(item: ComposeNotice, showLoading: Boolean) = intent {
        withActionLoading(enable = showLoading) {
            userRepository.submitMarkNotificationRead(item.id)
                .mapCatching { userRepository.fetchUserNotify(null).getOrThrow() }
        }.onFailure {
            postToast { it.toUiError().resolve() }
        }.onSuccess {
            reduceData { state.copy(notifications = it.toPersistentList()) }
            postEffect { NotificationSideEffect.OnRefreshNotificationCount }
        }
    }
}