package top.xihale.bangumi.mini.shared.data.manager.shared

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import top.xihale.bangumi.mini.shared.core.exception.ApiHttpException
import top.xihale.bangumi.mini.shared.core.types.settings.SettingUpdateChannel
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.response.chore.ComposeAppRelease
import top.xihale.bangumi.mini.shared.data.repository.ChoreRepository
import top.xihale.bangumi.mini.shared.data.repository.UserRepository
import top.xihale.bangumi.mini.shared.data.usecase.CloudflareOptimizeUseCase
import top.xihale.bangumi.mini.shared.libnative.AppForegroundState
import top.xihale.bangumi.mini.shared.libnative.AppVersion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    private val cloudflareOptimizeUseCase: CloudflareOptimizeUseCase,
) : OrbitContainerHost<SharedState, SharedState, SharedEvent>, ViewModel() {

    internal var appVersionProvider: () -> Pair<Long, String> = {
        AppVersion.versionCode to AppVersion.versionName
    }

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

        // 会话因 401 失效被清理时，通知界面展示重新登录提示
        userManager.sessionExpired
            .onEach {
                intent {
                    postSideEffect(SharedEvent.OnSessionExpired)
                }
            }
            .launchIn(viewModelScope)

        // 消息通知轮询：仅在前台可见时按低频周期轮询，避免后台唤醒网络与连接池
        viewModelScope.launch {
            AppForegroundState.isForeground.collectLatest { isForeground ->
                if (!isForeground) return@collectLatest
                while (isActive) {
                    delay(UNREAD_POLL_INTERVAL_MILLIS.milliseconds)
                    if (userManager.isLogin) onRefreshUserUnreadNotification()
                }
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
                userManager.awaitSettingsPreloaded()
                delay(APP_RELEASE_CHECK_DELAY_MILLIS.milliseconds)
                onRefreshAppRelease()
            }
            launch {
                autoOptimizeCloudflareIfDue()
            }
        }
    }

    /**
     * 首次进入或距上次 Cloudflare 优选超过周期时，在首帧后错峰于后台静默执行一次优选。
     *
     * 成功后热更新配置与运行期 DNS 映射，失败进入退避冷却且不弹出提示。
     */
    private suspend fun autoOptimizeCloudflareIfDue() {
        userManager.awaitSettingsPreloaded()
        if (!cloudflareOptimizeUseCase.shouldAutoOptimize(userManager.settings.network)) return

        delay(AUTO_CF_OPTIMIZE_DELAY_MILLIS.milliseconds)
        withContext(Dispatchers.IO) {
            cloudflareOptimizeUseCase.optimizeAndApply(onlyIfAutoDue = true)
        }
    }

    /**
     * 根据当前更新渠道在启动阶段静默刷新应用发布信息。
     */
    suspend fun onRefreshAppRelease() = subIntent {
        val network = userManager.settings.network
        val (currentVersionCode, currentVersionName) = appVersionProvider()
        choreRepository.fetchAppRelease(
            channel = network.updateChannel,
            forceRefresh = false,
        ).onSuccess { release ->
            if (
                release.isNewerThan(
                    currentVersionCode = currentVersionCode,
                    currentVersionName = currentVersionName,
                )
            ) {
                reduce { state.copy(appRelease = release) }
                if (network.updateNotify) {
                    postSideEffect(SharedEvent.OnShowAppUpdate)
                }
            } else {
                reduce { state.copy(appRelease = ComposeAppRelease.Empty) }
            }
        }
    }

    /**
     * 手动检查更新或切换更新通道后立即执行一次强制刷新检查。
     *
     * 强制绕过并清除 404 冷却期，检查期间标记 [SharedState.isCheckingAppRelease] 防止重复触发，
     * 并根据结果分别发出展示更新弹窗、已是最新版本或检查失败的反馈事件。
     *
     * @param channel 指定检查的更新通道，为空时使用当前用户配置中的更新通道。
     */
    fun onCheckAppRelease(
        @SettingUpdateChannel channel: Int? = null,
    ) = intent {
        if (state.isCheckingAppRelease) return@intent
        val targetChannel = channel ?: userManager.settings.network.updateChannel
        reduce { state.copy(isCheckingAppRelease = true) }
        try {
            val (currentVersionCode, currentVersionName) = appVersionProvider()
            choreRepository.fetchAppRelease(
                channel = targetChannel,
                forceRefresh = true,
            ).onSuccess { release ->
                if (
                    release.isNewerThan(
                        currentVersionCode = currentVersionCode,
                        currentVersionName = currentVersionName,
                    )
                ) {
                    reduce { state.copy(appRelease = release) }
                    postSideEffect(SharedEvent.OnShowAppUpdate)
                } else {
                    reduce { state.copy(appRelease = ComposeAppRelease.Empty) }
                    postSideEffect(SharedEvent.OnAppReleaseUpToDate)
                }
            }.onFailure {
                postSideEffect(SharedEvent.OnAppReleaseCheckFailed)
            }
        } finally {
            reduce { state.copy(isCheckingAppRelease = false) }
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

    private companion object {
        const val UNREAD_POLL_INTERVAL_MILLIS = 60_000L
        const val APP_RELEASE_CHECK_DELAY_MILLIS = 3_000L
        const val AUTO_CF_OPTIMIZE_DELAY_MILLIS = 6_000L
    }
}
