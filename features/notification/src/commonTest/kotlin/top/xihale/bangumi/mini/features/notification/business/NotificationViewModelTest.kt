package top.xihale.bangumi.mini.features.notification.business

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import top.xihale.bangumi.mini.shared.core.exception.ApiException
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.NoticeType
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.core.utils.UiError
import top.xihale.bangumi.mini.shared.data.constant.WebConstant
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeNotice
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.test.fixtures.StubUserRepository
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * [NotificationViewModel] 通知路由映射、批量已读与好友同意流程单元测试。
 */
class NotificationViewModelTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun resolveNotificationScreenMapsAllNativeNoticeTypes() {
        val sampleId = 12345L
        val sender = ComposeUser(username = "alice", nickname = "Alice")

        val expectedMappings = listOf(
            NoticeType.GROUP_TOPIC_REPLY to Screen.TopicDetail(sampleId, TopicType.TYPE_GROUP),
            NoticeType.GROUP_TOPIC_AT to Screen.TopicDetail(sampleId, TopicType.TYPE_GROUP),
            NoticeType.GROUP_POST_REPLY to Screen.TopicDetail(sampleId, TopicType.TYPE_GROUP),
            NoticeType.SUBJECT_TOPIC_REPLY to Screen.TopicDetail(sampleId, TopicType.TYPE_SUBJECT),
            NoticeType.SUBJECT_TOPIC_AT to Screen.TopicDetail(sampleId, TopicType.TYPE_SUBJECT),
            NoticeType.SUBJECT_POST_REPLY to Screen.TopicDetail(sampleId, TopicType.TYPE_SUBJECT),
            NoticeType.BLOG_REPLY to Screen.BlogDetail(sampleId),
            NoticeType.BLOG_POST_REPLY to Screen.BlogDetail(sampleId),
            NoticeType.BLOG_POST_AT to Screen.BlogDetail(sampleId),
            NoticeType.EP_POST_REPLY to Screen.EpisodeDetail(sampleId),
            NoticeType.EP_POST_AT to Screen.EpisodeDetail(sampleId),
            NoticeType.CHARACTER_TOPIC_REPLY to Screen.MonoDetail(sampleId, MonoType.CHARACTER),
            NoticeType.CHARACTER_POST_REPLY to Screen.MonoDetail(sampleId, MonoType.CHARACTER),
            NoticeType.CHARACTER_POST_AT to Screen.MonoDetail(sampleId, MonoType.CHARACTER),
            NoticeType.PERSON_POST_REPLY to Screen.MonoDetail(sampleId, MonoType.PERSON),
            NoticeType.PERSON_POST_AT to Screen.MonoDetail(sampleId, MonoType.PERSON),
            NoticeType.INDEX_REPLY to Screen.IndexDetail(sampleId),
            NoticeType.INDEX_POST_REPLY to Screen.IndexDetail(sampleId),
            NoticeType.REQUEST_FRIEND to Screen.UserDetail("alice"),
            NoticeType.ACCEPT_FRIEND to Screen.UserDetail("alice"),
        )

        expectedMappings.forEach { (type, expectedScreen) ->
            val notice = ComposeNotice(id = 1L, type = type, mainID = sampleId, sender = sender)
            assertEquals(expectedScreen, resolveNotificationScreen(notice), "Mismatch for notice type=$type")
        }
    }

    @Test
    fun resolveNotificationScreenMapsTimelineAndPatchAndUnknownTypesToWeb() {
        val notifyAll = Screen.Web("${WebConstant.URL_BASE_WEB}notify/all")
        val sender = ComposeUser(username = "bob")

        listOf(NoticeType.TIMELINE_SAY_REPLY, NoticeType.TIMELINE_SAY_AT).forEach { type ->
            val valid = ComposeNotice(id = 1L, type = type, mainID = 99L, sender = sender)
            assertEquals(
                Screen.Web("${WebConstant.URL_BASE_WEB}user/bob/timeline/status/99"),
                resolveNotificationScreen(valid),
                "Valid timeline notice type=$type should route to timeline status URL"
            )

            val missingUser = ComposeNotice(id = 2L, type = type, mainID = 99L, sender = ComposeUser(username = "  "))
            assertEquals(notifyAll, resolveNotificationScreen(missingUser))

            val missingId = ComposeNotice(id = 3L, type = type, mainID = 0L, sender = sender)
            assertEquals(notifyAll, resolveNotificationScreen(missingId))
        }

        val patchTypes = listOf(
            NoticeType.SUBJECT_PATCH_ACCEPTED,
            NoticeType.SUBJECT_PATCH_REJECTED,
            NoticeType.SUBJECT_PATCH_EXPIRED,
            NoticeType.SUBJECT_PATCH_REPLY,
            NoticeType.EPISODE_PATCH_ACCEPTED,
            NoticeType.EPISODE_PATCH_REJECTED,
            NoticeType.EPISODE_PATCH_EXPIRED,
            NoticeType.EPISODE_PATCH_REPLY,
            NoticeType.CHARACTER_PATCH_ACCEPTED,
            NoticeType.CHARACTER_PATCH_REJECTED,
            NoticeType.CHARACTER_PATCH_EXPIRED,
            NoticeType.CHARACTER_PATCH_REPLY,
            NoticeType.PERSON_PATCH_ACCEPTED,
            NoticeType.PERSON_PATCH_REJECTED,
            NoticeType.PERSON_PATCH_EXPIRED,
            NoticeType.PERSON_PATCH_REPLY,
            NoticeType.UNKNOWN,
            999,
        )

        patchTypes.forEach { type ->
            val notice = ComposeNotice(id = 1L, type = type, mainID = 77L, sender = sender)
            assertEquals(notifyAll, resolveNotificationScreen(notice), "Fallback mismatch for notice type=$type")
        }
    }

    @Test
    fun resolveNotificationScreenGuardsInvalidMainIdAndBlankUsername() {
        val idBasedTypes = listOf(
            NoticeType.GROUP_TOPIC_REPLY,
            NoticeType.GROUP_TOPIC_AT,
            NoticeType.GROUP_POST_REPLY,
            NoticeType.SUBJECT_TOPIC_REPLY,
            NoticeType.SUBJECT_TOPIC_AT,
            NoticeType.SUBJECT_POST_REPLY,
            NoticeType.BLOG_REPLY,
            NoticeType.BLOG_POST_REPLY,
            NoticeType.BLOG_POST_AT,
            NoticeType.EP_POST_REPLY,
            NoticeType.EP_POST_AT,
            NoticeType.CHARACTER_TOPIC_REPLY,
            NoticeType.CHARACTER_POST_REPLY,
            NoticeType.CHARACTER_POST_AT,
            NoticeType.PERSON_POST_REPLY,
            NoticeType.PERSON_POST_AT,
            NoticeType.INDEX_REPLY,
            NoticeType.INDEX_POST_REPLY,
        )

        idBasedTypes.forEach { type ->
            assertEquals(Screen.Empty, resolveNotificationScreen(ComposeNotice(type = type, mainID = 0L)))
            assertEquals(Screen.Empty, resolveNotificationScreen(ComposeNotice(type = type, mainID = -5L)))
        }

        listOf(NoticeType.REQUEST_FRIEND, NoticeType.ACCEPT_FRIEND).forEach { type ->
            assertEquals(
                Screen.Empty,
                resolveNotificationScreen(ComposeNotice(type = type, sender = ComposeUser(username = "")))
            )
            assertEquals(
                Screen.Empty,
                resolveNotificationScreen(ComposeNotice(type = type, sender = ComposeUser(username = "   ")))
            )
        }
    }

    @Test
    fun onClickItemEmitsNavigationSideEffectImmediately() = runBlocking {
        val notice = ComposeNotice(
            id = 10L,
            type = NoticeType.BLOG_POST_AT,
            mainID = 42L,
            unread = true,
            sender = ComposeUser(username = "alice"),
        )
        val repo = FakeNotificationUserRepository(initialNotices = listOf(notice))
        val viewModel = NotificationViewModel(repo)

        val effectDeferred = async { viewModel.container.sideEffectFlow.take(1).toList() }
        viewModel.onEvent(NotificationEvent.Action.OnClickItem(notice))

        val effects = effectDeferred.await()
        assertEquals(
            listOf(UiSideEffect.Wrapped<NotificationSideEffect>(NotificationSideEffect.OnNavScreen(Screen.BlogDetail(42L)))),
            effects,
        )
    }

    @Test
    fun onMarkReadSkipsRepositoryCallWhenNoticeAlreadyRead() = runBlocking {
        val readNotice = ComposeNotice(
            id = 11L,
            type = NoticeType.GROUP_TOPIC_REPLY,
            mainID = 100L,
            unread = false,
            sender = ComposeUser(username = "alice"),
        )
        val repo = FakeNotificationUserRepository(initialNotices = listOf(readNotice))
        val viewModel = NotificationViewModel(repo)

        val effectDeferred = async { viewModel.container.sideEffectFlow.take(1).toList() }
        viewModel.onEvent(NotificationEvent.Action.OnClickItem(readNotice))
        viewModel.onEvent(NotificationEvent.Action.OnMarkRead(readNotice, showLoading = false))

        val effects = effectDeferred.await()
        assertEquals(
            listOf(UiSideEffect.Wrapped<NotificationSideEffect>(NotificationSideEffect.OnNavScreen(Screen.TopicDetail(100L, TopicType.TYPE_GROUP)))),
            effects,
        )
        assertTrue(repo.markedReadIds.isEmpty())
    }

    @Test
    fun onMarkAllReadClearsAllNoticesUpdatesStateAndRefreshesUnreadCount() = runBlocking {
        val unreadNotices = listOf(
            ComposeNotice(id = 1L, type = NoticeType.GROUP_TOPIC_REPLY, mainID = 10L, unread = true),
            ComposeNotice(id = 2L, type = NoticeType.BLOG_POST_AT, mainID = 20L, unread = true),
        )
        val repo = FakeNotificationUserRepository(initialNotices = unreadNotices)
        val viewModel = NotificationViewModel(repo)

        val effectsDeferred = async { viewModel.container.sideEffectFlow.take(3).toList() }
        viewModel.onEvent(NotificationEvent.Action.OnMarkAllRead)

        val effects = effectsDeferred.await()
        assertEquals(1, repo.markAllReadCallCount)
        assertTrue(viewModel.container.stateFlow.value.data.notifications.all { !it.unread })
        assertTrue(effects.contains(UiSideEffect.Wrapped(NotificationSideEffect.OnRefreshNotificationCount)))
    }

    @Test
    fun onMarkAllReadFailurePostsToastAndLeavesNotificationsUnread() = runBlocking {
        val unreadNotices = listOf(
            ComposeNotice(id = 1L, type = NoticeType.GROUP_TOPIC_REPLY, mainID = 10L, unread = true),
        )
        val repo = FakeNotificationUserRepository(
            initialNotices = unreadNotices,
            markAllReadResult = Result.failure(ApiException(message = "Mark all failed")),
        )
        val viewModel = NotificationViewModel(repo)

        val effectsDeferred = async { viewModel.container.sideEffectFlow.take(3).toList() }
        viewModel.onEvent(NotificationEvent.Action.OnMarkAllRead)

        val effects = effectsDeferred.await()
        assertEquals(1, repo.markAllReadCallCount)
        assertTrue(viewModel.container.stateFlow.value.data.notifications.single().unread)
        val toast = effects.filterIsInstance<UiSideEffect.Toast<NotificationSideEffect>>().single()
        assertEquals("Mark all failed", toast.message)
    }

    @Test
    fun onAgreeFriendRequestCallsAddFriendBeforeMarkReadOnSuccess() = runBlocking {
        val friendNotice = ComposeNotice(
            id = 55L,
            type = NoticeType.REQUEST_FRIEND,
            unread = true,
            sender = ComposeUser(username = "new_friend"),
        )
        val repo = FakeNotificationUserRepository(initialNotices = listOf(friendNotice))
        val viewModel = NotificationViewModel(repo)

        val effectsDeferred = async { viewModel.container.sideEffectFlow.take(3).toList() }
        viewModel.onEvent(NotificationEvent.Action.OnAgreeFriendRequest(friendNotice))

        val effects = effectsDeferred.await()
        assertEquals(listOf("addFriend:new_friend", "markRead:55", "fetchNotify"), repo.callLog.takeLast(3))
        assertTrue(viewModel.container.stateFlow.value.data.notifications.single().unread.not())
        assertTrue(effects.contains(UiSideEffect.Wrapped(NotificationSideEffect.OnRefreshNotificationCount)))
    }

    @Test
    fun onAgreeFriendRequestFailureLeavesNoticeUnreadAndPostsToast() = runBlocking {
        val friendNotice = ComposeNotice(
            id = 56L,
            type = NoticeType.REQUEST_FRIEND,
            unread = true,
            sender = ComposeUser(username = "broken_friend"),
        )
        val repo = FakeNotificationUserRepository(
            initialNotices = listOf(friendNotice),
            addFriendResult = Result.failure(ApiException(message = "Add friend failed")),
        )
        val viewModel = NotificationViewModel(repo)

        val effectsDeferred = async { viewModel.container.sideEffectFlow.take(3).toList() }
        viewModel.onEvent(NotificationEvent.Action.OnAgreeFriendRequest(friendNotice))

        val effects = effectsDeferred.await()
        assertEquals(listOf("broken_friend"), repo.addedFriendUsernames)
        assertTrue(repo.markedReadIds.isEmpty())
        assertTrue(viewModel.container.stateFlow.value.data.notifications.single().unread)
        val toast = effects.filterIsInstance<UiSideEffect.Toast<NotificationSideEffect>>().single()
        assertEquals("Add friend failed", toast.message)
    }

    @Test
    fun onAgreeFriendRequestSkipsWhenUsernameBlank() = runBlocking {
        val invalidNotice = ComposeNotice(
            id = 57L,
            type = NoticeType.REQUEST_FRIEND,
            unread = true,
            sender = ComposeUser(username = " "),
        )
        val repo = FakeNotificationUserRepository(initialNotices = listOf(invalidNotice))
        val viewModel = NotificationViewModel(repo)

        viewModel.container.stateFlow.first { it.data.notifications.isNotEmpty() }
        viewModel.onEvent(NotificationEvent.Action.OnAgreeFriendRequest(invalidNotice))

        assertTrue(repo.addedFriendUsernames.isEmpty())
        assertTrue(repo.markedReadIds.isEmpty())
        assertTrue(viewModel.container.stateFlow.value.data.notifications.single().unread)
    }

    @Test
    fun shouldAutoMarkReadOnCardClickSkipsFriendRequestsAndReadItems() {
        val unreadFriendRequest = ComposeNotice(
            id = 1L,
            type = NoticeType.REQUEST_FRIEND,
            unread = true,
            sender = ComposeUser(username = "alice"),
        )
        val readFriendRequest = unreadFriendRequest.copy(unread = false)
        val unreadReply = ComposeNotice(
            id = 2L,
            type = NoticeType.GROUP_TOPIC_REPLY,
            mainID = 100L,
            unread = true,
            sender = ComposeUser(username = "bob"),
        )
        val unreadAcceptedFriend = ComposeNotice(
            id = 3L,
            type = NoticeType.ACCEPT_FRIEND,
            unread = true,
            sender = ComposeUser(username = "carol"),
        )
        val readReply = unreadReply.copy(unread = false)

        assertFalse(shouldAutoMarkReadOnCardClick(unreadFriendRequest))
        assertFalse(shouldAutoMarkReadOnCardClick(readFriendRequest))
        assertFalse(shouldAutoMarkReadOnCardClick(readReply))
        assertTrue(shouldAutoMarkReadOnCardClick(unreadReply))
        assertTrue(shouldAutoMarkReadOnCardClick(unreadAcceptedFriend))
    }

    @Test
    fun tappingFriendRequestCardNavigatesToUserDetailWithoutMarkingRead() = runBlocking {
        val friendRequest = ComposeNotice(
            id = 60L,
            type = NoticeType.REQUEST_FRIEND,
            unread = true,
            sender = ComposeUser(username = "requester"),
        )
        val repo = FakeNotificationUserRepository(initialNotices = listOf(friendRequest))
        val viewModel = NotificationViewModel(repo)

        viewModel.container.stateFlow.first { it.isIdle && it.data.notifications.isNotEmpty() }

        val effectDeferred = async { viewModel.container.sideEffectFlow.take(1).toList() }
        viewModel.onEvent(NotificationEvent.Action.OnClickItem(friendRequest))
        if (shouldAutoMarkReadOnCardClick(friendRequest)) {
            viewModel.onEvent(NotificationEvent.Action.OnMarkRead(friendRequest, showLoading = false))
        }

        val effects = effectDeferred.await()
        assertEquals(
            listOf(UiSideEffect.Wrapped<NotificationSideEffect>(NotificationSideEffect.OnNavScreen(Screen.UserDetail("requester")))),
            effects,
        )
        assertTrue(repo.markedReadIds.isEmpty())
        assertTrue(viewModel.container.stateFlow.value.data.notifications.single().unread)

        val ignoreEffectsDeferred = async { viewModel.container.sideEffectFlow.take(3).toList() }
        viewModel.onEvent(NotificationEvent.Action.OnMarkRead(friendRequest))

        val ignoreEffects = ignoreEffectsDeferred.await()
        assertEquals(listOf(60L), repo.markedReadIds)
        assertFalse(viewModel.container.stateFlow.value.data.notifications.single().unread)
        assertTrue(ignoreEffects.contains(UiSideEffect.Wrapped(NotificationSideEffect.OnRefreshNotificationCount)))
    }

    @Test
    fun tappingUnreadNonFriendRequestCardNavigatesAndMarksReadInBackground() = runBlocking {
        val replyNotice = ComposeNotice(
            id = 61L,
            type = NoticeType.GROUP_TOPIC_REPLY,
            mainID = 321L,
            unread = true,
            sender = ComposeUser(username = "alice"),
        )
        val repo = FakeNotificationUserRepository(initialNotices = listOf(replyNotice))
        val viewModel = NotificationViewModel(repo)

        viewModel.container.stateFlow.first { it.isIdle && it.data.notifications.isNotEmpty() }

        val effectsDeferred = async { viewModel.container.sideEffectFlow.take(2).toList() }
        viewModel.onEvent(NotificationEvent.Action.OnClickItem(replyNotice))
        if (shouldAutoMarkReadOnCardClick(replyNotice)) {
            viewModel.onEvent(NotificationEvent.Action.OnMarkRead(replyNotice, showLoading = false))
        }

        val effects = effectsDeferred.await()
        assertTrue(effects.contains(UiSideEffect.Wrapped(NotificationSideEffect.OnNavScreen(Screen.TopicDetail(321L, TopicType.TYPE_GROUP)))))
        assertTrue(effects.contains(UiSideEffect.Wrapped(NotificationSideEffect.OnRefreshNotificationCount)))
        assertEquals(listOf(61L), repo.markedReadIds)
        assertFalse(viewModel.container.stateFlow.value.data.notifications.single().unread)
    }

    @Test
    fun refreshWithEmptyNotificationsEmitsIdleEmptyDataState() = runBlocking {
        val repo = FakeNotificationUserRepository(initialNotices = emptyList())
        val viewModel = NotificationViewModel(repo)

        val state = viewModel.container.stateFlow.first { !it.isLoading }
        assertEquals(PageStatus.Idle, state.status)
        assertFalse(state.isError)
        assertTrue(state.data.notifications.isEmpty())
        assertEquals(listOf("fetchNotify"), repo.callLog)
    }

    @Test
    fun refreshFailureEntersErrorState() = runBlocking {
        val repo = FakeNotificationUserRepository(
            initialNotices = emptyList(),
            fetchNotifyResult = Result.failure(ApiException(message = "Network error")),
        )
        val viewModel = NotificationViewModel(repo)

        val state = viewModel.container.stateFlow.first { !it.isLoading }
        assertTrue(state.isError)
        assertEquals(UiError.Text("Network error"), state.uiError)
    }

    private class FakeNotificationUserRepository(
        initialNotices: List<ComposeNotice>,
        private val fetchNotifyResult: Result<List<ComposeNotice>>? = null,
        private val addFriendResult: Result<Unit> = Result.success(Unit),
        private val markAllReadResult: Result<Unit> = Result.success(Unit),
    ) : StubUserRepository() {
        var notices: List<ComposeNotice> = initialNotices
        val callLog = mutableListOf<String>()
        val markedReadIds = mutableListOf<Long>()
        val addedFriendUsernames = mutableListOf<String>()
        var markAllReadCallCount = 0

        override suspend fun fetchUserNotify(unread: Boolean?): Result<List<ComposeNotice>> {
            callLog += "fetchNotify"
            return fetchNotifyResult ?: Result.success(notices)
        }

        override suspend fun submitMarkNotificationRead(notificationId: Long): Result<Unit> {
            callLog += "markRead:$notificationId"
            markedReadIds += notificationId
            notices = notices.map { if (it.id == notificationId) it.copy(unread = false) else it }
            return Result.success(Unit)
        }

        override suspend fun submitMarkAllNotificationRead(): Result<Unit> {
            callLog += "markAllRead"
            markAllReadCallCount += 1
            return markAllReadResult.onSuccess {
                notices = notices.map { it.copy(unread = false) }
            }
        }

        override suspend fun submitAddFriend(username: String): Result<Unit> {
            callLog += "addFriend:$username"
            addedFriendUsernames += username
            return addFriendResult
        }
    }
}
