package top.xihale.bangumi.mini.shared.data.manager.app

import io.ktor.http.Cookie
import io.ktor.http.Url
import io.ktor.util.date.GMTDate
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import top.xihale.bangumi.mini.shared.core.exception.ApiHttpException
import top.xihale.bangumi.mini.shared.core.types.FeatureType
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.core.types.settings.SettingUpdateChannel
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeAuthToken
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeSetting
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeUnRead
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryCacheRepository
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryCookiesStorage
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryDatabaseRepository
import top.xihale.bangumi.mini.shared.test.fixtures.NoOpMultiLevelCache
import top.xihale.bangumi.mini.shared.test.fixtures.StubUserRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock

/**
 * [UserManager] HTTP 401 会话清理、Cookie 移除与过期事件发射单元测试。
 */
class UserManagerTest {

    @Test
    fun updateUserInfoClearsStateCookiesAndEmitsSessionExpiredOnceOn401() = runBlocking {
        val harness = createHarness(
            unreadResult = Result.failure(ApiHttpException(code = 401)),
            initialUser = signedInUser,
            initialToken = activeToken,
        )
        var expiredCount = 0
        val collector = launch {
            harness.userManager.sessionExpired.collect { expiredCount += 1 }
        }
        try {
            yield()
            harness.personalStateStore.emitSubjectUpdated(1L, ComposeSubject(id = 1L))
            harness.cookieStorage.addCookie(
                Url("https://bgm.tv/"),
                Cookie(
                    name = "chii_auth",
                    value = "secret",
                    domain = "bgm.tv",
                    path = "/",
                    expires = GMTDate(Clock.System.now().toEpochMilliseconds() + 600_000L),
                ),
            )

            harness.userManager.updateUserInfo()
            yield()

            assertEquals(ComposeAuthToken.Empty, harness.userManager.userToken)
            assertEquals(ComposeUser.Empty, harness.userManager.userInfo)
            assertTrue(harness.personalStateStore.state.value.subjects.isEmpty())
            assertTrue(harness.cookieStorage.get(Url("https://bgm.tv/")).isEmpty())
            assertEquals(1, harness.cookieStorage.clearCalls)
            assertEquals(listOf(CacheScope.USER), harness.multiLevelCache.invalidatedScopes)
            assertEquals(1, expiredCount)
        } finally {
            collector.cancel()
            harness.userManager.cancel()
        }
    }

    @Test
    fun updateUserInfoDoesNotEmitSessionExpiredWhenAlreadySignedOutOn401() = runBlocking {
        val harness = createHarness(
            unreadResult = Result.failure(ApiHttpException(code = 401)),
            initialUser = ComposeUser.Empty,
            initialToken = activeToken,
        )
        var expiredCount = 0
        val collector = launch {
            harness.userManager.sessionExpired.collect { expiredCount += 1 }
        }
        try {
            yield()
            harness.userManager.updateUserInfo()
            yield()

            assertEquals(ComposeAuthToken.Empty, harness.userManager.userToken)
            assertEquals(1, harness.cookieStorage.clearCalls)
            assertEquals(0, expiredCount)
        } finally {
            collector.cancel()
            harness.userManager.cancel()
        }
    }

    @Test
    fun explicitLogoutClearsCookiesWithoutEmittingSessionExpired() = runBlocking {
        val harness = createHarness(
            unreadResult = Result.success(ComposeUnRead()),
            initialUser = signedInUser,
            initialToken = activeToken,
        )
        var expiredCount = 0
        val collector = launch {
            harness.userManager.sessionExpired.collect { expiredCount += 1 }
        }
        try {
            yield()
            harness.cookieStorage.addCookie(
                Url("https://bgm.tv/"),
                Cookie(
                    name = "chii_auth",
                    value = "secret",
                    domain = "bgm.tv",
                    path = "/",
                    expires = GMTDate(Clock.System.now().toEpochMilliseconds() + 600_000L),
                ),
            )

            harness.userManager.logout()
            yield()

            assertEquals(ComposeAuthToken.Empty, harness.userManager.userToken)
            assertEquals(ComposeUser.Empty, harness.userManager.userInfo)
            assertEquals(1, harness.cookieStorage.clearCalls)
            assertEquals(0, expiredCount)
        } finally {
            collector.cancel()
            harness.userManager.cancel()
        }
    }

    @Test
    fun updateUserInfoPreservesTokenAndCookiesOnTransient5xxOrNetworkError() = runBlocking {
        listOf(
            ApiHttpException(code = 500),
            IllegalStateException("Network timeout"),
        ).forEach { failure ->
            val harness = createHarness(
                unreadResult = Result.failure(failure),
                initialUser = signedInUser,
                initialToken = activeToken,
            )
            var expiredCount = 0
            val collector = launch {
                harness.userManager.sessionExpired.collect { expiredCount += 1 }
            }
            try {
                yield()
                harness.cookieStorage.addCookie(
                    Url("https://bgm.tv/"),
                    Cookie(
                        name = "chii_auth",
                        value = "secret",
                        domain = "bgm.tv",
                        path = "/",
                        expires = GMTDate(Clock.System.now().toEpochMilliseconds() + 600_000L),
                    ),
                )

                harness.userManager.updateUserInfo()
                yield()

                assertEquals(activeToken, harness.userManager.userToken)
                assertEquals(signedInUser, harness.userManager.userInfo)
                assertEquals(0, harness.cookieStorage.clearCalls)
                assertEquals(1, harness.cookieStorage.get(Url("https://bgm.tv/")).size)
                assertTrue(harness.multiLevelCache.invalidatedScopes.isEmpty())
                assertEquals(0, expiredCount)
            } finally {
                collector.cancel()
                harness.userManager.cancel()
            }
        }
    }

    @Test
    fun legacyFourTabDefaultMigratesTab4ToTrackingOnce() = runBlocking {
        val legacySettings = ComposeSetting(
            homeTab = ComposeSetting.HomeTabConfig(
                defaultSelected = 3,
                tab1 = FeatureType.TYPE_HOME,
                tab2 = FeatureType.TYPE_TIMELINE,
                tab3 = FeatureType.TYPE_SUBJECT_BROWSER,
                tab4 = FeatureType.TYPE_UNSET,
                tab5 = FeatureType.TYPE_PROFILE,
                trackingTabDefaultMigratedV1 = false,
            ),
        )
        val harness = createHarness(
            unreadResult = Result.success(ComposeUnRead()),
            initialUser = ComposeUser.Empty,
            initialToken = ComposeAuthToken.Empty,
            initialSettings = legacySettings,
        )
        try {
            harness.userManager.awaitSettingsPreloaded()
            val migrated = harness.userManager.settings.homeTab
            assertEquals(FeatureType.TYPE_TRACKING, migrated.tab4)
            assertEquals(4, migrated.defaultSelected)
            assertTrue(migrated.trackingTabDefaultMigratedV1)
        } finally {
            harness.userManager.cancel()
        }
    }

    @Test
    fun customizedBottomTabsArePreservedAndNotMigrated() = runBlocking {
        val customSettings = ComposeSetting(
            homeTab = ComposeSetting.HomeTabConfig(
                defaultSelected = 0,
                tab1 = FeatureType.TYPE_HOME,
                tab2 = FeatureType.TYPE_SCHEDULE,
                tab3 = FeatureType.TYPE_SUBJECT_BROWSER,
                tab4 = FeatureType.TYPE_UNSET,
                tab5 = FeatureType.TYPE_PROFILE,
                trackingTabDefaultMigratedV1 = false,
            ),
        )
        val harness = createHarness(
            unreadResult = Result.success(ComposeUnRead()),
            initialUser = ComposeUser.Empty,
            initialToken = ComposeAuthToken.Empty,
            initialSettings = customSettings,
        )
        try {
            harness.userManager.awaitSettingsPreloaded()
            val after = harness.userManager.settings.homeTab
            assertEquals(FeatureType.TYPE_SCHEDULE, after.tab2)
            assertEquals(FeatureType.TYPE_UNSET, after.tab4)
            assertTrue(after.trackingTabDefaultMigratedV1)
        } finally {
            harness.userManager.cancel()
        }
    }

    @Test
    fun alreadyMigratedFourTabLayoutIsNotOverwrittenOnRestart() = runBlocking {
        val userRemovedTracking = ComposeSetting(
            homeTab = ComposeSetting.HomeTabConfig(
                defaultSelected = 0,
                tab1 = FeatureType.TYPE_HOME,
                tab2 = FeatureType.TYPE_TIMELINE,
                tab3 = FeatureType.TYPE_SUBJECT_BROWSER,
                tab4 = FeatureType.TYPE_UNSET,
                tab5 = FeatureType.TYPE_PROFILE,
                trackingTabDefaultMigratedV1 = true,
            ),
        )
        val harness = createHarness(
            unreadResult = Result.success(ComposeUnRead()),
            initialUser = ComposeUser.Empty,
            initialToken = ComposeAuthToken.Empty,
            initialSettings = userRemovedTracking,
        )
        try {
            harness.userManager.awaitSettingsPreloaded()
            val after = harness.userManager.settings.homeTab
            assertEquals(FeatureType.TYPE_UNSET, after.tab4)
            assertTrue(after.trackingTabDefaultMigratedV1)
        } finally {
            harness.userManager.cancel()
        }
    }

    @Test
    fun betaInstallWithPersistedReleaseChannelMigratesOnceToPreview() = runBlocking {
        val legacyBetaSettings = ComposeSetting(
            network = ComposeSetting.NetworkConfig(
                updateChannel = SettingUpdateChannel.RELEASE,
                updateChannelDefaultMigratedV1 = false,
            ),
        )
        val harness = createHarness(
            unreadResult = Result.success(ComposeUnRead()),
            initialUser = ComposeUser.Empty,
            initialToken = ComposeAuthToken.Empty,
            initialSettings = legacyBetaSettings,
        )
        try {
            harness.userManager.awaitSettingsPreloaded(appVersionName = "0.0.1-beta.1")
            val migrated = harness.userManager.settings.network
            assertEquals(SettingUpdateChannel.PREVIEW, migrated.updateChannel)
            assertTrue(migrated.updateChannelDefaultMigratedV1)
        } finally {
            harness.userManager.cancel()
        }
    }

    @Test
    fun manualSwitchBackToReleaseAfterBetaMigrationIsPreservedAcrossRestarts() = runBlocking {
        val userChoseReleaseAfterMigration = ComposeSetting(
            network = ComposeSetting.NetworkConfig(
                updateChannel = SettingUpdateChannel.RELEASE,
                updateChannelDefaultMigratedV1 = true,
            ),
        )
        val harness = createHarness(
            unreadResult = Result.success(ComposeUnRead()),
            initialUser = ComposeUser.Empty,
            initialToken = ComposeAuthToken.Empty,
            initialSettings = userChoseReleaseAfterMigration,
        )
        try {
            harness.userManager.awaitSettingsPreloaded(appVersionName = "0.0.1-beta.1")
            val after = harness.userManager.settings.network
            assertEquals(SettingUpdateChannel.RELEASE, after.updateChannel)
            assertTrue(after.updateChannelDefaultMigratedV1)
        } finally {
            harness.userManager.cancel()
        }
    }

    @Test
    fun stableBuildDoesNotMigrateReleaseChannelToPreview() = runBlocking {
        val stableSettings = ComposeSetting(
            network = ComposeSetting.NetworkConfig(
                updateChannel = SettingUpdateChannel.RELEASE,
                updateChannelDefaultMigratedV1 = false,
            ),
        )
        val harness = createHarness(
            unreadResult = Result.success(ComposeUnRead()),
            initialUser = ComposeUser.Empty,
            initialToken = ComposeAuthToken.Empty,
            initialSettings = stableSettings,
        )
        try {
            harness.userManager.awaitSettingsPreloaded(appVersionName = "1.0.0")
            val after = harness.userManager.settings.network
            assertEquals(SettingUpdateChannel.RELEASE, after.updateChannel)
        } finally {
            harness.userManager.cancel()
        }
    }

    private fun createHarness(
        unreadResult: Result<ComposeUnRead>,
        initialUser: ComposeUser,
        initialToken: ComposeAuthToken,
        initialSettings: ComposeSetting? = null,
    ): Harness {
        val cacheRepository = InMemoryCacheRepository()
        val databaseRepository = InMemoryDatabaseRepository(currentUser = initialUser)
        val preferenceStore = PreferenceStore(cacheRepository, databaseRepository).apply {
            userInfo = initialUser
            userToken = initialToken
            if (initialSettings != null) {
                settings = initialSettings
            }
        }
        val cookieStorage = InMemoryCookiesStorage()
        val multiLevelCache = NoOpMultiLevelCache()
        val personalStateStore = PersonalStateStore()
        val userRepository = object : StubUserRepository() {
            override suspend fun fetchUserUnreadNotification(): Result<ComposeUnRead> = unreadResult
            override suspend fun fetchUserProfile(): Result<ComposeUser> = Result.success(signedInUser)
        }
        val userManager = UserManager(
            userRepository = userRepository,
            preferenceStore = preferenceStore,
            cookieStorage = cookieStorage,
            multiLevelCache = multiLevelCache,
            personalStateStore = personalStateStore,
        )
        return Harness(
            userManager = userManager,
            cookieStorage = cookieStorage,
            multiLevelCache = multiLevelCache,
            personalStateStore = personalStateStore,
        )
    }

    private data class Harness(
        val userManager: UserManager,
        val cookieStorage: InMemoryCookiesStorage,
        val multiLevelCache: NoOpMultiLevelCache,
        val personalStateStore: PersonalStateStore,
    )

    private companion object {
        val signedInUser = ComposeUser(
            id = 42L,
            username = "tester",
            nickname = "Tester",
            updateAt = 1_000L,
        )
        val activeToken = ComposeAuthToken(
            accessToken = "access-token",
            refreshToken = "refresh-token",
            expiresIn = 3600L,
            saveAt = 1_000L,
        )
    }
}
