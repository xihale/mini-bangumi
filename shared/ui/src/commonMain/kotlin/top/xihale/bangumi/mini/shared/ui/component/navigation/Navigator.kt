package top.xihale.bangumi.mini.shared.ui.component.navigation

import androidx.compose.animation.core.AnimationConstants
import androidx.compose.runtime.Stable
import androidx.compose.runtime.snapshots.Snapshot
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import top.xihale.bangumi.mini.shared.core.utils.debugLog
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.libnative.System
import kotlinx.serialization.Serializable
import org.koin.mp.KoinPlatform
import kotlin.time.Clock

@Serializable
enum class LaunchMode {
    DEFAULT,
    SINGLE_TASK,
    SINGLE_TOP,
}

@Serializable
sealed interface StackAction {
    @Serializable
    data object None : StackAction

    @Serializable
    data object ClearAll : StackAction

    @Serializable
    data class PopUpTo(
        val destination: NavKey,
        val inclusive: Boolean = false
    ) : StackAction
}

@Stable
class Navigator(
    startDestination: NavKey = Screen.Main,
    private val isLoginProvider: () -> Boolean = { KoinPlatform.getKoin().get<UserManager>().isLogin },
    private val nowProvider: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) {
    private data class PendingNavigation(
        val route: NavKey,
        val launchMode: LaunchMode,
        val stackAction: StackAction,
    )

    private val debounceMap = HashMap<NavKey, Long>()
    private var pendingNavigation: PendingNavigation? = null

    val backStack = NavBackStack(startDestination)

    fun navigate(
        route: NavKey,
        launchMode: LaunchMode? = null,
        stackAction: StackAction? = null
    ) {
        val launchMode = launchMode ?: if (route is Screen) route.mode else LaunchMode.DEFAULT
        val stackAction = stackAction ?: if (route is Screen) route.stackAction else StackAction.None

        when (route) {
            is Screen.Tracking,
            is Screen.SettingsPrivacy,
            is Screen.MessageMain,
            is Screen.MessageChat,
            is Screen.Notification,
            is Screen.PublishMain,
            is Screen.SettingsAccount,
            is Screen.SettingsBlock -> requireLogin(route, launchMode, stackAction)

            else -> {
                if (route == Screen.SignIn) {
                    pendingNavigation = null
                }
                navigateInternal(route, launchMode, stackAction)
            }
        }
    }

    private fun navigateInternal(
        route: NavKey,
        mode: LaunchMode,
        stackAction: StackAction
    ) {
        debounce(route) {
            // NavDisplay requires a non-empty back stack. Apply a clear-and-navigate
            // transition atomically so composition never observes the cleared stack.
            Snapshot.withMutableSnapshot {
                applyStackAction(stackAction)
                applyLaunchMode(route, mode)
            }
        }
    }

    private fun applyStackAction(action: StackAction) {
        when (action) {
            is StackAction.None -> Unit
            is StackAction.ClearAll -> backStack.clear()
            is StackAction.PopUpTo -> {
                val index = backStack.indexOfLast { it == action.destination }
                if (index >= 0) {
                    val from = if (action.inclusive) index else index + 1
                    backStack.subList(from, backStack.size).clear()
                }
            }
        }
    }

    private fun applyLaunchMode(key: NavKey, mode: LaunchMode) {
        when (mode) {
            LaunchMode.DEFAULT -> backStack.add(key)
            LaunchMode.SINGLE_TOP -> backStack.singleTop(key)
            LaunchMode.SINGLE_TASK -> backStack.singleTask(key)
        }
    }

    /**
     * 登录成功后完成路由衔接：若存在登录前保存的受保护目标，则在单次快照事务中
     * 移除登录页并跳转至该目标；否则退回上一页面。
     */
    fun onSignInSuccess() {
        val pending = pendingNavigation
        pendingNavigation = null
        if (pending == null) {
            goBack()
            return
        }

        Snapshot.withMutableSnapshot {
            if (backStack.lastOrNull() == Screen.SignIn) {
                backStack.removeLastOrNull()
            }
            applyStackAction(pending.stackAction)
            applyLaunchMode(pending.route, pending.launchMode)
        }
    }

    fun goBack(): Boolean {
        if (backStack.lastOrNull() == Screen.SignIn) {
            pendingNavigation = null
        }
        return backStack.goBack()
    }

    private fun requireLogin(
        route: NavKey,
        launchMode: LaunchMode,
        stackAction: StackAction,
    ) {
        if (isLoginProvider()) {
            navigateInternal(route, launchMode, stackAction)
        } else {
            pendingNavigation = PendingNavigation(
                route = route,
                launchMode = launchMode,
                stackAction = stackAction,
            )
            navigateInternal(
                Screen.SignIn,
                LaunchMode.SINGLE_TOP,
                StackAction.None
            )
        }
    }

    private inline fun debounce(
        key: NavKey,
        duration: Int = AnimationConstants.DefaultDurationMillis,
        block: () -> Unit,
    ) {
        val currentTime = nowProvider()
        val lastClickTime = debounceMap[key] ?: 0L
        val diff = currentTime - lastClickTime
        if (diff >= duration) {
            debounceMap[key] = currentTime
            block()
        } else {
            debugLog { "Navigator: skip diff = $diff" }
        }
    }
}

val NavBackStack<NavKey>.current
    get() = lastOrNull() as? Screen ?: Screen.Empty

fun NavBackStack<NavKey>.goBack(): Boolean {
    if (size <= 1) {
        System.finish()
        return false
    }
    removeLastOrNull()
    return true
}

fun NavBackStack<NavKey>.navigate(
    key: NavKey,
    popUpTo: NavKey? = null,
    popUpToInclusive: Boolean = false
) {
    if (popUpTo != null) {
        val index = indexOf(popUpTo)
        if (index != -1) {
            val cutIndex = if (popUpToInclusive) index else index + 1
            while (size > cutIndex) {
                removeLastOrNull()
            }
        }
    }
    if (lastOrNull() != key) {
        add(key)
    }
}

fun NavBackStack<NavKey>.moveTop(key: NavKey) {
    val index = indexOf(key)
    if (index == -1) {
        add(key)
        return
    }

    if (index == lastIndex) return

    add(key)
    removeAt(index)
}

fun NavBackStack<NavKey>.singleTask(key: NavKey) {
    val index = indexOfLast { it == key }
    if (index >= 0) {
        subList(index + 1, size).clear()
    } else {
        add(key)
    }
}

fun NavBackStack<NavKey>.singleTop(key: NavKey) {
    if (lastOrNull() != key) {
        add(key)
    }
}
