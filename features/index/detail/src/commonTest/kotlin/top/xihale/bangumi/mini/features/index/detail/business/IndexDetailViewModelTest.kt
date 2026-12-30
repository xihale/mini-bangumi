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
import top.xihale.bangumi.mini.shared.core.exception.ApiException
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.model.request.bgm.UpdateIndexParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.index.ComposeIndex
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.test.fixtures.StubIndexRepository
import top.xihale.bangumi.mini.shared.test.fixtures.TestUserManagerFactory
import top.xihale.bangumi.mini.shared.test.fixtures.awaitCondition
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
        val userManager = TestUserManagerFactory.create(user = selfUser)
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
            awaitCondition { viewModel.container.stateFlow.value.data.index.id == 77L }

            viewModel.onEvent(IndexDetailEvent.Action.OnUpdateIndex("新标题", "新简介", true))
            started.await()
            assertTrue(viewModel.container.stateFlow.value.data.updatingIndex)

            // 提交中重复点击应被单通道锁忽略
            viewModel.onEvent(IndexDetailEvent.Action.OnUpdateIndex("新标题", "新简介", true))
            delay(30)
            assertEquals(1, updateCalls)

            gate.complete(Result.failure(ApiException(message = "更新目录失败")))
            awaitCondition { !viewModel.container.stateFlow.value.data.updatingIndex }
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
        val userManager = TestUserManagerFactory.create(user = selfUser)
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
            awaitCondition { viewModel.container.stateFlow.value.data.index.id == 77L }

            viewModel.onEvent(IndexDetailEvent.Action.OnUpdateIndex("更新后标题", "更新后简介", true))
            awaitCondition {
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

    private open class FakeIndexRepository(
        private val index: ComposeIndex,
    ) : StubIndexRepository() {
        override suspend fun fetchIndexDetail(indexId: Long): Result<ComposeIndex> = Result.success(index)
        override suspend fun fetchIndexComments(indexId: Long): Result<List<ComposeReply>> = Result.success(emptyList())
        override suspend fun submitUpdateIndex(indexId: Long, param: UpdateIndexParam): Result<Unit> = Result.success(Unit)
        override suspend fun submitDeleteIndex(indexId: Long): Result<Unit> = Result.success(Unit)
    }
}
