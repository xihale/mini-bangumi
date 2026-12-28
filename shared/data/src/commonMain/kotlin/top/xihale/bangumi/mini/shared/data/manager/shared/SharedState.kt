package top.xihale.bangumi.mini.shared.data.manager.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeSetting
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeUnRead
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.model.response.chore.ComposeAppRelease

/**
 * [SharedState]
 *
 * @author why
 * @since 2025/1/15
 */
@Immutable
data class SharedState(
    val user: ComposeUser = ComposeUser.Empty,
    val settings: ComposeSetting = ComposeSetting.Default,
    val appRelease: ComposeAppRelease = ComposeAppRelease.Empty,
    val isCheckingAppRelease: Boolean = false,
    val unread: ComposeUnRead = ComposeUnRead.Empty,
) {
    val isLogin get() = user != ComposeUser.Empty
}

@Composable
fun currentUser() = LocalSharedState.current.user

@Composable
fun currentLogin() = LocalSharedState.current.isLogin
