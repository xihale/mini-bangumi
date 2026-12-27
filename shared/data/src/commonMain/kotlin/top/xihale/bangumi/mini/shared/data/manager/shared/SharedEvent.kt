package top.xihale.bangumi.mini.shared.data.manager.shared

/**
 * [SharedEvent]
 *
 * @author why
 * @since 2025/1/15
 */
sealed class SharedEvent {
    data class OnRefresh(val loading: Boolean) : SharedEvent()

    data object OnShowAppUpdate : SharedEvent()

    /**
     * 当前登录会话已过期并被自动清理，需要提示用户重新登录。
     */
    data object OnSessionExpired : SharedEvent()
}
