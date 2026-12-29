package top.xihale.bangumi.mini.features.settings.business

import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.postEffect
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.repository.ChoreRepository
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

class SplashViewModel(
    private val userManager: UserManager,
    private val choreRepository: ChoreRepository,
) : BaseViewModel<SplashState, SplashSideEffect, SplashEvent.Action>() {

    override fun createInitialState(): SplashState = SplashState

    override fun onEvent(event: SplashEvent.Action) {
        when (event) {
            SplashEvent.Action.OnLaunch -> intent {
                postEffect { SplashSideEffect.Navigate(checkTargetScreen()) }
            }
        }
    }

    /**
     * 检查并确定 App 启动后的目标跳转页面
     *
     * 每隔 12 小时的启动时通过公开免鉴权探测检测 Bangumi 域名连通性；
     * 仅在 DNS、连接、TLS 或超时失败时打开 [Screen.DnsResolver]，其余情况打开主页 [Screen.Main]。
     */
    suspend fun checkTargetScreen(): Screen {
        val currentTime = kotlin.time.Clock.System.now().toEpochMilliseconds()
        if (currentTime - userManager.lastBgmHostCheckTime < BGM_HOST_CHECK_INTERVAL_MILLIS || !userManager.settings.network.customResolve) {
            return Screen.Main
        }

        userManager.lastBgmHostCheckTime = currentTime
        val isBgmHostReachable = choreRepository.checkHostReachable(
            hostUrl = userManager.settings.network.bgmHost,
            timeoutMillis = BGM_HOST_PROBE_TIMEOUT_MILLIS,
        )

        return if (isBgmHostReachable) Screen.Main else Screen.DnsResolver(fromSplash = true)
    }

    private companion object {
        const val BGM_HOST_CHECK_INTERVAL_MILLIS = 12 * 60 * 60 * 1000L
        const val BGM_HOST_PROBE_TIMEOUT_MILLIS = 4_000L
    }
}
