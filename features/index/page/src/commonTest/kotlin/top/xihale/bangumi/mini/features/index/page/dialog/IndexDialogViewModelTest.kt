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
import top.xihale.bangumi.mini.shared.core.exception.ApiException
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.types.IndexCatType
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CreateIndexParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.IndexCreateParam
import top.xihale.bangumi.mini.shared.data.model.response.base.ComposeId
import top.xihale.bangumi.mini.shared.data.model.response.bgm.index.ComposeIndex
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.test.fixtures.StubIndexRepository
import top.xihale.bangumi.mini.shared.test.fixtures.TestUserManagerFactory
import top.xihale.bangumi.mini.shared.test.fixtures.awaitCondition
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
        val userManager = TestUserManagerFactory.create(user = selfUser)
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
            awaitCondition { repo.fetchCreatedCalls >= 1 }

            viewModel.onEvent(IndexDialogEvent.Action.OnCreateIndex("我的目录", "简介", true))
            started.await()
            assertTrue(viewModel.container.stateFlow.value.data.creatingIndex)

            // 提交中重复点击应被单通道锁忽略
            viewModel.onEvent(IndexDialogEvent.Action.OnCreateIndex("我的目录", "简介", true))
            delay(30)
            assertEquals(1, createCalls)

            gate.complete(Result.failure(ApiException(message = "创建目录失败")))
            awaitCondition { !viewModel.container.stateFlow.value.data.creatingIndex }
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
        val userManager = TestUserManagerFactory.create(user = selfUser)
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
            awaitCondition { repo.fetchCreatedCalls >= 1 }

            viewModel.onEvent(IndexDialogEvent.Action.OnCreateIndex("新目录", "内容", false))
            awaitCondition {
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

    private open class FakeIndexRepository : StubIndexRepository() {
        var fetchCreatedCalls = 0

        override suspend fun fetchUserCreatedIndex(username: String): Result<List<ComposeIndex>> {
            fetchCreatedCalls += 1
            return Result.success(emptyList())
        }

        override suspend fun submitIndexAddRelated(indexId: Long, param: IndexCreateParam): Result<Unit> = Result.success(Unit)
        override suspend fun submitCreateIndex(param: CreateIndexParam): Result<ComposeId> = Result.success(ComposeId(id = 1L))
    }
}
