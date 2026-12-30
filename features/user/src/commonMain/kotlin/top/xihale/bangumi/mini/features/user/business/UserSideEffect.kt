package top.xihale.bangumi.mini.features.user.business

import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject

/**
 * [UserSideEffect]
 *
 * @author why
 * @since 2025/1/12
 */
sealed class UserSideEffect {
    /**
     * 新私信发送成功后通知界面关闭撰写面板。
     */
    data object OnPmSent : UserSideEffect()

    /**
     * 本人收藏卡片行内进度推进至最终话/章/卷后打开预选为“看过/读过”的收藏完成确认弹窗。
     *
     * @param subject 已完成最终进度的条目数据。
     */
    data class OpenCompletionDialog(val subject: ComposeSubject) : UserSideEffect()
}