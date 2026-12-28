package top.xihale.bangumi.mini.shared.data.manager.app

import androidx.compose.runtime.Stable
import top.xihale.bangumi.mini.shared.core.exception.ApiHttpException
import top.xihale.bangumi.mini.shared.core.types.FeatureType
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.core.types.settings.SettingNavigationAnimation
import top.xihale.bangumi.mini.shared.core.types.settings.SettingUpdateChannel
import top.xihale.bangumi.mini.shared.core.utils.debugLog
import top.xihale.bangumi.mini.shared.libnative.AppVersion
import top.xihale.bangumi.mini.shared.data.api.client.cookie.BaseCookiesStorage
import top.xihale.bangumi.mini.shared.data.cache.MultiLevelCache
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeAuthToken
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeFriend
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeSetting
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.repository.UserRepository
import kotlinx.atomicfu.atomic
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

@Stable
class UserManager(
    private val userRepository: UserRepository,
    private val preferenceStore: PreferenceStore,
    private val cookieStorage: BaseCookiesStorage,
    private val multiLevelCache: MultiLevelCache,
    private val personalStateStore: PersonalStateStore,
) : CoroutineScope by MainScope() {
    private val seqCounter = atomic(0L)

    private fun nextSeq(): Long = seqCounter.incrementAndGet()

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

    private val _notification = MutableStateFlow(nextSeq())
    val notification = _notification.asStateFlow()

    private val _sessionExpired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /**
     * 已登录会话因 HTTP 401 失效而被自动清理时发出的单次事件流。
     */
    val sessionExpired = _sessionExpired.asSharedFlow()

    init {
        launch(Dispatchers.IO) {
            preferenceStore.preloadUser()
            preferenceStore.isCachePreloaded.first { it }
            migrateNavigationAnimationDefaultIfNeeded()
            migrateTrackingTabDefaultIfNeeded()
            migrateUpdateChannelDefaultIfNeeded()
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
        if (updateUserInfoImpl()) {
            notificationChanged()
        }
    }

    /**
     * 并行校验会话与拉取个人信息，减少一次串行网络往返。
     *
     * @return 登录状态或用户信息是否实际发生变化。
     */
    private suspend fun updateUserInfoImpl(): Boolean = coroutineScope {
        val beforeUser = preferenceStore.userInfo
        // 并行请求通知接口与个人资料；若 Web 会话 401 失效则丢弃资料结果并清理登录态。
        val unreadDeferred = async { userRepository.fetchUserUnreadNotification() }
        val profileDeferred = async { userRepository.fetchUserProfile() }
        val unreadResult = unreadDeferred.await()
        val unreadFailure = unreadResult.exceptionOrNull()
        if (unreadFailure is ApiHttpException && unreadFailure.code == 401) {
            profileDeferred.cancel()
            val hadActiveSession = beforeUser != ComposeUser.Empty
            preferenceStore.userToken = ComposeAuthToken.Empty
            preferenceStore.userInfo = ComposeUser.Empty
            cookieStorage.removeAll()
            personalStateStore.clear()
            runCatching { multiLevelCache.invalidateScope(CacheScope.USER) }
                .onFailure { error -> debugLog { error } }
            if (hadActiveSession) {
                _sessionExpired.tryEmit(Unit)
            }
            return@coroutineScope hadActiveSession
        }

        if (unreadResult.isSuccess) {
            profileDeferred.await().onSuccess {
                val updated = it.copy(formHash = userInfo.formHash)
                debugLog { "更新用户信息: $updated" }
                preferenceStore.userInfo = updated
                return@coroutineScope updated != beforeUser
            }
        } else {
            profileDeferred.cancel()
        }
        false
    }

    /**
     * 等待本地配置从 DataStore 预加载完成，避免冷启动读取到默认值。
     *
     * @param appVersionName 当前应用版本名，默认读取 [AppVersion.versionName]。
     */
    internal suspend fun awaitSettingsPreloaded(
        appVersionName: String = AppVersion.versionName,
    ) {
        preferenceStore.isCachePreloaded.first { it }
        migrateNavigationAnimationDefaultIfNeeded()
        migrateTrackingTabDefaultIfNeeded()
        migrateUpdateChannelDefaultIfNeeded(appVersionName)
    }

    /**
     * 将旧版测试版构建中持久化为 [SettingUpdateChannel.RELEASE] 的更新通道一次性迁移至
     * [SettingUpdateChannel.PREVIEW]，并记录迁移标记以保留后续用户的手动选择。
     *
     * @param versionName 当前应用版本名，默认读取 [AppVersion.versionName]。
     */
    private fun migrateUpdateChannelDefaultIfNeeded(
        versionName: String = AppVersion.versionName,
    ) {
        val current = preferenceStore.settings
        val network = current.network
        if (network.updateChannelDefaultMigratedV1) return
        if (ComposeSetting.NetworkConfig.defaultUpdateChannel(versionName) != SettingUpdateChannel.PREVIEW) {
            return
        }

        val migratedChannel = if (network.updateChannel == SettingUpdateChannel.RELEASE) {
            SettingUpdateChannel.PREVIEW
        } else {
            network.updateChannel
        }
        preferenceStore.settings = current.copy(
            network = network.copy(
                updateChannel = migratedChannel,
                updateChannelDefaultMigratedV1 = true,
            ),
        )
    }

    /**
     * 将旧版本地配置一次性迁移到默认容器展开转场 [SettingNavigationAnimation.CONTAINER_TRANSFORM]，
     * 并持久化迁移标记以保留后续用户的手动选择。
     */
    private fun migrateNavigationAnimationDefaultIfNeeded() {
        val current = preferenceStore.settings
        if (current.ui.navigationAnimationDefaultMigratedV1) return
        preferenceStore.settings = current.copy(
            ui = current.ui.copy(
                navigationAnimation = SettingNavigationAnimation.CONTAINER_TRANSFORM,
                navigationAnimationDefaultMigratedV1 = true,
            ),
        )
    }

    /**
     * 将未自定义底栏的旧四栏默认配置一次性补充追番进度至 `tab4`，
     * 并持久化迁移标记以保留已自定义配置与后续用户的手动调整。
     */
    private fun migrateTrackingTabDefaultIfNeeded() {
        val current = preferenceStore.settings
        val homeTab = current.homeTab
        if (homeTab.trackingTabDefaultMigratedV1) return

        val isLegacyFourTabDefault =
            homeTab.tab1 == FeatureType.TYPE_HOME &&
                homeTab.tab2 == FeatureType.TYPE_TIMELINE &&
                homeTab.tab3 == FeatureType.TYPE_SUBJECT_BROWSER &&
                homeTab.tab4 == FeatureType.TYPE_UNSET &&
                homeTab.tab5 == FeatureType.TYPE_PROFILE

        val migratedHomeTab = if (isLegacyFourTabDefault) {
            homeTab.copy(
                defaultSelected = if (homeTab.defaultSelected == 3) 4 else homeTab.defaultSelected,
                tab4 = FeatureType.TYPE_TRACKING,
                trackingTabDefaultMigratedV1 = true,
            )
        } else {
            homeTab.copy(trackingTabDefaultMigratedV1 = true)
        }

        preferenceStore.settings = current.copy(homeTab = migratedHomeTab)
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
        _notification.value = nextSeq()
    }
}
