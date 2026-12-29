package top.xihale.bangumi.mini.features.settings.main.business

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import top.xihale.bangumi.mini.shared.core.types.settings.SettingUpdateChannel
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
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * [SettingsMainViewModel] 应用更新提醒与通道设置单元测试。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsMainViewModelTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Default)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun updateNotifyTogglesPreferenceInPlace() = runBlocking {
        val userManager = createUserManager(updateNotify = true)
        try {
            val viewModel = SettingsMainViewModel(
                userManager = userManager,
                databaseRepository = InMemoryDatabaseRepository(),
                choreRepository = FakeChoreRepository(),
                multiLevelCache = NoOpMultiLevelCache(),
            )

            viewModel.onEvent(SettingsMainEvent.Action.OnUpdateNotify(false))
            awaitCondition { !userManager.settings.network.updateNotify }

            assertFalse(userManager.settings.network.updateNotify)

            viewModel.onEvent(SettingsMainEvent.Action.OnUpdateNotify(true))
            awaitCondition { userManager.settings.network.updateNotify }

            assertTrue(userManager.settings.network.updateNotify)
        } finally {
            userManager.cancel()
        }
    }

    @Test
    fun updateChannelPersistsSelectedChannelInPlace() = runBlocking {
        val userManager = createUserManager(updateChannel = SettingUpdateChannel.RELEASE)
        try {
            val viewModel = SettingsMainViewModel(
                userManager = userManager,
                databaseRepository = InMemoryDatabaseRepository(),
                choreRepository = FakeChoreRepository(),
                multiLevelCache = NoOpMultiLevelCache(),
            )

            viewModel.onEvent(SettingsMainEvent.Action.OnUpdateChannel(SettingUpdateChannel.PREVIEW))
            awaitCondition { userManager.settings.network.updateChannel == SettingUpdateChannel.PREVIEW }

            assertEquals(SettingUpdateChannel.PREVIEW, userManager.settings.network.updateChannel)
        } finally {
            userManager.cancel()
        }
    }

    private class FakeChoreRepository : StubChoreRepository() {
        override suspend fun fetchBangumiStatus() = Result.failure<top.xihale.bangumi.mini.shared.data.model.response.chore.ComposeBangumiStatus>(
            IllegalStateException("offline"),
        )
    }

    private suspend fun awaitCondition(predicate: () -> Boolean) {
        repeat(50) {
            if (predicate()) return
            delay(10)
        }
    }

    private fun createUserManager(
        updateNotify: Boolean = true,
        @SettingUpdateChannel updateChannel: Int = SettingUpdateChannel.RELEASE,
    ): UserManager {
        val preferenceStore = PreferenceStore(
            cacheRepository = InMemoryCacheRepository(),
            databaseRepository = InMemoryDatabaseRepository(),
        ).apply {
            settings = ComposeSetting.Default.copy(
                network = ComposeSetting.NetworkConfig.Default.copy(
                    updateNotify = updateNotify,
                    updateChannel = updateChannel,
                ),
            )
        }
        return UserManager(
            userRepository = StubUserRepository(),
            preferenceStore = preferenceStore,
            cookieStorage = NoOpCookiesStorage(),
            multiLevelCache = NoOpMultiLevelCache(),
            personalStateStore = PersonalStateStore(),
        )
    }
}
