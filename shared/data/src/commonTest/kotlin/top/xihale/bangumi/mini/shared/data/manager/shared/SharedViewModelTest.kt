package top.xihale.bangumi.mini.shared.data.manager.shared

import androidx.datastore.preferences.core.Preferences
import io.github.vinceglb.filekit.PlatformFile
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.KSerializer
import top.xihale.bangumi.mini.shared.core.exception.ApiHttpException
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.ReportReason
import top.xihale.bangumi.mini.shared.core.types.ReportType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.core.types.settings.SettingUpdateChannel
import top.xihale.bangumi.mini.shared.core.utils.ResultZip2
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeMap
import top.xihale.bangumi.mini.shared.data.api.client.cookie.BaseCookiesStorage
import top.xihale.bangumi.mini.shared.data.cache.CacheOptions
import top.xihale.bangumi.mini.shared.data.cache.CacheResult
import top.xihale.bangumi.mini.shared.data.cache.CacheStats
import top.xihale.bangumi.mini.shared.data.cache.MultiLevelCache
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.PreferenceStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.request.bgm.NextWebLoginParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.UpdatePrivacyParam
import top.xihale.bangumi.mini.shared.data.model.request.list.user.ListUserParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeAuthToken
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeFriend
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposePage
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReportResult
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeSetting
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeUnRead
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeUploadImage
import top.xihale.bangumi.mini.shared.data.model.response.bgm.home.ComposeHome
import top.xihale.bangumi.mini.shared.data.model.response.bgm.pm.ComposePmConversation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.pm.ComposePmMessageDetail
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeNotice
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserDisplay
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserEdit
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserPrivacy
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserServicesEdit
import top.xihale.bangumi.mini.shared.data.model.response.chore.ComposeAppRelease
import top.xihale.bangumi.mini.shared.data.model.response.chore.ComposeBangumiStatus
import top.xihale.bangumi.mini.shared.data.repository.CacheRepository
import top.xihale.bangumi.mini.shared.data.repository.ChoreRepository
import top.xihale.bangumi.mini.shared.data.repository.DatabaseRepository
import top.xihale.bangumi.mini.shared.data.repository.UserRepository
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController
import top.xihale.bangumi.mini.shared.data.usecase.CloudflareOptimizeUseCase
import top.xihale.bangumi.mini.shared.libnative.CloudflareProbeResult
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * [SharedViewModel.onCheckAppRelease] 手动与切换通道检查更新结果的单元测试。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SharedViewModelTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Default)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun manualCheckShowsUpdateDialogWhenNewerReleaseFoundEvenIfAutoNotifyDisabled() = runBlocking {
        val newerRelease = ComposeAppRelease(
            tagName = "v0.0.1-beta.2",
            body = "versionCode: 2026122201",
            isPreRelease = true,
        )
        val harness = createHarness(
            initialNetwork = ComposeSetting.NetworkConfig(
                updateChannel = SettingUpdateChannel.PREVIEW,
                updateNotify = false,
            ),
            releaseResult = Result.success(newerRelease),
        )
        try {
            val sideEffectDeferred = async {
                withTimeout(5_000L) {
                    harness.viewModel.container.sideEffectFlow.first()
                }
            }

            harness.viewModel.onCheckAppRelease().join()

            assertEquals(SharedEvent.OnShowAppUpdate, sideEffectDeferred.await())
            assertEquals(newerRelease, harness.viewModel.container.stateFlow.value.appRelease)
            assertFalse(harness.viewModel.container.stateFlow.value.isCheckingAppRelease)
            assertEquals(
                listOf(SettingUpdateChannel.PREVIEW to true),
                harness.choreRepository.releaseRequests,
            )
        } finally {
            harness.dispose()
        }
    }

    @Test
    fun manualCheckEmitsUpToDateWhenNoNewerReleaseExists() = runBlocking {
        val sameRelease = ComposeAppRelease(
            tagName = "v0.0.1-beta.1",
            body = "versionCode: 2026120718",
            isPreRelease = true,
        )
        val harness = createHarness(
            initialNetwork = ComposeSetting.NetworkConfig(
                updateChannel = SettingUpdateChannel.PREVIEW,
            ),
            releaseResult = Result.success(sameRelease),
        )
        try {
            val sideEffectDeferred = async {
                withTimeout(5_000L) {
                    harness.viewModel.container.sideEffectFlow.first()
                }
            }

            harness.viewModel.onCheckAppRelease().join()

            assertEquals(SharedEvent.OnAppReleaseUpToDate, sideEffectDeferred.await())
            assertEquals(ComposeAppRelease.Empty, harness.viewModel.container.stateFlow.value.appRelease)
            assertFalse(harness.viewModel.container.stateFlow.value.isCheckingAppRelease)
            assertEquals(
                listOf(SettingUpdateChannel.PREVIEW to true),
                harness.choreRepository.releaseRequests,
            )
        } finally {
            harness.dispose()
        }
    }

    @Test
    fun manualCheckEmitsFailureWhenEndpointReturns404() = runBlocking {
        val harness = createHarness(
            initialNetwork = ComposeSetting.NetworkConfig(
                updateChannel = SettingUpdateChannel.RELEASE,
            ),
            releaseResult = Result.failure(ApiHttpException(code = HttpStatusCode.NotFound.value)),
        )
        try {
            val sideEffectDeferred = async {
                withTimeout(5_000L) {
                    harness.viewModel.container.sideEffectFlow.first()
                }
            }

            harness.viewModel.onCheckAppRelease(channel = SettingUpdateChannel.RELEASE).join()

            assertEquals(SharedEvent.OnAppReleaseCheckFailed, sideEffectDeferred.await())
            assertFalse(harness.viewModel.container.stateFlow.value.isCheckingAppRelease)
            assertEquals(
                listOf(SettingUpdateChannel.RELEASE to true),
                harness.choreRepository.releaseRequests,
            )
        } finally {
            harness.dispose()
        }
    }

    private fun createHarness(
        initialNetwork: ComposeSetting.NetworkConfig,
        releaseResult: Result<ComposeAppRelease>,
    ): Harness {
        val cacheRepository = InMemoryCacheRepository()
        val databaseRepository = NoopDatabaseRepository()
        val preferenceStore = PreferenceStore(cacheRepository, databaseRepository).apply {
            settings = ComposeSetting(network = initialNetwork)
        }
        val userManager = UserManager(
            userRepository = NoopUserRepository(),
            preferenceStore = preferenceStore,
            cookieStorage = NoopCookiesStorage(),
            multiLevelCache = NoopMultiLevelCache(),
            personalStateStore = PersonalStateStore(),
        )
        val choreRepository = FakeChoreRepository(releaseResult)
        val viewModel = SharedViewModel(
            userManager = userManager,
            choreRepository = choreRepository,
            userRepository = NoopUserRepository(),
            cloudflareOptimizeUseCase = CloudflareOptimizeUseCase(choreRepository, userManager),
        ).apply {
            appVersionProvider = { 2026120718L to "0.0.1-beta.1" }
        }
        return Harness(
            viewModel = viewModel,
            userManager = userManager,
            choreRepository = choreRepository,
        )
    }

    private data class Harness(
        val viewModel: SharedViewModel,
        val userManager: UserManager,
        val choreRepository: FakeChoreRepository,
    ) {
        fun dispose() {
            viewModel.container.cancel()
            userManager.cancel()
        }
    }

    private class FakeChoreRepository(
        private val releaseResult: Result<ComposeAppRelease>,
    ) : ChoreRepository {
        val releaseRequests = mutableListOf<Pair<Int, Boolean>>()

        override suspend fun fetchAppRelease(
            @SettingUpdateChannel channel: Int,
            forceRefresh: Boolean,
        ): Result<ComposeAppRelease> {
            releaseRequests += channel to forceRefresh
            return releaseResult
        }

        override suspend fun fetchDns(hostname: String): Result<Pair<String, List<String>>> = error("Unused")
        override suspend fun checkHostReachable(hostUrl: String, timeoutMillis: Long): Boolean = true
        override suspend fun optimizeCloudflareIps(extraCandidates: List<String>): Result<List<CloudflareProbeResult>> = error("Unused")
        override suspend fun fetchPictureFileByUrl(url: String): Result<PlatformFile> = error("Unused")
        override suspend fun compressImageAndUpload(file: PlatformFile): Result<ComposeUploadImage> = error("Unused")
        override suspend fun compressImage(file: PlatformFile): Result<PlatformFile> = error("Unused")
        override suspend fun uploadImage(file: PlatformFile): Result<ComposeUploadImage> = error("Unused")
        override suspend fun translate(text: String, isHtml: Boolean): Result<String> = error("Unused")
        override suspend fun fetchBangumiStatus(): Result<ComposeBangumiStatus> = error("Unused")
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

    private class NoopDatabaseRepository : DatabaseRepository {
        override suspend fun fetchCurrentUser(): ComposeUser = ComposeUser.Empty
        override suspend fun sendSaveUser(composeUser: ComposeUser) = Unit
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

    private class NoopCookiesStorage : BaseCookiesStorage() {
        override fun storedCookieJsons(): List<String?> = emptyList()
        override fun inTransaction(block: () -> Unit) = block()
        override fun deleteCookie(name: String, domain: String, path: String?) = Unit
        override fun insertCookie(name: String, domain: String, path: String?, expires: Long?, cookieJson: String) = Unit
        override fun deleteExpiredCookies(timestamp: Long) = Unit
        override fun clearCookies() = Unit
    }

    private class NoopMultiLevelCache : MultiLevelCache {
        override suspend fun <T : Any> get(key: String, options: CacheOptions, deserializer: (ByteArray) -> T): CacheResult<T>? = null
        override suspend fun <T : Any> put(key: String, value: T, options: CacheOptions, serializer: (T) -> ByteArray) = Unit
        override suspend fun <T : Any> getOrFetch(
            key: String,
            options: CacheOptions,
            serializer: (T) -> ByteArray,
            deserializer: (ByteArray) -> T,
            fetcher: suspend () -> T,
        ): CacheResult<T> = error("Unused")

        override suspend fun remove(key: String) = Unit
        override suspend fun invalidatePrefix(prefix: String) = Unit
        override suspend fun invalidateNamespace(@CacheNamespace namespace: String) = Unit
        override suspend fun invalidateScope(@CacheScope scope: Int) = Unit
        override suspend fun invalidateTag(tag: String) = Unit
        override suspend fun pruneExpired(): Int = 0
        override suspend fun clearAll(): Long = 0L
        override suspend fun stats(): CacheStats = CacheStats()
        override suspend fun diskSizeBytes(): Long = 0L
    }

    private class NoopUserRepository : UserRepository {
        override suspend fun fetchUserUnreadNotification(): Result<ComposeUnRead> = Result.success(ComposeUnRead())
        override suspend fun fetchUserProfile(): Result<ComposeUser> = Result.success(ComposeUser.Empty)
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
        override suspend fun submitSendMessage(text: String, topic: String?, inputs: Map<String, String>): Result<Unit> = error("Unused")
        override suspend fun submitDeleteMessage(ids: SerializeList<Long>): Result<Unit> = error("Unused")
        override suspend fun submitReport(
            id: Long,
            @ReportType type: Int,
            @ReportReason reason: Int,
            comment: String,
        ): Result<ComposeReportResult> = error("Unused")
    }
}
