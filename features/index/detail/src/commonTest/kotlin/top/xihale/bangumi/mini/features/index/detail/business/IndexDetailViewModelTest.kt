package top.xihale.bangumi.mini.features.index.detail.business

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import top.xihale.bangumi.mini.shared.core.exception.ApiException
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.PreferenceStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CreateIndexParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.IndexCreateParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.UpdateIndexParam
import top.xihale.bangumi.mini.shared.data.model.request.list.index.ListIndexParam
import top.xihale.bangumi.mini.shared.data.model.request.list.index.ListIndexRelatedParam
import top.xihale.bangumi.mini.shared.data.model.response.base.ComposeId
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeSetting
import top.xihale.bangumi.mini.shared.data.model.response.bgm.index.ComposeIndex
import top.xihale.bangumi.mini.shared.data.model.response.bgm.index.ComposeIndexRelated
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.repository.IndexRepository
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryCacheRepository
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryDatabaseRepository
import top.xihale.bangumi.mini.shared.test.fixtures.NoOpCookiesStorage
import top.xihale.bangumi.mini.shared.test.fixtures.NoOpMultiLevelCache
import top.xihale.bangumi.mini.shared.test.fixtures.StubUserRepository
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * [IndexDetailViewModel] 目录编辑结果驱动关闭与单一错误提示单元测试。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class IndexDetailViewModelTest {

    private val selfUser = ComposeUser(id = 1L, username = "alice", nickname = "Alice")
    private val initialIndex = ComposeIndex(
        id = 77L,
        title = "原标题",
        desc = "原简介",
        private = false,
        creator = selfUser,
    )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Default)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun onUpdateIndexFailureKeepsIndexIntactAndDoesNotEmitCloseSideEffect() = runBlocking {
        val gate = CompletableDeferred<Result<Unit>>()
        val started = CompletableDeferred<Unit>()
        var updateCalls = 0
        val repo = object : FakeIndexRepository(initialIndex) {
            override suspend fun submitUpdateIndex(indexId: Long, param: UpdateIndexParam): Result<Unit> {
                updateCalls += 1
                started.complete(Unit)
                return gate.await()
            }
        }
        val userManager = createUserManager(selfUser)
        val effects = mutableListOf<UiSideEffect<IndexDetailSideEffect>>()
        val viewModel = IndexDetailViewModel(
            args = Screen.IndexDetail(id = 77L),
            indexRepository = repo,
            userManager = userManager,
            personalStateStore = PersonalStateStore(),
        ).apply {
            stringResolver = { _, _ -> "text" }
        }
        val stateCollector = launch { viewModel.container.stateFlow.collect {} }
        val collector = launch {
            viewModel.container.sideEffectFlow.collect { effects += it }
        }
        try {
            awaitUntil { viewModel.container.stateFlow.value.data.index.id == 77L }

            viewModel.onEvent(IndexDetailEvent.Action.OnUpdateIndex("新标题", "新简介", true))
            started.await()
            assertTrue(viewModel.container.stateFlow.value.data.updatingIndex)

            // 提交中重复点击应被单通道锁忽略
            viewModel.onEvent(IndexDetailEvent.Action.OnUpdateIndex("新标题", "新简介", true))
            delay(30)
            assertEquals(1, updateCalls)

            gate.complete(Result.failure(ApiException(message = "更新目录失败")))
            awaitUntil { !viewModel.container.stateFlow.value.data.updatingIndex }
            delay(30)

            val data = viewModel.container.stateFlow.value.data
            assertFalse(data.updatingIndex)
            assertEquals("原标题", data.index.title)
            assertEquals("原简介", data.index.desc)
            assertFalse(data.index.private)
            assertFalse(
                effects.contains(UiSideEffect.Wrapped(IndexDetailSideEffect.OnUpdateIndexSuccess)),
                "更新失败时不应发出关闭编辑弹窗副作用",
            )
            val toasts = effects.filterIsInstance<UiSideEffect.Toast<IndexDetailSideEffect>>()
            assertEquals(listOf("更新目录失败"), toasts.map { it.message })
        } finally {
            stateCollector.cancel()
            collector.cancel()
            userManager.cancel()
        }
    }

    @Test
    fun onUpdateIndexSuccessUpdatesStateAndEmitsCloseSideEffect() = runBlocking {
        val repo = object : FakeIndexRepository(initialIndex) {
            override suspend fun submitUpdateIndex(indexId: Long, param: UpdateIndexParam): Result<Unit> {
                return Result.success(Unit)
            }
        }
        val userManager = createUserManager(selfUser)
        val effects = mutableListOf<UiSideEffect<IndexDetailSideEffect>>()
        val viewModel = IndexDetailViewModel(
            args = Screen.IndexDetail(id = 77L),
            indexRepository = repo,
            userManager = userManager,
            personalStateStore = PersonalStateStore(),
        ).apply {
            stringResolver = { _, _ -> "更新成功" }
        }
        val stateCollector = launch { viewModel.container.stateFlow.collect {} }
        val collector = launch {
            viewModel.container.sideEffectFlow.collect { effects += it }
        }
        try {
            awaitUntil { viewModel.container.stateFlow.value.data.index.id == 77L }

            viewModel.onEvent(IndexDetailEvent.Action.OnUpdateIndex("更新后标题", "更新后简介", true))
            awaitUntil {
                effects.contains(UiSideEffect.Wrapped(IndexDetailSideEffect.OnUpdateIndexSuccess)) &&
                    !viewModel.container.stateFlow.value.data.updatingIndex
            }

            val data = viewModel.container.stateFlow.value.data
            assertFalse(data.updatingIndex)
            assertEquals("更新后标题", data.index.title)
            assertEquals("更新后简介", data.index.desc)
            assertTrue(data.index.private)
            assertTrue(effects.contains(UiSideEffect.Wrapped(IndexDetailSideEffect.OnUpdateIndexSuccess)))
        } finally {
            stateCollector.cancel()
            collector.cancel()
            userManager.cancel()
        }
    }

    private suspend fun awaitUntil(timeoutMs: Long = 2_000L, predicate: () -> Boolean) {
        withTimeout(timeoutMs) {
            while (!predicate()) {
                delay(10)
            }
        }
    }

    private fun createUserManager(user: ComposeUser): UserManager {
        val preferenceStore = PreferenceStore(
            cacheRepository = InMemoryCacheRepository(),
            databaseRepository = InMemoryDatabaseRepository(currentUser = user),
        ).apply {
            userInfo = user
            settings = ComposeSetting.Default
        }
        return UserManager(
            userRepository = StubUserRepository(),
            preferenceStore = preferenceStore,
            cookieStorage = NoOpCookiesStorage(),
            multiLevelCache = NoOpMultiLevelCache(),
            personalStateStore = PersonalStateStore(),
        )
    }

    private open class FakeIndexRepository(
        private val index: ComposeIndex,
    ) : IndexRepository {
        override fun fetchIndexPager(param: ListIndexParam): MemoryPagingController<ComposeIndex, Long> = error("Unused")
        override fun fetchIndexRelatePager(param: ListIndexRelatedParam): MemoryPagingController<ComposeIndexRelated, Long> = error("Unused")
        override suspend fun fetchUserCreatedIndex(username: String): Result<List<ComposeIndex>> = error("Unused")
        override suspend fun fetchIndexDetail(indexId: Long): Result<ComposeIndex> = Result.success(index)
        override suspend fun fetchIndexComments(indexId: Long): Result<List<ComposeReply>> = Result.success(emptyList())
        override suspend fun submitBookmarkOrCancelIndex(indexId: Long, bookmarked: Boolean): Result<Boolean> = error("Unused")
        override suspend fun submitIndexAddRelated(indexId: Long, param: IndexCreateParam): Result<Unit> = error("Unused")
        override suspend fun submitCreateIndex(param: CreateIndexParam): Result<ComposeId> = error("Unused")
        override suspend fun submitUpdateIndex(indexId: Long, param: UpdateIndexParam): Result<Unit> = Result.success(Unit)
        override suspend fun submitDeleteIndex(indexId: Long): Result<Unit> = Result.success(Unit)
        override suspend fun submitDeleteIndexRelated(indexId: Long, relatedId: Long): Result<Unit> = error("Unused")
        override suspend fun submitIndexComment(indexId: Long, content: String, turnstile: String, replyTo: Long?): Result<ComposeId> = error("Unused")
    }
}
