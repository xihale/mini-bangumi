package top.xihale.bangumi.mini.features.index.page.dialog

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
import top.xihale.bangumi.mini.shared.core.types.IndexCatType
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
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * [IndexDialogViewModel] 新建目录弹窗结果驱动关闭与单一错误提示单元测试。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class IndexDialogViewModelTest {

    private val selfUser = ComposeUser(id = 1L, username = "alice", nickname = "Alice")

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Default)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun onCreateIndexFailureKeepsDialogOpenAndEmitsSingleErrorToast() = runBlocking {
        val gate = CompletableDeferred<Result<ComposeId>>()
        val started = CompletableDeferred<Unit>()
        var createCalls = 0
        val repo = object : FakeIndexRepository() {
            override suspend fun submitCreateIndex(param: CreateIndexParam): Result<ComposeId> {
                createCalls += 1
                started.complete(Unit)
                return gate.await()
            }
        }
        val userManager = createUserManager(selfUser)
        val effects = mutableListOf<UiSideEffect<IndexDialogSideEffect>>()
        val viewModel = IndexDialogViewModel(
            indexRepository = repo,
            param = IndexCreateParam(cat = IndexCatType.SUBJECT, sid = 100L),
            userManager = userManager,
        ).apply {
            stringResolver = { "ok" }
        }
        val stateCollector = launch { viewModel.container.stateFlow.collect {} }
        val collector = launch {
            viewModel.container.sideEffectFlow.collect { effects += it }
        }
        try {
            awaitUntil { repo.fetchCreatedCalls >= 1 }

            viewModel.onEvent(IndexDialogEvent.Action.OnCreateIndex("我的目录", "简介", true))
            started.await()
            assertTrue(viewModel.container.stateFlow.value.data.creatingIndex)

            // 提交中重复点击应被单通道锁忽略
            viewModel.onEvent(IndexDialogEvent.Action.OnCreateIndex("我的目录", "简介", true))
            delay(30)
            assertEquals(1, createCalls)

            gate.complete(Result.failure(ApiException(message = "创建目录失败")))
            awaitUntil { !viewModel.container.stateFlow.value.data.creatingIndex }
            delay(30)

            assertFalse(viewModel.container.stateFlow.value.data.creatingIndex)
            assertFalse(
                effects.contains(UiSideEffect.Wrapped(IndexDialogSideEffect.OnCreateIndexSuccess)),
                "创建失败时不应发出关闭弹窗副作用",
            )
            val toasts = effects.filterIsInstance<UiSideEffect.Toast<IndexDialogSideEffect>>()
            assertEquals(listOf("创建目录失败"), toasts.map { it.message })
        } finally {
            stateCollector.cancel()
            collector.cancel()
            userManager.cancel()
        }
    }

    @Test
    fun onCreateIndexSuccessEmitsCloseSideEffectAndResetsSubmitting() = runBlocking {
        val repo = object : FakeIndexRepository() {
            override suspend fun submitCreateIndex(param: CreateIndexParam): Result<ComposeId> {
                return Result.success(ComposeId(id = 55L))
            }
        }
        val userManager = createUserManager(selfUser)
        val effects = mutableListOf<UiSideEffect<IndexDialogSideEffect>>()
        val viewModel = IndexDialogViewModel(
            indexRepository = repo,
            param = IndexCreateParam(cat = IndexCatType.SUBJECT, sid = 100L),
            userManager = userManager,
        ).apply {
            stringResolver = { "创建成功" }
        }
        val stateCollector = launch { viewModel.container.stateFlow.collect {} }
        val collector = launch {
            viewModel.container.sideEffectFlow.collect { effects += it }
        }
        try {
            awaitUntil { repo.fetchCreatedCalls >= 1 }

            viewModel.onEvent(IndexDialogEvent.Action.OnCreateIndex("新目录", "内容", false))
            awaitUntil {
                effects.contains(UiSideEffect.Wrapped(IndexDialogSideEffect.OnCreateIndexSuccess)) &&
                    !viewModel.container.stateFlow.value.data.creatingIndex
            }

            assertFalse(viewModel.container.stateFlow.value.data.creatingIndex)
            assertTrue(effects.contains(UiSideEffect.Wrapped(IndexDialogSideEffect.OnCreateIndexSuccess)))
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

    private open class FakeIndexRepository : IndexRepository {
        var fetchCreatedCalls = 0

        override fun fetchIndexPager(param: ListIndexParam): MemoryPagingController<ComposeIndex, Long> = error("Unused")
        override fun fetchIndexRelatePager(param: ListIndexRelatedParam): MemoryPagingController<ComposeIndexRelated, Long> = error("Unused")
        override suspend fun fetchUserCreatedIndex(username: String): Result<List<ComposeIndex>> {
            fetchCreatedCalls += 1
            return Result.success(emptyList())
        }
        override suspend fun fetchIndexDetail(indexId: Long): Result<ComposeIndex> = error("Unused")
        override suspend fun fetchIndexComments(indexId: Long): Result<List<ComposeReply>> = error("Unused")
        override suspend fun submitBookmarkOrCancelIndex(indexId: Long, bookmarked: Boolean): Result<Boolean> = error("Unused")
        override suspend fun submitIndexAddRelated(indexId: Long, param: IndexCreateParam): Result<Unit> = Result.success(Unit)
        override suspend fun submitCreateIndex(param: CreateIndexParam): Result<ComposeId> = Result.success(ComposeId(id = 1L))
        override suspend fun submitUpdateIndex(indexId: Long, param: UpdateIndexParam): Result<Unit> = error("Unused")
        override suspend fun submitDeleteIndex(indexId: Long): Result<Unit> = error("Unused")
        override suspend fun submitDeleteIndexRelated(indexId: Long, relatedId: Long): Result<Unit> = error("Unused")
        override suspend fun submitIndexComment(indexId: Long, content: String, turnstile: String, replyTo: Long?): Result<ComposeId> = error("Unused")
    }
}
