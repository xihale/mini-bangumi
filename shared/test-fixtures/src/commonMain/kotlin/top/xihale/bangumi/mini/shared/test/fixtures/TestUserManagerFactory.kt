package top.xihale.bangumi.mini.shared.test.fixtures

import top.xihale.bangumi.mini.shared.data.api.client.cookie.BaseCookiesStorage
import top.xihale.bangumi.mini.shared.data.cache.MultiLevelCache
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.PreferenceStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeSetting
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.repository.CacheRepository
import top.xihale.bangumi.mini.shared.data.repository.DatabaseRepository
import top.xihale.bangumi.mini.shared.data.repository.UserRepository

/**
 * 测试用 [UserManager] 工厂，默认装配内存缓存、内存数据库与空实现依赖。
 */
object TestUserManagerFactory {
    /**
     * 创建预置用户与设置的测试 [UserManager] 实例。
     *
     * @param user 初始登录用户信息，默认未登录 [ComposeUser.Empty]。
     * @param settings 初始应用设置，默认 [ComposeSetting.Default]。
     * @param userRepository 用户仓库实现，默认 [StubUserRepository]。
     * @param personalStateStore 个人状态存储，默认新建 [PersonalStateStore]。
     * @param cacheRepository 键值缓存仓库，默认 [InMemoryCacheRepository]。
     * @param databaseRepository 数据库仓库，默认以 [user] 初始化 [InMemoryDatabaseRepository]。
     * @param cookieStorage Cookie 存储实现，默认 [NoOpCookiesStorage]。
     * @param multiLevelCache 多级缓存实现，默认 [NoOpMultiLevelCache]。
     */
    fun create(
        user: ComposeUser = ComposeUser.Empty,
        settings: ComposeSetting = ComposeSetting.Default,
        userRepository: UserRepository = StubUserRepository(),
        personalStateStore: PersonalStateStore = PersonalStateStore(),
        cacheRepository: CacheRepository = InMemoryCacheRepository(),
        databaseRepository: DatabaseRepository = InMemoryDatabaseRepository(currentUser = user),
        cookieStorage: BaseCookiesStorage = NoOpCookiesStorage(),
        multiLevelCache: MultiLevelCache = NoOpMultiLevelCache(),
    ): UserManager {
        val preferenceStore = PreferenceStore(
            cacheRepository = cacheRepository,
            databaseRepository = databaseRepository,
        ).apply {
            userInfo = user
            this.settings = settings
        }
        return UserManager(
            userRepository = userRepository,
            preferenceStore = preferenceStore,
            cookieStorage = cookieStorage,
            multiLevelCache = multiLevelCache,
            personalStateStore = personalStateStore,
        )
    }
}
