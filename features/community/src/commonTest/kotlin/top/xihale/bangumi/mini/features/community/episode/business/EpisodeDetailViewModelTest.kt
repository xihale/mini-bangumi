package top.xihale.bangumi.mini.features.community.episode.business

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
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.PreferenceStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.request.list.topic.ListTopicParam
import top.xihale.bangumi.mini.shared.data.model.response.base.ComposeId
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeSetting
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.ComposeReaction
import top.xihale.bangumi.mini.shared.data.model.response.bgm.topic.ComposeTopicDetail
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.repository.TopicRepository
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryCacheRepository
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryDatabaseRepository
import top.xihale.bangumi.mini.shared.test.fixtures.NoOpCookiesStorage
import top.xihale.bangumi.mini.shared.test.fixtures.NoOpMultiLevelCache
import top.xihale.bangumi.mini.shared.test.fixtures.StubSubjectRepository
import top.xihale.bangumi.mini.shared.test.fixtures.StubUserRepository
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * [EpisodeDetailViewModel] 贴贴并发锁与单条评论回滚单元测试。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class EpisodeDetailViewModelTest {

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
    fun onClickReactionBlocksOverlappingSameCommentAndPreservesConcurrentOtherCommentOnFailure() = runBlocking {
        val gateA = CompletableDeferred<Result<Unit>>()
        val gateB = CompletableDeferred<Result<Unit>>()
        val startedA = CompletableDeferred<Unit>()
        val startedB = CompletableDeferred<Unit>()
        val callCounts = mutableMapOf<Long, Int>()

        val subjectRepo = object : StubSubjectRepository() {
            override suspend fun fetchSubjectEpisode(episodeId: Long): Result<ComposeEpisode> {
                return Result.success(ComposeEpisode(id = episodeId, name = "EP 1"))
            }

            override suspend fun fetchSubjectEpisodeComments(episodeId: Long): Result<List<ComposeReply>> {
                return Result.success(
                    listOf(
                        ComposeReply(id = 101L),
                        ComposeReply(id = 102L),
                    )
                )
            }

            override suspend fun submitEpisodeCommentReaction(commentId: Long, value: String?): Result<Unit> {
                callCounts[commentId] = (callCounts[commentId] ?: 0) + 1
                return when (commentId) {
                    101L -> {
                        startedA.complete(Unit)
                        gateA.await()
                    }
                    102L -> {
                        startedB.complete(Unit)
                        gateB.await()
                    }
                    else -> Result.success(Unit)
                }
            }
        }
        val userManager = createUserManager(selfUser)
        val viewModel = EpisodeDetailViewModel(
            args = Screen.EpisodeDetail(episodeId = 500L),
            subjectRepository = subjectRepo,
            topicRepository = UnusedTopicRepository(),
            userManager = userManager,
        )
        val stateCollector = launch { viewModel.container.stateFlow.collect {} }
        try {
            awaitUntil { viewModel.container.stateFlow.value.data.comments.size == 2 }

            val reaction140 = ComposeReaction(value = "140")
            val reaction141 = ComposeReaction(value = "141")

            viewModel.onEvent(EpisodeDetailEvent.Action.OnClickReaction(101L, reaction140))
            startedA.await()

            // 同一评论重入被拦截
            viewModel.onEvent(EpisodeDetailEvent.Action.OnClickReaction(101L, reaction140))
            delay(30)
            assertEquals(1, callCounts[101L])

            // 另一条评论允许并发执行
            viewModel.onEvent(EpisodeDetailEvent.Action.OnClickReaction(102L, reaction141))
            startedB.await()
            assertEquals(1, callCounts[102L])

            gateB.complete(Result.success(Unit))
            gateA.complete(Result.failure(ApiException(message = "剧集贴贴失败")))

            awaitUntil {
                val comments = viewModel.container.stateFlow.value.data.comments
                comments.first { it.id == 101L }.reactions.isEmpty()
            }

            val finalComments = viewModel.container.stateFlow.value.data.comments
            assertTrue(finalComments.first { it.id == 101L }.reactions.isEmpty())
            val commentBReactions = finalComments.first { it.id == 102L }.reactions
            assertEquals(1, commentBReactions.size)
            assertEquals("141", commentBReactions.single().value)
            assertEquals(listOf("alice"), commentBReactions.single().users.map { it.username })
        } finally {
            stateCollector.cancel()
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

    private class UnusedTopicRepository : TopicRepository {
        override fun fetchTopicPager(param: ListTopicParam): MemoryPagingController<ComposeTopicDetail, Long> = error("Unused")
        override suspend fun fetchTopicDetail(topicId: Long, type: String): Result<ComposeTopicDetail> = error("Unused")
        override suspend fun deleteComment(type: String, commentId: Long): Result<Unit> = Result.success(Unit)
        override suspend fun submitGroupReaction(commentId: Long, value: String?): Result<Unit> = error("Unused")
        override suspend fun submitSubjectReaction(commentId: Long, value: String?): Result<Unit> = error("Unused")
        override suspend fun submitSubjectCommentReaction(commentId: Long, value: String?): Result<Unit> = error("Unused")
        override suspend fun submitGroupComment(topicId: Long, content: String, turnstile: String, replyTo: Long?): Result<ComposeId> = error("Unused")
        override suspend fun submitSubjectComment(topicId: Long, content: String, turnstile: String, replyTo: Long?): Result<ComposeId> = error("Unused")
        override suspend fun submitSubjectEpisodeComment(episodeId: Long, content: String, turnstile: String, replyTo: Long?): Result<ComposeId> = error("Unused")
        override suspend fun submitCreateSubjectTopic(subjectId: Int, title: String, content: String, turnstile: String): Result<ComposeId> = error("Unused")
    }
}
