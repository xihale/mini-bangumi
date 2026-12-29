package top.xihale.bangumi.mini.features.user.business

import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.user_pm_form_hash_missing_error
import top.xihale.bangumi.mini.shared.core.exception.ApiException
import top.xihale.bangumi.mini.shared.core.exception.UiMessageException
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.utils.UiError
import top.xihale.bangumi.mini.shared.core.utils.defaultJson
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.PreferenceStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeBlocklist
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeSetting
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeStatus
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserStats
import top.xihale.bangumi.mini.shared.data.repository.UserRepository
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
 * [UserViewModel] 好友、绝交与站内私信业务状态机单元测试。
 */
class UserViewModelSocialActionsTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun selfProfileHidesSocialActionsAndSkipsRelationshipApiCalls() = runBlocking {
        val selfUser = ComposeUser(
            id = 42L,
            username = "myself",
            stats = ComposeUserStats(subject = ComposeUserStats.Subject.Empty),
        )
        val repository = FakeSocialUserRepository(userInfoResult = Result.success(selfUser))
        val userManager = createUserManager(loggedInUser = selfUser)
        try {
            val viewModel = createViewModel(
                targetUsername = "myself",
                userRepository = repository,
                userManager = userManager,
            )

            awaitUntil { viewModel.container.stateFlow.value.data.user.username == "myself" }
            viewModel.relationshipJob?.join()

            val data = viewModel.container.stateFlow.value.data
            assertFalse(data.canShowSocialActions)
            assertFalse(data.isFriend)
            assertFalse(data.isBlocked)
            assertEquals(0, repository.fetchFriendIdsCalls)
            assertEquals(0, repository.fetchBlocklistIdsCalls)

            // 即便直接派发社交事件，本人主页也应拦截且不触发任何关系或私信请求
            viewModel.onEvent(UserEvent.Action.OnAddFriend)
            viewModel.onEvent(UserEvent.Action.OnBlockUser)
            viewModel.onEvent(UserEvent.Action.OnSendPrivateMessage(title = "Hi", body = "Hello"))
            delay(30)

            assertTrue(repository.addFriendCalls.isEmpty())
            assertTrue(repository.addBlockCalls.isEmpty())
            assertTrue(repository.pmCalls.isEmpty())
        } finally {
            userManager.cancel()
        }
    }

    @Test
    fun loggedOutSessionHidesSocialActionsAndSkipsRelationshipApiCalls() = runBlocking {
        val otherUser = ComposeUser(
            id = 88L,
            username = "alice",
            stats = ComposeUserStats(subject = ComposeUserStats.Subject.Empty),
        )
        val repository = FakeSocialUserRepository(userInfoResult = Result.success(otherUser))
        val userManager = createUserManager(loggedInUser = null)
        try {
            val viewModel = createViewModel(
                targetUsername = "alice",
                userRepository = repository,
                userManager = userManager,
            )

            awaitUntil { viewModel.container.stateFlow.value.data.user.username == "alice" }
            viewModel.relationshipJob?.join()

            val data = viewModel.container.stateFlow.value.data
            assertFalse(data.canShowSocialActions)
            assertEquals(0, repository.fetchFriendIdsCalls)
            assertEquals(0, repository.fetchBlocklistIdsCalls)
        } finally {
            userManager.cancel()
        }
    }

    @Test
    fun loggedInOtherProfileLoadsRelationshipStatusAndTogglesFriendAndBlock() = runBlocking {
        val selfUser = ComposeUser(id = 42L, username = "myself", formHash = "hash1234")
        val targetUser = ComposeUser(
            id = 88L,
            username = "alice",
            nickname = "Alice",
            stats = ComposeUserStats(subject = ComposeUserStats.Subject.Empty),
        )
        val repository = FakeSocialUserRepository(
            userInfoResult = Result.success(targetUser),
            friendIdsResult = Result.success(setOf(77L)),
            blocklistIdsResult = Result.success(setOf(99L)),
            addBlockResult = Result.success(ComposeBlocklist(persistentListOf(99L, 88L))),
            removeBlockResult = Result.success(ComposeBlocklist(persistentListOf(99L))),
        )
        val userManager = createUserManager(loggedInUser = selfUser)
        try {
            val viewModel = createViewModel(
                targetUsername = "alice",
                userRepository = repository,
                userManager = userManager,
            )
            val effects = mutableListOf<UiSideEffect<UserSideEffect>>()
            val collectorJob = launch {
                viewModel.container.sideEffectFlow.collect { effects += it }
            }

            awaitUntil {
                viewModel.container.stateFlow.value.data.user.id == 88L &&
                    repository.fetchFriendIdsCalls == 1 &&
                    repository.fetchBlocklistIdsCalls == 1
            }
            viewModel.relationshipJob?.join()

            val initial = viewModel.container.stateFlow.value.data
            assertTrue(initial.canShowSocialActions)
            assertFalse(initial.isFriend)
            assertFalse(initial.isBlocked)

            // 添加好友
            viewModel.onEvent(UserEvent.Action.OnAddFriend)
            awaitUntil { viewModel.container.stateFlow.value.data.isFriend && !viewModel.container.stateFlow.value.data.isRelationshipBusy }
            assertEquals(listOf("alice"), repository.addFriendCalls)
            assertTrue(viewModel.container.stateFlow.value.data.isFriend)

            // 解除好友
            viewModel.onEvent(UserEvent.Action.OnRemoveFriend)
            awaitUntil { !viewModel.container.stateFlow.value.data.isFriend && !viewModel.container.stateFlow.value.data.isRelationshipBusy }
            assertEquals(listOf("alice"), repository.removeFriendCalls)
            assertFalse(viewModel.container.stateFlow.value.data.isFriend)

            // 加入绝交名单（根据返回的 ComposeBlocklist 更新 isBlocked）
            viewModel.onEvent(UserEvent.Action.OnBlockUser)
            awaitUntil { viewModel.container.stateFlow.value.data.isBlocked && !viewModel.container.stateFlow.value.data.isRelationshipBusy }
            assertEquals(listOf("alice"), repository.addBlockCalls)
            assertTrue(viewModel.container.stateFlow.value.data.isBlocked)

            // 取消绝交
            viewModel.onEvent(UserEvent.Action.OnUnblockUser)
            awaitUntil { !viewModel.container.stateFlow.value.data.isBlocked && !viewModel.container.stateFlow.value.data.isRelationshipBusy }
            assertEquals(listOf("alice"), repository.removeBlockCalls)
            assertFalse(viewModel.container.stateFlow.value.data.isBlocked)

            val toasts = effects.filterIsInstance<UiSideEffect.Toast<*>>().map { it.message }
            assertEquals(
                listOf("friend_added", "friend_removed", "user_blocked", "user_unblocked"),
                toasts,
            )
            collectorJob.cancel()
        } finally {
            userManager.cancel()
        }
    }

    @Test
    fun relationshipMutationFailureResetsBusyPreservesStateAndPostsErrorToast() = runBlocking {
        val selfUser = ComposeUser(id = 42L, username = "myself", formHash = "hash1234")
        val targetUser = ComposeUser(
            id = 88L,
            username = "alice",
            stats = ComposeUserStats(subject = ComposeUserStats.Subject.Empty),
        )
        val repository = FakeSocialUserRepository(
            userInfoResult = Result.success(targetUser),
            friendIdsResult = Result.success(emptySet()),
            blocklistIdsResult = Result.success(emptySet()),
            addFriendResult = Result.failure(ApiException("好友请求失败")),
            addBlockResult = Result.failure(ApiException("绝交请求失败")),
        )
        val userManager = createUserManager(loggedInUser = selfUser)
        try {
            val viewModel = createViewModel(
                targetUsername = "alice",
                userRepository = repository,
                userManager = userManager,
            )
            val effects = mutableListOf<UiSideEffect<UserSideEffect>>()
            val collectorJob = launch {
                viewModel.container.sideEffectFlow.collect { effects += it }
            }

            awaitUntil { viewModel.container.stateFlow.value.data.user.id == 88L }
            viewModel.relationshipJob?.join()

            viewModel.onEvent(UserEvent.Action.OnAddFriend)
            awaitUntil { effects.filterIsInstance<UiSideEffect.Toast<*>>().isNotEmpty() }
            assertFalse(viewModel.container.stateFlow.value.data.isFriend)
            assertFalse(viewModel.container.stateFlow.value.data.isRelationshipBusy)

            viewModel.onEvent(UserEvent.Action.OnBlockUser)
            awaitUntil { effects.filterIsInstance<UiSideEffect.Toast<*>>().size >= 2 }
            assertFalse(viewModel.container.stateFlow.value.data.isBlocked)
            assertFalse(viewModel.container.stateFlow.value.data.isRelationshipBusy)

            val toasts = effects.filterIsInstance<UiSideEffect.Toast<*>>().map { it.message }
            assertEquals(listOf("error:好友请求失败", "error:绝交请求失败"), toasts)
            collectorJob.cancel()
        } finally {
            userManager.cancel()
        }
    }

    @Test
    fun pmSubmissionHandlesBlankFormHashGuardAndSuccessSideEffect() = runBlocking {
        val selfUserWithoutHash = ComposeUser(id = 42L, username = "myself", formHash = "")
        val targetUser = ComposeUser(
            id = 88L,
            username = "alice",
            stats = ComposeUserStats(subject = ComposeUserStats.Subject.Empty),
        )
        val repository = FakeSocialUserRepository(
            userInfoResult = Result.success(targetUser),
            friendIdsResult = Result.success(emptySet()),
            blocklistIdsResult = Result.success(emptySet()),
            pmHandler = { _, _, _ ->
                Result.failure(UiMessageException(UiError.Resource(Res.string.user_pm_form_hash_missing_error)))
            },
        )
        val userManager = createUserManager(loggedInUser = selfUserWithoutHash)
        try {
            val viewModel = createViewModel(
                targetUsername = "alice",
                userRepository = repository,
                userManager = userManager,
            )
            val effects = mutableListOf<UiSideEffect<UserSideEffect>>()
            val collectorJob = launch {
                viewModel.container.sideEffectFlow.collect { effects += it }
            }

            awaitUntil { viewModel.container.stateFlow.value.data.user.id == 88L }
            viewModel.relationshipJob?.join()

            // 空 formHash 快速失败，不发出 OnPmSent，仅弹出本地化错误提示
            viewModel.onEvent(UserEvent.Action.OnSendPrivateMessage(title = "问候", body = "你好"))
            awaitUntil { effects.filterIsInstance<UiSideEffect.Toast<*>>().isNotEmpty() }

            assertFalse(viewModel.container.stateFlow.value.data.isSendingPm)
            assertTrue(effects.filterIsInstance<UiSideEffect.Wrapped<UserSideEffect>>().isEmpty())
            assertEquals(
                listOf("resource:${Res.string.user_pm_form_hash_missing_error}"),
                effects.filterIsInstance<UiSideEffect.Toast<*>>().map { it.message },
            )

            // 切换到成功提交场景，应发出 OnPmSent 并弹出成功提示
            repository.pmHandler = { _, _, _ -> Result.success(Unit) }
            viewModel.onEvent(UserEvent.Action.OnSendPrivateMessage(title = "  问候  ", body = "  你好  "))
            awaitUntil { effects.filterIsInstance<UiSideEffect.Toast<*>>().size >= 2 }

            assertFalse(viewModel.container.stateFlow.value.data.isSendingPm)
            assertEquals(
                listOf(PmCall(receiver = "alice", title = "问候", body = "你好")),
                repository.pmCalls.takeLast(1),
            )
            assertEquals(
                listOf(UserSideEffect.OnPmSent),
                effects.filterIsInstance<UiSideEffect.Wrapped<UserSideEffect>>().map { it.effect },
            )
            assertEquals(
                "pm_sent",
                effects.filterIsInstance<UiSideEffect.Toast<*>>().last().message,
            )
            collectorJob.cancel()
        } finally {
            userManager.cancel()
        }
    }

    @Test
    fun friendProfileEmitsLoadingBeforeFetchAndLoadsFriendWithoutNonFriendFlash() = runBlocking {
        val selfUser = ComposeUser(id = 42L, username = "myself", formHash = "hash1234")
        val targetUser = ComposeUser(
            id = 88L,
            username = "alice",
            stats = ComposeUserStats(subject = ComposeUserStats.Subject.Empty),
        )
        val friendGate = CompletableDeferred<Result<Set<Long>>>()
        val blockGate = CompletableDeferred<Result<Set<Long>>>()
        val repository = FakeSocialUserRepository(
            userInfoResult = Result.success(targetUser),
            friendIdsHandler = { friendGate.await() },
            blocklistIdsHandler = { blockGate.await() },
        )
        val userManager = createUserManager(loggedInUser = selfUser)
        try {
            val viewModel = createViewModel(
                targetUsername = "alice",
                userRepository = repository,
                userManager = userManager,
            )
            val observedStatuses = mutableListOf<RelationshipStatus>()
            val collectorJob = launch {
                viewModel.container.stateFlow.collect { state ->
                    if (observedStatuses.lastOrNull() != state.data.relationshipStatus) {
                        observedStatuses += state.data.relationshipStatus
                    }
                }
            }

            awaitUntil {
                viewModel.container.stateFlow.value.data.user.id == 88L &&
                    repository.fetchFriendIdsCalls == 1 &&
                    repository.fetchBlocklistIdsCalls == 1
            }

            // 加载完成前必须保持 Loading，避免闪烁显示“添加好友”
            assertEquals(RelationshipStatus.Loading, viewModel.container.stateFlow.value.data.relationshipStatus)

            friendGate.complete(Result.success(setOf(88L)))
            blockGate.complete(Result.success(emptySet()))
            viewModel.relationshipJob?.join()

            assertEquals(
                RelationshipStatus.Loaded(isFriend = true, isBlocked = false),
                viewModel.container.stateFlow.value.data.relationshipStatus,
            )
            assertTrue(observedStatuses.none { it == RelationshipStatus.Loaded(isFriend = false, isBlocked = false) })
            collectorJob.cancel()
        } finally {
            userManager.cancel()
        }
    }

    @Test
    fun bothRelationshipRequestsFailTransitionsToFailedAndRetryRecovers() = runBlocking {
        val selfUser = ComposeUser(id = 42L, username = "myself", formHash = "hash1234")
        val targetUser = ComposeUser(
            id = 88L,
            username = "alice",
            stats = ComposeUserStats(subject = ComposeUserStats.Subject.Empty),
        )
        val repository = FakeSocialUserRepository(
            userInfoResult = Result.success(targetUser),
            friendIdsResult = Result.failure(ApiException("好友列表加载失败")),
            blocklistIdsResult = Result.failure(ApiException("绝交列表加载失败")),
        )
        val userManager = createUserManager(loggedInUser = selfUser)
        try {
            val viewModel = createViewModel(
                targetUsername = "alice",
                userRepository = repository,
                userManager = userManager,
            )

            awaitUntil {
                viewModel.container.stateFlow.value.data.user.id == 88L &&
                    repository.fetchFriendIdsCalls == 1 &&
                    repository.fetchBlocklistIdsCalls == 1
            }
            viewModel.relationshipJob?.join()

            assertEquals(RelationshipStatus.Failed, viewModel.container.stateFlow.value.data.relationshipStatus)

            // 重试后恢复为已加载态
            repository.friendIdsHandler = { Result.success(setOf(88L)) }
            repository.blocklistIdsHandler = { Result.success(emptySet()) }
            viewModel.onEvent(UserEvent.Action.OnRetryRelationship)
            awaitUntil {
                repository.fetchFriendIdsCalls == 2 &&
                    repository.fetchBlocklistIdsCalls == 2 &&
                    viewModel.container.stateFlow.value.data.relationshipStatus is RelationshipStatus.Loaded
            }
            viewModel.relationshipJob?.join()

            assertEquals(
                RelationshipStatus.Loaded(isFriend = true, isBlocked = false),
                viewModel.container.stateFlow.value.data.relationshipStatus,
            )
        } finally {
            userManager.cancel()
        }
    }

    @Test
    fun blockingExistingFriendClearsFriendStateImmediately() = runBlocking {
        val selfUser = ComposeUser(id = 42L, username = "myself", formHash = "hash1234")
        val targetUser = ComposeUser(
            id = 88L,
            username = "alice",
            stats = ComposeUserStats(subject = ComposeUserStats.Subject.Empty),
        )
        val repository = FakeSocialUserRepository(
            userInfoResult = Result.success(targetUser),
            friendIdsResult = Result.success(setOf(88L)),
            blocklistIdsResult = Result.success(emptySet()),
            addBlockResult = Result.success(ComposeBlocklist(persistentListOf(88L))),
        )
        val userManager = createUserManager(loggedInUser = selfUser)
        try {
            val viewModel = createViewModel(
                targetUsername = "alice",
                userRepository = repository,
                userManager = userManager,
            )

            awaitUntil {
                viewModel.container.stateFlow.value.data.relationshipStatus ==
                    RelationshipStatus.Loaded(isFriend = true, isBlocked = false)
            }
            viewModel.relationshipJob?.join()

            viewModel.onEvent(UserEvent.Action.OnBlockUser)
            awaitUntil {
                viewModel.container.stateFlow.value.data.isBlocked &&
                    !viewModel.container.stateFlow.value.data.isRelationshipBusy
            }

            val updated = viewModel.container.stateFlow.value.data
            assertEquals(RelationshipStatus.Loaded(isFriend = false, isBlocked = true), updated.relationshipStatus)
            assertTrue(updated.isBlocked)
            assertFalse(updated.isFriend)
        } finally {
            userManager.cancel()
        }
    }

    @Test
    fun transientSocialFieldsAreNotPersistedInUserStateSerialization() {
        val original = UserState(
            username = "alice",
            canShowSocialActions = true,
            relationshipStatus = RelationshipStatus.Loaded(isFriend = true, isBlocked = true),
            isRelationshipBusy = true,
            isSendingPm = true,
        )

        val encoded = defaultJson.encodeToString(UserState.serializer(), original)
        val decoded = defaultJson.decodeFromString(UserState.serializer(), encoded)

        assertEquals("alice", decoded.username)
        assertFalse(decoded.canShowSocialActions)
        assertEquals(RelationshipStatus.Loading, decoded.relationshipStatus)
        assertFalse(decoded.isFriend)
        assertFalse(decoded.isBlocked)
        assertFalse(decoded.isRelationshipBusy)
        assertFalse(decoded.isSendingPm)
    }

    private suspend fun awaitUntil(timeoutMs: Long = 2_000L, predicate: () -> Boolean) {
        val deadline = kotlin.time.Clock.System.now().toEpochMilliseconds() + timeoutMs
        while (!predicate() && kotlin.time.Clock.System.now().toEpochMilliseconds() < deadline) {
            delay(10)
        }
    }

    private fun createViewModel(
        targetUsername: String,
        userRepository: UserRepository,
        userManager: UserManager,
    ): UserViewModel = UserViewModel(
        args = Screen.UserDetail(username = targetUsername),
        multiLevelCache = NoOpMultiLevelCache(),
        userRepository = userRepository,
        subjectRepository = object : StubSubjectRepository() {
            override suspend fun invalidateCollectionSnapshot(
                username: String,
                @SubjectType subjectType: Int,
                @CollectionType collectionType: Int,
            ) = Unit

            override suspend fun removeItemFromCollectionSnapshots(username: String, subjectId: Long) = Unit
        },
        personalStateStore = PersonalStateStore(),
        userManager = userManager,
    ).apply {
        timeMachineStringResolver = FakeTimeMachineStringResolver
        socialStringResolver = FakeSocialStringResolver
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
            userRepository = FakeSocialUserRepository(),
            preferenceStore = preferenceStore,
            cookieStorage = NoOpCookiesStorage(),
            multiLevelCache = NoOpMultiLevelCache(),
            personalStateStore = PersonalStateStore(),
        )
    }

    private data class PmCall(
        val receiver: String,
        val title: String,
        val body: String,
    )

    private class FakeSocialUserRepository(
        private val userInfoResult: Result<ComposeUser> = Result.success(ComposeUser.Empty),
        private val friendIdsResult: Result<Set<Long>> = Result.success(emptySet()),
        private val blocklistIdsResult: Result<Set<Long>> = Result.success(emptySet()),
        var friendIdsHandler: suspend () -> Result<Set<Long>> = { friendIdsResult },
        var blocklistIdsHandler: suspend () -> Result<Set<Long>> = { blocklistIdsResult },
        private val addFriendResult: Result<ComposeStatus> = Result.success(ComposeStatus(status = "ok")),
        private val removeFriendResult: Result<ComposeStatus> = Result.success(ComposeStatus(status = "ok")),
        private val addBlockResult: Result<ComposeBlocklist> = Result.success(ComposeBlocklist.Empty),
        private val removeBlockResult: Result<ComposeBlocklist> = Result.success(ComposeBlocklist.Empty),
        var pmHandler: suspend (receiver: String, title: String, body: String) -> Result<Unit> = { _, _, _ ->
            Result.success(Unit)
        },
    ) : StubUserRepository() {
        var fetchFriendIdsCalls = 0
        var fetchBlocklistIdsCalls = 0
        val addFriendCalls = mutableListOf<String>()
        val removeFriendCalls = mutableListOf<String>()
        val addBlockCalls = mutableListOf<String>()
        val removeBlockCalls = mutableListOf<String>()
        val pmCalls = mutableListOf<PmCall>()

        override suspend fun fetchUserInfo(username: String): Result<ComposeUser> = userInfoResult

        override suspend fun fetchFriendIds(): Result<Set<Long>> {
            fetchFriendIdsCalls++
            return friendIdsHandler()
        }

        override suspend fun fetchBlocklistIds(): Result<Set<Long>> {
            fetchBlocklistIdsCalls++
            return blocklistIdsHandler()
        }

        override suspend fun addFriend(username: String): Result<ComposeStatus> {
            addFriendCalls += username
            return addFriendResult
        }

        override suspend fun removeFriend(username: String): Result<ComposeStatus> {
            removeFriendCalls += username
            return removeFriendResult
        }

        override suspend fun addUserToBlocklist(username: String): Result<ComposeBlocklist> {
            addBlockCalls += username
            return addBlockResult
        }

        override suspend fun removeUserFromBlocklist(username: String): Result<ComposeBlocklist> {
            removeBlockCalls += username
            return removeBlockResult
        }

        override suspend fun submitNewPrivateMessage(
            receiverUsername: String,
            title: String,
            body: String,
        ): Result<Unit> {
            pmCalls += PmCall(receiver = receiverUsername, title = title, body = body)
            return pmHandler(receiverUsername, title, body)
        }
    }

    private object FakeSocialStringResolver : UserSocialStringResolver {
        override suspend fun friendAddedToast(): String = "friend_added"
        override suspend fun friendRemovedToast(): String = "friend_removed"
        override suspend fun userBlockedToast(): String = "user_blocked"
        override suspend fun userUnblockedToast(): String = "user_unblocked"
        override suspend fun pmSentToast(): String = "pm_sent"
        override suspend fun pmSubjectEmptyError(): String = "pm_subject_empty"
        override suspend fun pmBodyEmptyError(): String = "pm_body_empty"
        override suspend fun resolveError(error: Throwable): String = when (error) {
            is UiMessageException -> when (val uiError = error.uiError) {
                is UiError.Resource -> "resource:${uiError.res}"
                is UiError.Text -> "error:${uiError.message}"
            }
            else -> "error:${error.message.orEmpty()}"
        }
    }
}
