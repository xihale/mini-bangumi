package top.xihale.bangumi.mini.shared.data.manager.app

import top.xihale.bangumi.mini.shared.data.constant.SpKey
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeAuthToken
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeSetting
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.repository.CacheRepository
import top.xihale.bangumi.mini.shared.data.repository.DatabaseRepository
import top.xihale.bangumi.mini.shared.data.repository.boolean
import top.xihale.bangumi.mini.shared.data.repository.long
import top.xihale.bangumi.mini.shared.data.repository.serializable
import top.xihale.bangumi.mini.shared.data.repository.string

import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.concurrent.Volatile

/**
 * 本地SP数据缓存，禁止UI模块直接调用，需要在 common层委托读写
 */
class PreferenceStore(
    private val cacheRepository: CacheRepository,
    private val databaseRepository: DatabaseRepository,
) {
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val userLock = SynchronizedObject()

    @Volatile
    private var cachedUser: ComposeUser? = null

    @Volatile
    private var userVersion: Long = 0L

    /**
     * DataStore 首次从磁盘预加载完成的状态流
     */
    internal val isCachePreloaded: StateFlow<Boolean>
        get() = cacheRepository.isPreloaded

    /**
     * 当前登录用户信息，首次访问不阻塞主线程，由 [preloadUser] 在后台线程加载
     */
    var userInfo: ComposeUser
        get() = cachedUser ?: ComposeUser.Empty
        set(value) {
            synchronized(userLock) {
                userVersion++
                cachedUser = value
            }
            ioScope.launch {
                runCatching { databaseRepository.sendSaveUser(value) }
            }
        }

    /**
     * 在后台线程从本地数据库预加载当前用户信息
     */
    internal suspend fun preloadUser() {
        val startVersion = synchronized(userLock) {
            if (cachedUser != null) return
            userVersion
        }
        val loadedUser = runCatching { databaseRepository.fetchCurrentUser() }
            .getOrDefault(ComposeUser.Empty)
        synchronized(userLock) {
            if (userVersion == startVersion && cachedUser == null) {
                cachedUser = loadedUser
            }
        }
    }


    /**
     * 用户是否同意隐私政策
     */
    internal var isAgreePrivacy by cacheRepository.boolean(SpKey.KEY_USER_AGREE_PRIVACY)

    /**
     * 用户是首次使用
     */
    internal var isUserFirstUse by cacheRepository.boolean(SpKey.KEY_USER_FIRST_USE, default = true)

    /**
     * 用户登录的 Bangumi-Token 数据
     */
    internal var userToken by cacheRepository.serializable(SpKey.KEY_USER_BGM_TOKEN, ComposeAuthToken.Empty)

    /**
     * APP 设置
     */
    var settings by cacheRepository.serializable(SpKey.KEY_SETTING, ComposeSetting.Default)

    /**
     * 上次启动 APP 的日期（格式：yyyy-MM-dd）
     */
    internal var lastLaunchDate by cacheRepository.string(SpKey.KEY_LAST_LAUNCH_DATE, default = "")

    /**
     * 上次启动时检测 Bangumi 服务连通性的时间戳
     */
    internal var lastBgmHostCheckTime by cacheRepository.long(SpKey.KEY_LAST_BGM_HOST_CHECK_TIME)
}
