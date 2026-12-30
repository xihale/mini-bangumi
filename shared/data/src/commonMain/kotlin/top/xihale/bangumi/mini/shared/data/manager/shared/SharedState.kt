package top.xihale.bangumi.mini.shared.data.manager.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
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

/**
 * 应用版本更新状态切片，仅包含更新发布信息与检查中状态，避免与其他全局状态耦合重组。
 *
 * @param appRelease 当前检测到的可用版本发布信息，无更新时为 [ComposeAppRelease.Empty]。
 * @param isCheckingAppRelease 是否正在执行手动更新检查。
 */
@Immutable
data class SharedAppReleaseState(
    val appRelease: ComposeAppRelease = ComposeAppRelease.Empty,
    val isCheckingAppRelease: Boolean = false,
)

/**
 * 读取当前登录用户信息。
 */
@Composable
@ReadOnlyComposable
fun currentUser() = LocalUserState.current
