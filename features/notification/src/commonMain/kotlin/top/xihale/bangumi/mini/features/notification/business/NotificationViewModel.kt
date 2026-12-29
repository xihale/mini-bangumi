package top.xihale.bangumi.mini.features.notification.business

import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.postEffect
import top.xihale.bangumi.mini.shared.core.mvi.postToast
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.mvi.reduceError
import top.xihale.bangumi.mini.shared.core.mvi.withActionLoading
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.NoticeType
import top.xihale.bangumi.mini.shared.core.types.TopicType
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
            is NotificationEvent.Action.OnMarkAllRead -> onMarkAllRead()
            is NotificationEvent.Action.OnAgreeFriendRequest -> onAgreeFriendRequest(event.item)
            is NotificationEvent.Action.OnClickItem -> onClickItem(event.item)
        }
    }

    override suspend fun Syntax<UiState<NotificationState>, UiSideEffect<NotificationSideEffect>>.refreshSync() {
        userRepository.fetchUserNotify(null)
            .onFailure { reduceError { it } }
            .onSuccess { reduceData { state.copy(notifications = it.toPersistentList()) } }
    }

    private fun onClickItem(item: ComposeNotice) = intent {
        val screen = resolveNotificationScreen(item)
        if (screen != Screen.Empty) {
            postEffect { NotificationSideEffect.OnNavScreen(screen) }
        }
    }

    private fun onMarkAllRead() = intent {
        withActionLoading {
            userRepository.submitMarkAllNotificationRead()
                .mapCatching { userRepository.fetchUserNotify(null).getOrThrow() }
        }.onFailure {
            postToast { it.toUiError().resolve() }
        }.onSuccess {
            reduceData { state.copy(notifications = it.toPersistentList()) }
            postEffect { NotificationSideEffect.OnRefreshNotificationCount }
        }
    }

    private fun onAgreeFriendRequest(item: ComposeNotice) = intent {
        if (item.sender.username.isBlank()) return@intent

        withActionLoading {
            userRepository.submitAddFriend(item.sender.username)
                .mapCatching { userRepository.submitMarkNotificationRead(item.id).getOrThrow() }
                .mapCatching { userRepository.fetchUserNotify(null).getOrThrow() }
        }.onFailure {
            postToast { it.toUiError().resolve() }
        }.onSuccess {
            reduceData { state.copy(notifications = it.toPersistentList()) }
            postEffect { NotificationSideEffect.OnRefreshNotificationCount }
        }
    }

    private fun onMarkRead(item: ComposeNotice, showLoading: Boolean) = intent {
        if (!item.unread) return@intent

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

/**
 * 判断点击通知卡片时是否应自动标记为已读。
 * 好友请求通知需保留未读状态与“同意/忽略”操作按钮，直到用户显式操作。
 *
 * @param item 通知条目。
 */
internal fun shouldAutoMarkReadOnCardClick(item: ComposeNotice): Boolean {
    return item.unread && item.type != NoticeType.REQUEST_FRIEND
}

/**
 * 根据通知类型与关联标识解析目标导航页面。
 *
 * @param item 通知条目。
 */
internal fun resolveNotificationScreen(item: ComposeNotice): Screen {
    val notifyAllWeb = Screen.Web("${WebConstant.URL_BASE_WEB}notify/all")
    return when (item.type) {
        // 小组
        NoticeType.GROUP_TOPIC_REPLY,
        NoticeType.GROUP_TOPIC_AT,
        NoticeType.GROUP_POST_REPLY -> {
            if (item.mainID > 0) Screen.TopicDetail(item.mainID, TopicType.TYPE_GROUP) else Screen.Empty
        }

        // 条目
        NoticeType.SUBJECT_TOPIC_REPLY,
        NoticeType.SUBJECT_TOPIC_AT,
        NoticeType.SUBJECT_POST_REPLY -> {
            if (item.mainID > 0) Screen.TopicDetail(item.mainID, TopicType.TYPE_SUBJECT) else Screen.Empty
        }

        // 日志
        NoticeType.BLOG_REPLY,
        NoticeType.BLOG_POST_REPLY,
        NoticeType.BLOG_POST_AT -> {
            if (item.mainID > 0) Screen.BlogDetail(item.mainID) else Screen.Empty
        }

        // 章节
        NoticeType.EP_POST_REPLY,
        NoticeType.EP_POST_AT -> {
            if (item.mainID > 0) Screen.EpisodeDetail(item.mainID) else Screen.Empty
        }

        // 角色
        NoticeType.CHARACTER_TOPIC_REPLY,
        NoticeType.CHARACTER_POST_REPLY,
        NoticeType.CHARACTER_POST_AT -> {
            if (item.mainID > 0) Screen.MonoDetail(item.mainID, MonoType.CHARACTER) else Screen.Empty
        }

        // 人物
        NoticeType.PERSON_POST_REPLY,
        NoticeType.PERSON_POST_AT -> {
            if (item.mainID > 0) Screen.MonoDetail(item.mainID, MonoType.PERSON) else Screen.Empty
        }

        // 目录
        NoticeType.INDEX_REPLY,
        NoticeType.INDEX_POST_REPLY -> {
            if (item.mainID > 0) Screen.IndexDetail(item.mainID) else Screen.Empty
        }

        // 好友
        NoticeType.REQUEST_FRIEND,
        NoticeType.ACCEPT_FRIEND -> {
            if (item.sender.username.isNotBlank()) Screen.UserDetail(item.sender.username) else Screen.Empty
        }

        // 时间线的吐槽
        NoticeType.TIMELINE_SAY_REPLY,
        NoticeType.TIMELINE_SAY_AT -> {
            if (item.sender.username.isNotBlank() && item.mainID > 0) {
                Screen.Web("${WebConstant.URL_BASE_WEB}user/${item.sender.username}/timeline/status/${item.mainID}")
            } else {
                notifyAllWeb
            }
        }

        // 条目修订
        NoticeType.SUBJECT_PATCH_ACCEPTED,
        NoticeType.SUBJECT_PATCH_REJECTED,
        NoticeType.SUBJECT_PATCH_EXPIRED,
        NoticeType.SUBJECT_PATCH_REPLY,
        // 章节修订
        NoticeType.EPISODE_PATCH_ACCEPTED,
        NoticeType.EPISODE_PATCH_REJECTED,
        NoticeType.EPISODE_PATCH_EXPIRED,
        NoticeType.EPISODE_PATCH_REPLY,
        // 角色修订
        NoticeType.CHARACTER_PATCH_ACCEPTED,
        NoticeType.CHARACTER_PATCH_REJECTED,
        NoticeType.CHARACTER_PATCH_EXPIRED,
        NoticeType.CHARACTER_PATCH_REPLY,
        // 人物修订
        NoticeType.PERSON_PATCH_ACCEPTED,
        NoticeType.PERSON_PATCH_REJECTED,
        NoticeType.PERSON_PATCH_EXPIRED,
        NoticeType.PERSON_PATCH_REPLY -> notifyAllWeb

        else -> notifyAllWeb
    }
}