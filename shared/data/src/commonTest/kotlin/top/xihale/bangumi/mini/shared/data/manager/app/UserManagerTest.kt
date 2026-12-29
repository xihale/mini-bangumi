package top.xihale.bangumi.mini.shared.data.manager.app

import androidx.datastore.preferences.core.Preferences
import io.ktor.http.Cookie
import io.ktor.http.Url
import io.ktor.util.date.GMTDate
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import kotlinx.serialization.KSerializer
import top.xihale.bangumi.mini.shared.core.exception.ApiHttpException
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.FeatureType
import top.xihale.bangumi.mini.shared.core.types.ReportReason
import top.xihale.bangumi.mini.shared.core.types.ReportType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.core.types.settings.SettingUpdateChannel
import top.xihale.bangumi.mini.shared.core.utils.ResultZip2
import top.xihale.bangumi.mini.shared.core.utils.defaultJson
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeMap
import top.xihale.bangumi.mini.shared.data.api.client.cookie.BaseCookiesStorage
import top.xihale.bangumi.mini.shared.data.cache.CacheOptions
import top.xihale.bangumi.mini.shared.data.cache.CacheResult
import top.xihale.bangumi.mini.shared.data.cache.CacheStats
import top.xihale.bangumi.mini.shared.data.cache.MultiLevelCache
import top.xihale.bangumi.mini.shared.data.model.request.bgm.NextWebLoginParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.UpdatePrivacyParam
import top.xihale.bangumi.mini.shared.data.model.request.list.user.ListUserParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeAuthToken
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeFriend
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposePage
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReportResult
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeSetting
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeUnRead
import top.xihale.bangumi.mini.shared.data.model.response.bgm.home.ComposeHome
import top.xihale.bangumi.mini.shared.data.model.response.bgm.pm.ComposePmConversation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.pm.ComposePmMessageDetail
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeNotice
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserDisplay
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserEdit
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserPrivacy
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserServicesEdit
import top.xihale.bangumi.mini.shared.data.repository.CacheRepository
import top.xihale.bangumi.mini.shared.data.repository.DatabaseRepository
import top.xihale.bangumi.mini.shared.data.repository.UserRepository
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController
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
        val databaseRepository = InMemoryDatabaseRepository(initialUser)
        val preferenceStore = PreferenceStore(cacheRepository, databaseRepository).apply {
            userInfo = initialUser
            userToken = initialToken
            if (initialSettings != null) {
                settings = initialSettings
            }
        }
        val cookieStorage = FakeCookiesStorage()
        val multiLevelCache = RecordingMultiLevelCache()
        val personalStateStore = PersonalStateStore()
        val userRepository = StubUserRepository(unreadResult)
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
        val cookieStorage: FakeCookiesStorage,
        val multiLevelCache: RecordingMultiLevelCache,
        val personalStateStore: PersonalStateStore,
    )

    private class FakeCookiesStorage : BaseCookiesStorage() {
        val rows = mutableListOf<Row>()
        var clearCalls = 0

        override fun storedCookieJsons(): List<String?> = rows.map { it.json }

        override fun inTransaction(block: () -> Unit) = block()

        override fun deleteCookie(name: String, domain: String, path: String?) {
            rows.removeAll { it.name == name && it.domain == domain && it.path == path }
        }

        override fun insertCookie(
            name: String,
            domain: String,
            path: String?,
            expires: Long?,
            cookieJson: String,
        ) {
            rows += Row(name, domain, path, expires, cookieJson)
        }

        override fun deleteExpiredCookies(timestamp: Long) {
            rows.removeAll { row -> row.expires != null && row.expires <= timestamp }
        }

        override fun clearCookies() {
            clearCalls += 1
            rows.clear()
        }

        data class Row(
            val name: String,
            val domain: String,
            val path: String?,
            val expires: Long?,
            val json: String,
        )
    }

    private class InMemoryCacheRepository : CacheRepository {
        private val store = mutableMapOf<Preferences.Key<*>, Any>()

        @Suppress("UNCHECKED_CAST")
        override fun <T : Any> readSync(key: Preferences.Key<T>): T? = store[key] as? T

        @Suppress("UNCHECKED_CAST")
        override fun <T : Any> readSync(key: Preferences.Key<T>, default: T): T =
            (store[key] as? T) ?: default

        override suspend fun <T : Any> read(key: Preferences.Key<T>): T? = readSync(key)

        override suspend fun <T : Any> write(key: Preferences.Key<T>, value: T): Result<Unit> {
            store[key] = value
            return Result.success(Unit)
        }

        override fun <T : Any> writeAsync(key: Preferences.Key<T>, value: T) {
            store[key] = value
        }
    }

    private class InMemoryDatabaseRepository(
        private var currentUser: ComposeUser,
    ) : DatabaseRepository {
        override suspend fun fetchCurrentUser(): ComposeUser = currentUser
        override suspend fun sendSaveUser(composeUser: ComposeUser) {
            currentUser = composeUser
        }

        override suspend fun getString(key: String, default: String): String = default
        override suspend fun getBoolean(key: String, default: Boolean): Boolean = default
        override suspend fun getLong(key: String, default: Long): Long = default
        override suspend fun getShort(key: String, default: Short): Short = default
        override suspend fun getInt(key: String, default: Int): Int = default
        override suspend fun getFloat(key: String, default: Float): Float = default
        override suspend fun <T> get(key: String, default: T, deserializable: KSerializer<T>): T = default
        override suspend fun put(key: String, value: String) = Unit
        override suspend fun put(key: String, value: Boolean) = Unit
        override suspend fun put(key: String, value: Long) = Unit
        override suspend fun put(key: String, value: Short) = Unit
        override suspend fun put(key: String, value: Int) = Unit
        override suspend fun put(key: String, value: Float) = Unit
        override suspend fun <T> put(key: String, data: T, serializable: KSerializer<T>) = Unit
        override suspend fun clearSubjectPreviewMappings() = Unit
        override suspend fun deleteExpiredSerializable(expireBeforeMs: Long) = Unit
        override suspend fun querySearchHistory(): List<String> = emptyList()
        override suspend fun saveSearchHistory(keyword: String, timestamp: Long) = Unit
        override suspend fun deleteSearchHistory(keyword: String) = Unit
        override suspend fun clearSearchHistory() = Unit
    }

    private class RecordingMultiLevelCache : MultiLevelCache {
        val invalidatedScopes = mutableListOf<Int>()

        override suspend fun <T : Any> get(
            key: String,
            options: CacheOptions,
            deserializer: (ByteArray) -> T,
        ): CacheResult<T>? = null

        override suspend fun <T : Any> put(
            key: String,
            value: T,
            options: CacheOptions,
            serializer: (T) -> ByteArray,
        ) = Unit

        override suspend fun <T : Any> getOrFetch(
            key: String,
            options: CacheOptions,
            serializer: (T) -> ByteArray,
            deserializer: (ByteArray) -> T,
            fetcher: suspend () -> T,
        ): CacheResult<T> = error("Not used in test")

        override suspend fun remove(key: String) = Unit
        override suspend fun invalidatePrefix(prefix: String) = Unit
        override suspend fun invalidateNamespace(@CacheNamespace namespace: String) = Unit
        override suspend fun invalidateScope(@CacheScope scope: Int) {
            invalidatedScopes += scope
        }

        override suspend fun invalidateTag(tag: String) = Unit
        override suspend fun pruneExpired(): Int = 0
        override suspend fun clearAll(): Long = 0L
        override suspend fun stats(): CacheStats = CacheStats()
        override suspend fun diskSizeBytes(): Long = 0L
    }

    private class StubUserRepository(
        private val unreadResult: Result<ComposeUnRead>,
    ) : UserRepository {
        override suspend fun fetchUserUnreadNotification(): Result<ComposeUnRead> = unreadResult
        override suspend fun fetchUserProfile(): Result<ComposeUser> = Result.success(signedInUser)

        override fun fetchUserPmConversationPager(): MemoryPagingController<ComposePmConversation, Long> = error("Unused")
        override fun fetchUserPager(param: ListUserParam): MemoryPagingController<ComposeUserDisplay, String> = error("Unused")
        override suspend fun fetchUserHomeInfo(): Result<ComposeHome> = error("Unused")
        override suspend fun fetchUserInfo(username: String): Result<ComposeUser> = error("Unused")
        override suspend fun fetchSelfFriends(): Result<List<ComposeFriend>> = error("Unused")
        override suspend fun fetchUserList(param: ListUserParam): Result<List<ComposeUserDisplay>> = error("Unused")
        override suspend fun fetchUserListByPage(param: ListUserParam, offset: Int, limit: Int): ComposePage<ComposeUserDisplay> = error("Unused")
        override suspend fun fetchUserEditInfo(): Result<ResultZip2<ComposeUserEdit, ComposeUserServicesEdit>> = error("Unused")
        override suspend fun fetchUserPrivacy(): Result<ComposeUserPrivacy> = error("Unused")
        override suspend fun fetchUserNotify(unread: Boolean?): Result<List<ComposeNotice>> = error("Unused")
        override suspend fun fetchUserPmConversation(page: Int): Result<List<ComposePmConversation>> = error("Unused")
        override suspend fun fetchUserPmMessage(id: Long, thread: Long): Result<ComposePmMessageDetail> = error("Unused")
        override suspend fun fetchUserCollectionSubject(
            username: String,
            @SubjectType subjectType: Int,
            @CollectionType type: Int,
            offset: Int,
            limit: Int,
        ): Result<List<ComposeSubjectRelation>> = error("Unused")
        override suspend fun submitLogin(param: NextWebLoginParam): Result<ComposeUser> = error("Unused")
        override suspend fun submitUserPrivacy(privacy: UpdatePrivacyParam): Result<ComposeUserPrivacy> = error("Unused")
        override suspend fun submitRequestToken(formHash: String): Result<ComposeAuthToken> = error("Unused")
        override suspend fun submitUserInfoUpdate(
            avatarBytes: ByteArray,
            items: Map<String, String>,
            networkItems: SerializeMap<String, String>,
        ): Result<Unit> = error("Unused")
        override suspend fun submitMarkNotificationRead(notificationId: Long): Result<Unit> = error("Unused")
        override suspend fun submitMarkAllNotificationRead(): Result<Unit> = error("Unused")
        override suspend fun submitSendMessage(
            text: String,
            topic: String?,
            inputs: Map<String, String>,
        ): Result<Unit> = error("Unused")
        override suspend fun submitDeleteMessage(ids: SerializeList<Long>): Result<Unit> = error("Unused")
        override suspend fun submitReport(
            id: Long,
            @ReportType type: Int,
            @ReportReason reason: Int,
            comment: String,
        ): Result<ComposeReportResult> = error("Unused")
    }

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
