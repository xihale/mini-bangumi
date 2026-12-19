package top.xihale.bangumi.mini.shared.data.manager.shared

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import top.xihale.bangumi.mini.shared.core.exception.ApiHttpException
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.response.chore.ComposeAppRelease
import top.xihale.bangumi.mini.shared.data.repository.ChoreRepository
import top.xihale.bangumi.mini.shared.data.repository.UserRepository
import top.xihale.bangumi.mini.shared.libnative.AppVersion
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.orbitmvi.orbit.OrbitContainer
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.orbitContainer
import kotlin.time.Duration.Companion.milliseconds

/**
 * [SharedViewModel]
 *
 * @author why
 * @since 2025/1/15
 */
class SharedViewModel(
    private val userManager: UserManager,
    private val choreRepository: ChoreRepository,
    private val userRepository: UserRepository,
) : OrbitContainerHost<SharedState, SharedState, SharedEvent>, ViewModel() {

    override val container: OrbitContainer<SharedState, SharedState, SharedEvent> by lazy {
        viewModelScope.orbitContainer(
            initialState = initAppState(),
            transformState = { it },
            onCreate = { onCreate() }
        )
    }

    init {
        // 用户数据变化了，直接更新
        userManager.notification
            .onEach {
                intent {
                    reduce {
                        state.copy(
                            user = userManager.userInfo,
                            settings = userManager.settings
                        )
                    }
                }
            }
            .launchIn(viewModelScope)

        // 消息通知轮询（先延迟，避免冷启动与 UserManager 重复请求）
        viewModelScope.launch {
            while (isActive) {
                delay(10000.milliseconds)
                if (userManager.isLogin) onRefreshUserUnreadNotification()
            }
        }
    }

    private fun initAppState() = SharedState(
        user = userManager.userInfo,
        settings = userManager.settings,
    )

    private suspend fun onCreate() {
        coroutineScope {
            launch {
                delay(3000.milliseconds)
                onRefreshAppRelease()
            }
        }
    }

    /**
     * 根据当前更新渠道刷新应用发布信息。
     */
    suspend fun onRefreshAppRelease() = subIntent {
        choreRepository.fetchAppRelease(state.settings.network.updateChannel).onSuccess { release ->
            if (release.isNewerThan(currentVersionCode = AppVersion.versionCode)) {
                reduce { state.copy(appRelease = release) }
                if (state.settings.network.updateNotify) {
                    postSideEffect(SharedEvent.OnShowAppUpdate)
                }
            } else {
                reduce { state.copy(appRelease = ComposeAppRelease.Empty) }
            }
        }
    }

    /**
     * 请求展示当前可用的应用更新。
     */
    fun onShowAppUpdate() = intent {
        if (state.appRelease != ComposeAppRelease.Empty) {
            postSideEffect(SharedEvent.OnShowAppUpdate)
        }
    }

    fun onRefreshUserUnreadNotification() = intent {
        userRepository.fetchUserUnreadNotification()
            .onFailure {
                if (it is ApiHttpException && it.code == 401) {
                    userManager.logout()
                }
            }.onSuccess {
                reduce { state.copy(unread = it) }
            }
    }
}
