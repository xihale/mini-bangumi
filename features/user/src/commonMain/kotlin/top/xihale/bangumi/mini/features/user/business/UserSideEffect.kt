package top.xihale.bangumi.mini.features.user.business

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
}