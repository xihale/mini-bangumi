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
import top.xihale.bangumi.mini.shared.core.exception.ApiException
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.ComposeReaction
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.test.fixtures.StubSubjectRepository
import top.xihale.bangumi.mini.shared.test.fixtures.StubTopicRepository
import top.xihale.bangumi.mini.shared.test.fixtures.TestUserManagerFactory
import top.xihale.bangumi.mini.shared.test.fixtures.awaitCondition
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
        val userManager = TestUserManagerFactory.create(user = selfUser)
        val viewModel = EpisodeDetailViewModel(
            args = Screen.EpisodeDetail(episodeId = 500L),
            subjectRepository = subjectRepo,
            topicRepository = StubTopicRepository(),
            userManager = userManager,
        )
        val stateCollector = launch { viewModel.container.stateFlow.collect {} }
        try {
            awaitCondition { viewModel.container.stateFlow.value.data.comments.size == 2 }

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

            awaitCondition {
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
}
