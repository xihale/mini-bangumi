package top.xihale.bangumi.mini.shared.data.manager.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.ViewModelStoreOwner
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.compose.viewmodel.koinViewModel
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeSetting
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeUnRead
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser

/**
 * Composition
 */
val LocalSharedViewModel = staticCompositionLocalOf<SharedViewModel> { error("No UserManager provided") }
val LocalSharedModelStoreOwner = compositionLocalOf<ViewModelStoreOwner?> { null }

/**
 * 当前登录用户状态切片。
 */
val LocalUserState = compositionLocalOf { ComposeUser.Empty }

/**
 * 当前应用设置状态切片。
 */
val LocalSettingsState = compositionLocalOf { ComposeSetting.Default }

/**
 * 当前未读消息计数状态切片。
 */
val LocalUnreadState = compositionLocalOf { ComposeUnRead.Empty }

/**
 * 当前应用版本更新状态切片。
 */
val LocalAppReleaseState = compositionLocalOf { SharedAppReleaseState() }

/**
 * 是否隐藏标题栏返回按钮
 */
val LocalHideNavIcon = compositionLocalOf { false }

@Composable
fun shareViewModel() = koinViewModel<SharedViewModel>(viewModelStoreOwner = requireNotNull(LocalSharedModelStoreOwner.current))

/**
 * 读取当前应用设置。
 */
@Composable
@ReadOnlyComposable
fun currentSettings() = LocalSettingsState.current

/**
 * 读取当前是否已登录。
 */
@Composable
@ReadOnlyComposable
fun currentIsLogin() = LocalUserState.current != ComposeUser.Empty

/**
 * 读取当前未读消息计数。
 */
@Composable
@ReadOnlyComposable
fun currentUnread() = LocalUnreadState.current

/**
 * 读取当前应用版本更新状态。
 */
@Composable
@ReadOnlyComposable
fun currentAppReleaseState() = LocalAppReleaseState.current

/**
 * 隔离订阅 [SharedState] 各领域切片并分别注入对应的 `CompositionLocal`，
 * 避免后台未读轮询或版本检查更新触发无关页面与列表项重组。
 *
 * @param stateFlow 全局共享状态流。
 * @param content 需要消费共享状态切片的子树内容。
 */
@Composable
fun SharedStateProvider(
    stateFlow: StateFlow<SharedState>,
    content: @Composable () -> Unit,
) {
    val initialState = remember(stateFlow) { stateFlow.value }
    val user by remember(stateFlow) {
        stateFlow.map { it.user }.distinctUntilChanged()
    }.collectAsState(initial = initialState.user)
    val settings by remember(stateFlow) {
        stateFlow.map { it.settings }.distinctUntilChanged()
    }.collectAsState(initial = initialState.settings)
    val unread by remember(stateFlow) {
        stateFlow.map { it.unread }.distinctUntilChanged()
    }.collectAsState(initial = initialState.unread)
    val appReleaseState by remember(stateFlow) {
        stateFlow.map {
            SharedAppReleaseState(
                appRelease = it.appRelease,
                isCheckingAppRelease = it.isCheckingAppRelease,
            )
        }.distinctUntilChanged()
    }.collectAsState(
        initial = SharedAppReleaseState(
            appRelease = initialState.appRelease,
            isCheckingAppRelease = initialState.isCheckingAppRelease,
        ),
    )

    CompositionLocalProvider(
        LocalUserState provides user,
        LocalSettingsState provides settings,
        LocalUnreadState provides unread,
        LocalAppReleaseState provides appReleaseState,
        content = content,
    )
}