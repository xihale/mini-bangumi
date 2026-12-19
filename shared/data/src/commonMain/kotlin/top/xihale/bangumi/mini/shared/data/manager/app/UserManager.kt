package top.xihale.bangumi.mini.shared.data.manager.app

import androidx.compose.runtime.Stable
import top.xihale.bangumi.mini.shared.core.exception.ApiHttpException
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.core.utils.debugLog
import top.xihale.bangumi.mini.shared.data.api.client.cookie.ApiCookiesStorage
import top.xihale.bangumi.mini.shared.data.cache.MultiLevelCache
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeAuthToken
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeFriend
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeSetting
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.repository.UserRepository
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

@Stable
class UserManager(
    private val userRepository: UserRepository,
    private val preferenceStore: PreferenceStore,
    private val cookieStorage: ApiCookiesStorage,
    private val multiLevelCache: MultiLevelCache,
    private val personalStateStore: PersonalStateStore,
) : CoroutineScope by MainScope() {
    private val seq: Long
        get() = Clock.System.now().let { it.nanosecondsOfSecond + it.epochSeconds }

    val isLogin get() = preferenceStore.userInfo != ComposeUser.Empty

    /**
     * 本地缓存数据接口委托
     */
    var isUserFirstUse by preferenceStore::isUserFirstUse
    var isAgreePrivacy by preferenceStore::isAgreePrivacy
    var settings by preferenceStore::settings
    var lastLaunchDate by preferenceStore::lastLaunchDate
    var lastBgmHostCheckTime by preferenceStore::lastBgmHostCheckTime

    val friends = persistentListOf<ComposeFriend>()

    /**
     * 用户信息
     */
    val userInfo: ComposeUser get() = preferenceStore.userInfo
    val userToken: ComposeAuthToken get() = preferenceStore.userToken

    private val _notification = MutableStateFlow(seq)
    val notification = _notification.asStateFlow()

    init {
        launch(Dispatchers.IO) {
            preferenceStore.preloadUser()
            preferenceStore.isCachePreloaded.first { it }
            notificationChanged()
            if (isLogin) {
                // 延迟会话校验网络请求，避免冷启动首帧抢占 OkHttpClient 初始化与 IO
                delay(4000.milliseconds)
                updateUserInfo()
            }
        }
    }

    /**
     * 登录成功
     */
    fun login(userInfo: ComposeUser, token: ComposeAuthToken) {
        preferenceStore.userInfo = userInfo
        preferenceStore.userToken = token
        notificationChanged()
    }

    fun setToken(token: ComposeAuthToken) {
        preferenceStore.userToken = token
    }

    /**
     * 注销登录
     */
    suspend fun logout(): Result<Boolean> {
        preferenceStore.userToken = ComposeAuthToken.Empty
        preferenceStore.userInfo = ComposeUser.Empty
        cookieStorage.removeAll()
        personalStateStore.clear()
        runCatching { multiLevelCache.invalidateScope(CacheScope.USER) }
            .onFailure { debugLog { it } }
        notificationChanged()
        return Result.success(true)
    }

    /**
     * 更新用户信息，登录信息失效会清空
     */
    suspend fun updateUserInfo() {
        updateUserInfoImpl()
        notificationChanged()
    }

    /**
     * 刷新用户信息
     */
    private suspend fun updateUserInfoImpl() {
        // 通过通知接口检测是否Web登录信息是否失效
        userRepository.fetchUserUnreadNotification().fold(
            onFailure = {
                if (it is ApiHttpException && it.code == 401) {
                    preferenceStore.userToken = ComposeAuthToken.Empty
                    preferenceStore.userInfo = ComposeUser.Empty
                    personalStateStore.clear()
                    runCatching { multiLevelCache.invalidateScope(CacheScope.USER) }
                        .onFailure { error -> debugLog { error } }
                }
            },
            onSuccess = {
                // 拉取个人信息，顺便检查 Json 授权环境是否失效
                userRepository.fetchUserProfile()
                    .onSuccess {
                        debugLog { "更新用户信息: ${it.copy(formHash = userInfo.formHash)}" }

                        // 这里需要保留 userInfo 登录中填充的 Hash 字段
                        preferenceStore.userInfo = it.copy(formHash = userInfo.formHash)
                    }
            }
        )
    }

    /**
     * 等待本地配置从 DataStore 预加载完成，避免冷启动读取到默认值。
     */
    internal suspend fun awaitSettingsPreloaded() {
        preferenceStore.isCachePreloaded.first { it }
    }

    /**
     * 更新设置
     */
    fun updateSettings(block: (ComposeSetting) -> ComposeSetting) {
        val newSettings = block(settings)
        preferenceStore.settings = newSettings
        notificationChanged()
    }

    /**
     * 通知刷新状态
     */
    private fun notificationChanged() {
        _notification.update { seq }
    }
}
