package top.xihale.bangumi.mini.features.settings.business

import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.PreferenceStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeSetting
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryCacheRepository
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryDatabaseRepository
import top.xihale.bangumi.mini.shared.test.fixtures.NoOpCookiesStorage
import top.xihale.bangumi.mini.shared.test.fixtures.NoOpMultiLevelCache
import top.xihale.bangumi.mini.shared.test.fixtures.StubChoreRepository
import top.xihale.bangumi.mini.shared.test.fixtures.StubUserRepository
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * [SplashViewModel.checkTargetScreen] 启动连通性探测与路由决策单元测试。
 */
class SplashViewModelTest {

    @Test
    fun unauthenticatedUserOnReachableHostRoutesToMain() = runBlocking {
        val choreRepository = FakeChoreRepository(reachable = true)
        val userManager = createUserManager(
            customResolve = true,
            lastCheckTime = 0L,
            bgmHost = "https://bgm.tv/",
        )
        try {
            val viewModel = SplashViewModel(
                userManager = userManager,
                choreRepository = choreRepository,
            )

            val target = viewModel.checkTargetScreen()

            assertEquals(Screen.Main, target)
            assertEquals(listOf("https://bgm.tv/"), choreRepository.probedHosts)
            assertTrue(userManager.lastBgmHostCheckTime > 0L)
        } finally {
            userManager.cancel()
        }
    }

    @Test
    fun unreachableHostWithCustomResolveEnabledRoutesToDnsResolver() = runBlocking {
        val choreRepository = FakeChoreRepository(reachable = false)
        val userManager = createUserManager(
            customResolve = true,
            lastCheckTime = 0L,
            bgmHost = "https://bgm.tv/",
        )
        try {
            val viewModel = SplashViewModel(
                userManager = userManager,
                choreRepository = choreRepository,
            )

            val target = viewModel.checkTargetScreen()

            assertEquals(Screen.DnsResolver(fromSplash = true), target)
            assertEquals(listOf("https://bgm.tv/"), choreRepository.probedHosts)
        } finally {
            userManager.cancel()
        }
    }

    @Test
    fun skipsProbeAndRoutesToMainWhenCustomResolveDisabled() = runBlocking {
        val choreRepository = FakeChoreRepository(reachable = false)
        val userManager = createUserManager(
            customResolve = false,
            lastCheckTime = 0L,
        )
        try {
            val viewModel = SplashViewModel(
                userManager = userManager,
                choreRepository = choreRepository,
            )

            val target = viewModel.checkTargetScreen()

            assertEquals(Screen.Main, target)
            assertTrue(choreRepository.probedHosts.isEmpty())
        } finally {
            userManager.cancel()
        }
    }

    @Test
    fun skipsProbeAndRoutesToMainWithin12HourInterval() = runBlocking {
        val choreRepository = FakeChoreRepository(reachable = false)
        val recentCheckTime = kotlin.time.Clock.System.now().toEpochMilliseconds()
        val userManager = createUserManager(
            customResolve = true,
            lastCheckTime = recentCheckTime,
        )
        try {
            val viewModel = SplashViewModel(
                userManager = userManager,
                choreRepository = choreRepository,
            )

            val target = viewModel.checkTargetScreen()

            assertEquals(Screen.Main, target)
            assertTrue(choreRepository.probedHosts.isEmpty())
        } finally {
            userManager.cancel()
        }
    }

    private fun createUserManager(
        customResolve: Boolean,
        lastCheckTime: Long,
        bgmHost: String = "https://bgm.tv/",
    ): UserManager {
        val preferenceStore = PreferenceStore(
            cacheRepository = InMemoryCacheRepository(),
            databaseRepository = InMemoryDatabaseRepository(),
        ).apply {
            settings = ComposeSetting.Default.copy(
                network = ComposeSetting.NetworkConfig.Default.copy(
                    bgmHost = bgmHost,
                    customResolve = customResolve,
                ),
            )
        }
        return UserManager(
            userRepository = StubUserRepository(),
            preferenceStore = preferenceStore,
            cookieStorage = NoOpCookiesStorage(),
            multiLevelCache = NoOpMultiLevelCache(),
            personalStateStore = PersonalStateStore(),
        ).apply {
            lastBgmHostCheckTime = lastCheckTime
        }
    }

    private class FakeChoreRepository(
        private val reachable: Boolean,
    ) : StubChoreRepository() {
        val probedHosts = mutableListOf<String>()

        override suspend fun checkHostReachable(hostUrl: String, timeoutMillis: Long): Boolean {
            probedHosts += hostUrl
            return reachable
        }
    }
}
