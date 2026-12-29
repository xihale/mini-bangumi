package top.xihale.bangumi.mini.features.community

import androidx.paging.PagingData
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import top.xihale.bangumi.mini.features.community.episode.business.EpisodeDetailEvent
import top.xihale.bangumi.mini.features.community.episode.business.EpisodeDetailViewModel
import top.xihale.bangumi.mini.features.community.group.business.GroupDetailEvent
import top.xihale.bangumi.mini.features.community.group.business.GroupDetailViewModel
import top.xihale.bangumi.mini.features.community.topic.business.TopicDetailEvent
import top.xihale.bangumi.mini.features.community.topic.business.TopicDetailViewModel
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.PreferenceStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.request.list.group.ListGroupParam
import top.xihale.bangumi.mini.shared.data.model.request.list.topic.ListTopicParam
import top.xihale.bangumi.mini.shared.data.model.response.base.ComposeId
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeGroup
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeSetting
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.ComposeReaction
import top.xihale.bangumi.mini.shared.data.model.response.bgm.topic.ComposeTopicDetail
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.repository.GroupRepository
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
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 社区详情页（话题、剧集、小组）未登录拦截与已登录正常行为单元测试。
 */
class CommunityLoginGuardViewModelTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Default)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun topicReactionByGuestEmitsRequireLoginWithoutMutatingStateOrCallingRepo() = runBlocking {
        val comment = ComposeReply(
            id = 101L,
            reactions = persistentListOf(ComposeReaction(value = "1", total = 1)),
        )
        val topicRepo = FakeTopicRepository(
            detailResult = Result.success(
                ComposeTopicDetail(
                    id = 10L,
                    replies = persistentListOf(ComposeReply(id = 100L), comment),
                )
            )
        )
        val userManager = createUserManager(loggedInUser = null)
        val viewModel = TopicDetailViewModel(
            args = Screen.TopicDetail(topicId = 10L, type = TopicType.TYPE_GROUP),
            topicRepository = topicRepo,
            userManager = userManager,
        )
        val effects = mutableListOf<UiSideEffect<*>>()
        val collector = launch { viewModel.container.sideEffectFlow.collect { effects.add(it) } }
        try {
            viewModel.container.stateFlow.first { it.status == PageStatus.Idle && it.data.comments.isNotEmpty() }
            val beforeReactions = viewModel.container.stateFlow.value.data.comments.first().reactions

            viewModel.onEvent(
                TopicDetailEvent.Action.OnClickReaction(
                    commentId = 101L,
                    reaction = ComposeReaction(value = "1", total = 1),
                )
            ).let { delay(80) }

            assertEquals(listOf<UiSideEffect<*>>(UiSideEffect.RequireLogin<Any>()), effects)
            assertEquals(beforeReactions, viewModel.container.stateFlow.value.data.comments.first().reactions)
            assertEquals(0, topicRepo.submitGroupReactionCalls)
            assertEquals(0, topicRepo.submitSubjectReactionCalls)
        } finally {
            collector.cancel()
            viewModel.container.cancel()
            userManager.cancel()
        }
    }

    @Test
    fun topicReactionByLoggedInUserSubmitsToRepository() = runBlocking {
        val selfUser = ComposeUser(id = 7L, username = "alice")
        val comment = ComposeReply(
            id = 101L,
            reactions = persistentListOf(ComposeReaction(value = "1", total = 1)),
        )
        val topicRepo = FakeTopicRepository(
            detailResult = Result.success(
                ComposeTopicDetail(
                    id = 10L,
                    replies = persistentListOf(ComposeReply(id = 100L), comment),
                )
            )
        )
        val userManager = createUserManager(loggedInUser = selfUser)
        val viewModel = TopicDetailViewModel(
            args = Screen.TopicDetail(topicId = 10L, type = TopicType.TYPE_GROUP),
            topicRepository = topicRepo,
            userManager = userManager,
        )
        val effects = mutableListOf<UiSideEffect<*>>()
        val collector = launch { viewModel.container.sideEffectFlow.collect { effects.add(it) } }
        try {
            viewModel.container.stateFlow.first { it.status == PageStatus.Idle && it.data.comments.isNotEmpty() }

            viewModel.onEvent(
                TopicDetailEvent.Action.OnClickReaction(
                    commentId = 101L,
                    reaction = ComposeReaction(value = "1", total = 1),
                )
            )
            delay(80)

            assertTrue(effects.none { it is UiSideEffect.RequireLogin<*> })
            assertEquals(1, topicRepo.submitGroupReactionCalls)
        } finally {
            collector.cancel()
            viewModel.container.cancel()
            userManager.cancel()
        }
    }

    @Test
    fun episodeReactionByGuestEmitsRequireLoginWithoutMutatingStateOrCallingRepo() = runBlocking {
        val comment = ComposeReply(
            id = 201L,
            reactions = persistentListOf(ComposeReaction(value = "2", total = 1)),
        )
        val subjectRepo = FakeEpisodeSubjectRepository(
            episode = ComposeEpisode(id = 20L),
            comments = listOf(comment),
        )
        val topicRepo = FakeTopicRepository()
        val userManager = createUserManager(loggedInUser = null)
        val viewModel = EpisodeDetailViewModel(
            args = Screen.EpisodeDetail(episodeId = 20L),
            subjectRepository = subjectRepo,
            topicRepository = topicRepo,
            userManager = userManager,
        )
        val effects = mutableListOf<UiSideEffect<*>>()
        val collector = launch { viewModel.container.sideEffectFlow.collect { effects.add(it) } }
        try {
            viewModel.container.stateFlow.first { it.status == PageStatus.Idle && it.data.comments.isNotEmpty() }
            val beforeReactions = viewModel.container.stateFlow.value.data.comments.first().reactions

            viewModel.onEvent(
                EpisodeDetailEvent.Action.OnClickReaction(
                    commentId = 201L,
                    reaction = ComposeReaction(value = "2", total = 1),
                )
            )
            delay(80)

            assertEquals(listOf<UiSideEffect<*>>(UiSideEffect.RequireLogin<Any>()), effects)
            assertEquals(beforeReactions, viewModel.container.stateFlow.value.data.comments.first().reactions)
            assertEquals(0, subjectRepo.submitEpisodeReactionCalls)
        } finally {
            collector.cancel()
            viewModel.container.cancel()
            userManager.cancel()
        }
    }

    @Test
    fun groupJoinByGuestEmitsRequireLoginWithoutCallingRepo() = runBlocking {
        val groupRepo = FakeGroupRepository(
            detailResult = Result.success(ComposeGroup(name = "bangumi", title = "Bangumi"))
        )
        val topicRepo = FakeTopicRepository()
        val userManager = createUserManager(loggedInUser = null)
        val viewModel = GroupDetailViewModel(
            args = Screen.GroupDetail(groupName = "bangumi"),
            groupRepository = groupRepo,
            topicRepository = topicRepo,
            userManager = userManager,
        )
        val effects = mutableListOf<UiSideEffect<*>>()
        val collector = launch { viewModel.container.sideEffectFlow.collect { effects.add(it) } }
        try {
            viewModel.container.stateFlow.first { it.status == PageStatus.Idle && it.data.group.name == "bangumi" }

            viewModel.onEvent(GroupDetailEvent.Action.OnToggleMembership)
            delay(80)

            assertEquals(listOf<UiSideEffect<*>>(UiSideEffect.RequireLogin<Any>()), effects)
            assertFalse(viewModel.container.stateFlow.value.data.isMembershipUpdating)
            assertEquals(0, groupRepo.submitJoinOrExitCalls)
        } finally {
            collector.cancel()
            viewModel.container.cancel()
            userManager.cancel()
        }
    }

    private fun createUserManager(loggedInUser: ComposeUser?): UserManager {
        val user = loggedInUser ?: ComposeUser.Empty
        val preferenceStore = PreferenceStore(
            cacheRepository = InMemoryCacheRepository(),
            databaseRepository = InMemoryDatabaseRepository(currentUser = user),
        ).apply {
            userInfo = user
            settings = ComposeSetting.Default
        }
        return UserManager(
            userRepository = object : StubUserRepository() {},
            preferenceStore = preferenceStore,
            cookieStorage = NoOpCookiesStorage(),
            multiLevelCache = NoOpMultiLevelCache(),
            personalStateStore = PersonalStateStore(),
        )
    }

    private class FakeTopicRepository(
        private val detailResult: Result<ComposeTopicDetail> = Result.success(ComposeTopicDetail.Empty),
    ) : TopicRepository {
        var submitGroupReactionCalls = 0
        var submitSubjectReactionCalls = 0

        override fun fetchTopicPager(param: ListTopicParam): MemoryPagingController<ComposeTopicDetail, Long> =
            emptyPagingController()

        override suspend fun fetchTopicDetail(topicId: Long, type: String): Result<ComposeTopicDetail> = detailResult

        override suspend fun deleteComment(type: String, commentId: Long): Result<Unit> = Result.success(Unit)

        override suspend fun submitGroupReaction(commentId: Long, value: String?): Result<Unit> {
            submitGroupReactionCalls++
            return Result.success(Unit)
        }

        override suspend fun submitSubjectReaction(commentId: Long, value: String?): Result<Unit> {
            submitSubjectReactionCalls++
            return Result.success(Unit)
        }

        override suspend fun submitSubjectCommentReaction(commentId: Long, value: String?): Result<Unit> =
            Result.success(Unit)

        override suspend fun submitGroupComment(
            topicId: Long,
            content: String,
            turnstile: String,
            replyTo: Long?,
        ): Result<ComposeId> = Result.success(ComposeId())

        override suspend fun submitSubjectComment(
            topicId: Long,
            content: String,
            turnstile: String,
            replyTo: Long?,
        ): Result<ComposeId> = Result.success(ComposeId())

        override suspend fun submitSubjectEpisodeComment(
            episodeId: Long,
            content: String,
            turnstile: String,
            replyTo: Long?,
        ): Result<ComposeId> = Result.success(ComposeId())

        override suspend fun submitCreateSubjectTopic(
            subjectId: Int,
            title: String,
            content: String,
            turnstile: String,
        ): Result<ComposeId> = Result.success(ComposeId())
    }

    private class FakeEpisodeSubjectRepository(
        private val episode: ComposeEpisode,
        private val comments: List<ComposeReply>,
    ) : StubSubjectRepository() {
        var submitEpisodeReactionCalls = 0

        override suspend fun fetchSubjectEpisode(episodeId: Long): Result<ComposeEpisode> = Result.success(episode)

        override suspend fun fetchSubjectEpisodeComments(episodeId: Long): Result<List<ComposeReply>> =
            Result.success(comments)

        override suspend fun submitEpisodeCommentReaction(commentId: Long, value: String?): Result<Unit> {
            submitEpisodeReactionCalls++
            return Result.success(Unit)
        }
    }

    private class FakeGroupRepository(
        private val detailResult: Result<ComposeGroup>,
    ) : GroupRepository {
        var submitJoinOrExitCalls = 0

        override fun fetchGroupPager(param: ListGroupParam): MemoryPagingController<ComposeGroup, String> =
            emptyPagingController()

        override suspend fun fetchGroupDetail(name: String): Result<ComposeGroup> = detailResult

        override suspend fun submitJoinOrExitGroup(name: String, isJoin: Boolean): Result<ComposeGroup> {
            submitJoinOrExitCalls++
            return detailResult
        }

        override suspend fun submitCreateGroupTopic(
            groupName: String,
            title: String,
            content: String,
            turnstile: String,
        ): Result<ComposeId> = Result.success(ComposeId())
    }
}

private fun <T : Any, Id : Any> emptyPagingController(): MemoryPagingController<T, Id> =
    object : MemoryPagingController<T, Id> {
        override val flow: Flow<PagingData<T>> = emptyFlow()
        override suspend fun updateById(id: Id, transform: (T) -> T): Boolean = false
        override suspend fun updateWhere(predicate: (T) -> Boolean, transform: (T) -> T): Boolean = false
        override suspend fun replaceById(id: Id, item: T): Boolean = false
        override suspend fun removeById(id: Id): Boolean = false
        override suspend fun insert(item: T, index: Int): Boolean = false
        override suspend fun filter(predicate: (T) -> Boolean): Boolean = false
        override suspend fun sortWith(comparator: Comparator<in T>): Boolean = false
        override suspend fun replaceAll(transform: (List<T>) -> List<T>): Boolean = false
        override fun refresh() = Unit
    }
