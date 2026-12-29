package top.xihale.bangumi.mini.shared.data.manager.shared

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
import top.xihale.bangumi.mini.shared.core.exception.ApiHttpException
import top.xihale.bangumi.mini.shared.core.types.settings.SettingUpdateChannel
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.PreferenceStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeSetting
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeUnRead
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.model.response.chore.ComposeAppRelease
import top.xihale.bangumi.mini.shared.data.usecase.CloudflareOptimizeUseCase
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
        val databaseRepository = InMemoryDatabaseRepository()
        val preferenceStore = PreferenceStore(cacheRepository, databaseRepository).apply {
            settings = ComposeSetting(network = initialNetwork)
        }
        val userRepository = object : StubUserRepository() {
            override suspend fun fetchUserUnreadNotification(): Result<ComposeUnRead> = Result.success(ComposeUnRead())
            override suspend fun fetchUserProfile(): Result<ComposeUser> = Result.success(ComposeUser.Empty)
        }
        val userManager = UserManager(
            userRepository = userRepository,
            preferenceStore = preferenceStore,
            cookieStorage = NoOpCookiesStorage(),
            multiLevelCache = NoOpMultiLevelCache(),
            personalStateStore = PersonalStateStore(),
        )
        val choreRepository = FakeChoreRepository(releaseResult)
        val viewModel = SharedViewModel(
            userManager = userManager,
            choreRepository = choreRepository,
            userRepository = userRepository,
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
    ) : StubChoreRepository() {
        val releaseRequests = mutableListOf<Pair<Int, Boolean>>()

        override suspend fun fetchAppRelease(
            @SettingUpdateChannel channel: Int,
            forceRefresh: Boolean,
        ): Result<ComposeAppRelease> {
            releaseRequests += channel to forceRefresh
            return releaseResult
        }

        override suspend fun checkHostReachable(hostUrl: String, timeoutMillis: Long): Boolean = true
    }
}
