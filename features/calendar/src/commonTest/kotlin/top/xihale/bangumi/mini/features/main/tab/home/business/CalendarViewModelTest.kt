package top.xihale.bangumi.mini.features.main.tab.home.business

import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import top.xihale.bangumi.mini.shared.core.exception.ApiException
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionSnapshot
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeAuthToken
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeHomeSection
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectInterest
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.test.fixtures.NoOpMultiLevelCache
import top.xihale.bangumi.mini.shared.test.fixtures.StubSubjectRepository
import top.xihale.bangumi.mini.shared.test.fixtures.TestUserManagerFactory
import top.xihale.bangumi.mini.shared.test.fixtures.awaitCondition
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * 验证 [CalendarViewModel] 刷新时后台并发拉取收藏快照、不阻塞放送表首屏渲染，并在切换账号时取消在途快照任务。
 */
class CalendarViewModelTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun section(id: Long, name: String = "Anime $id"): ComposeHomeSection = ComposeHomeSection(
        subject = ComposeSubject(
            id = id,
            type = SubjectType.ANIME,
            name = name,
        ),
    )

    private fun snapshotFor(
        username: String,
        vararg statuses: Pair<Long, Int>,
    ): ComposeCollectionSnapshot = ComposeCollectionSnapshot(
        username = username,
        subjectType = SubjectType.ANIME,
        collectionType = CollectionType.UNKNOWN,
        items = persistentListOf(
            *statuses.map { (id, type) ->
                ComposeSubject(
                    id = id,
                    type = SubjectType.ANIME,
                    interest = ComposeSubjectInterest(type = type),
                )
            }.toTypedArray(),
        ),
    )

    @Test
    fun refreshLaunchesCollectionSnapshotConcurrentlyAndClearsLoadingBeforeSlowSnapshotFinishes() = runBlocking {
        val alice = ComposeUser(id = 1L, username = "alice", nickname = "Alice")
        val initialCalendar = mapOf("1" to listOf(section(101L)))
        val refreshedCalendar = mapOf("1" to listOf(section(202L)))

        var calendarHandler: suspend () -> Result<Map<String, List<ComposeHomeSection>>> = {
            Result.success(initialCalendar)
        }
        var snapshotHandler: suspend () -> Result<ComposeCollectionSnapshot> = {
            Result.success(snapshotFor("alice", 101L to CollectionType.DOING))
        }

        val repository = ControllableCalendarSubjectRepository(
            calendarProvider = { calendarHandler() },
            snapshotProvider = { snapshotHandler() },
        )
        val cache = NoOpMultiLevelCache()
        val userManager = TestUserManagerFactory.create(user = alice)
        val viewModel = CalendarViewModel(
            args = Screen.Calendar(isToday = true),
            multiLevelCache = cache,
            subjectRepository = repository,
            userManager = userManager,
            personalStateStore = PersonalStateStore(),
        )

        try {
            // Trigger container creation and wait for initial load to settle.
            awaitCondition {
                val uiState = viewModel.container.stateFlow.value
                uiState.status == PageStatus.Idle &&
                    uiState.data.calendarMap["1"]?.map { it.subject.id } == listOf(101L) &&
                    uiState.data.collectionStatusMap[101L] == CollectionType.DOING
            }
            val cachePutsBeforeRefresh = cache.putCount

            val calendarStarted = CompletableDeferred<Unit>()
            val calendarGate = CompletableDeferred<Result<Map<String, List<ComposeHomeSection>>>>()
            val snapshotStarted = CompletableDeferred<Unit>()
            val snapshotGate = CompletableDeferred<Result<ComposeCollectionSnapshot>>()

            calendarHandler = {
                calendarStarted.complete(Unit)
                calendarGate.await()
            }
            snapshotHandler = {
                snapshotStarted.complete(Unit)
                snapshotGate.await()
            }

            viewModel.onEvent(CalendarEvent.Action.OnRefresh(loading = true))

            // Both fetchCalendar() and fetchMyCollectionSnapshot() must be in flight concurrently.
            awaitCondition { calendarStarted.isCompleted && snapshotStarted.isCompleted }
            assertEquals(PageStatus.Loading, viewModel.container.stateFlow.value.status)

            // Complete fetchCalendar() while the slow snapshot is still suspended.
            calendarGate.complete(Result.success(refreshedCalendar))

            awaitCondition {
                val uiState = viewModel.container.stateFlow.value
                uiState.status == PageStatus.Idle &&
                    uiState.data.calendarMap["1"]?.map { it.subject.id } == listOf(202L) &&
                    cache.putCount > cachePutsBeforeRefresh
            }

            // Snapshot must still be pending when Loading cleared and calendar rendered.
            assertFalse(snapshotGate.isCompleted)
            assertEquals(CollectionType.DOING, viewModel.container.stateFlow.value.data.collectionStatusMap[101L])

            // Complete the slow snapshot and verify collectionStatusMap merges asynchronously.
            snapshotGate.complete(Result.success(snapshotFor("alice", 202L to CollectionType.WISH)))

            awaitCondition {
                viewModel.container.stateFlow.value.data.collectionStatusMap[202L] == CollectionType.WISH
            }
            assertEquals(PageStatus.Idle, viewModel.container.stateFlow.value.status)
            assertEquals(listOf(202L), viewModel.container.stateFlow.value.data.calendarMap["1"]?.map { it.subject.id })
        } finally {
            viewModel.viewModelScope.cancel()
            viewModel.container.cancel()
            userManager.cancel()
        }
    }

    @Test
    fun userSwitchDuringInFlightRefreshCancelsSnapshotAndDiscardsStaleResults() = runBlocking {
        val alice = ComposeUser(id = 1L, username = "alice", nickname = "Alice")
        val bob = ComposeUser(id = 2L, username = "bob", nickname = "Bob")
        val calendarData = mapOf("1" to listOf(section(101L), section(303L)))

        val aliceRefreshSnapshotStarted = CompletableDeferred<Unit>()
        val aliceRefreshSnapshotGate = CompletableDeferred<Result<ComposeCollectionSnapshot>>()
        var aliceSnapshotCancelled = false
        var gateAliceSnapshot = false

        val userManager = TestUserManagerFactory.create(user = alice)
        val repository = ControllableCalendarSubjectRepository(
            calendarProvider = { Result.success(calendarData) },
            snapshotProvider = {
                val currentUsername = userManager.userInfo.username
                if (currentUsername == "alice" && gateAliceSnapshot) {
                    aliceRefreshSnapshotStarted.complete(Unit)
                    try {
                        aliceRefreshSnapshotGate.await()
                    } catch (cancelled: CancellationException) {
                        aliceSnapshotCancelled = true
                        throw cancelled
                    }
                } else if (currentUsername == "bob") {
                    Result.success(snapshotFor("bob", 303L to CollectionType.DONE))
                } else {
                    Result.success(snapshotFor("alice", 101L to CollectionType.DOING))
                }
            },
        )
        val viewModel = CalendarViewModel(
            args = Screen.Calendar(isToday = true),
            multiLevelCache = NoOpMultiLevelCache(),
            subjectRepository = repository,
            userManager = userManager,
            personalStateStore = PersonalStateStore(),
        )

        try {
            awaitCondition {
                val uiState = viewModel.container.stateFlow.value
                uiState.status == PageStatus.Idle &&
                    uiState.data.collectionStatusMap[101L] == CollectionType.DOING
            }

            // Start a refresh for Alice whose collection snapshot stays in flight after calendar completes.
            gateAliceSnapshot = true
            viewModel.onEvent(CalendarEvent.Action.OnRefresh(loading = true))
            awaitCondition {
                aliceRefreshSnapshotStarted.isCompleted &&
                    viewModel.container.stateFlow.value.status == PageStatus.Idle
            }

            // Switch to Bob mid-flight: Alice's snapshot job must be cancelled and Bob's snapshot applied.
            userManager.login(bob, ComposeAuthToken.Empty)

            awaitCondition {
                aliceSnapshotCancelled &&
                    viewModel.container.stateFlow.value.data.collectionStatusMap[303L] == CollectionType.DONE
            }
            assertFalse(viewModel.container.stateFlow.value.data.collectionStatusMap.containsKey(101L))
        } finally {
            aliceRefreshSnapshotGate.cancel()
            viewModel.viewModelScope.cancel()
            viewModel.container.cancel()
            userManager.cancel()
        }
    }

    @Test
    fun fetchCalendarFailureSetsErrorWithoutWaitingForSlowSnapshot(): Unit = runBlocking {
        val alice = ComposeUser(id = 1L, username = "alice", nickname = "Alice")
        val snapshotStarted = CompletableDeferred<Unit>()
        val snapshotGate = CompletableDeferred<Result<ComposeCollectionSnapshot>>()

        val repository = ControllableCalendarSubjectRepository(
            calendarProvider = { Result.failure(ApiException("calendar unavailable")) },
            snapshotProvider = {
                snapshotStarted.complete(Unit)
                snapshotGate.await()
            },
        )
        val userManager = TestUserManagerFactory.create(user = alice)
        val viewModel = CalendarViewModel(
            args = Screen.Calendar(isToday = true),
            multiLevelCache = NoOpMultiLevelCache(),
            subjectRepository = repository,
            userManager = userManager,
            personalStateStore = PersonalStateStore(),
        )

        try {
            awaitCondition {
                viewModel.container.stateFlow.value.status is PageStatus.Error
            }
            assertIs<PageStatus.Error>(viewModel.container.stateFlow.value.status)
            assertFalse(snapshotGate.isCompleted)

            // Completing the slow snapshot later must preserve PageStatus.Error.
            snapshotGate.complete(Result.success(snapshotFor("alice", 101L to CollectionType.DOING)))
            awaitCondition {
                viewModel.container.stateFlow.value.data.collectionStatusMap[101L] == CollectionType.DOING
            }
            assertIs<PageStatus.Error>(viewModel.container.stateFlow.value.status)
        } finally {
            snapshotGate.cancel()
            viewModel.viewModelScope.cancel()
            viewModel.container.cancel()
            userManager.cancel()
        }
    }

    @Test
    fun signedOutRefreshDoesNotTriggerCollectionSnapshot() = runBlocking {
        val calendarData = mapOf("1" to listOf(section(404L)))
        val repository = ControllableCalendarSubjectRepository(
            calendarProvider = { Result.success(calendarData) },
            snapshotProvider = { error("Signed-out refresh must not fetch collection snapshot") },
        )
        val userManager = TestUserManagerFactory.create(user = ComposeUser.Empty)
        val viewModel = CalendarViewModel(
            args = Screen.Calendar(isToday = true),
            multiLevelCache = NoOpMultiLevelCache(),
            subjectRepository = repository,
            userManager = userManager,
            personalStateStore = PersonalStateStore(),
        )

        try {
            awaitCondition {
                val uiState = viewModel.container.stateFlow.value
                uiState.status == PageStatus.Idle &&
                    uiState.data.calendarMap["1"]?.map { it.subject.id } == listOf(404L)
            }
            assertEquals(0, repository.snapshotCallCount)
            assertTrue(viewModel.container.stateFlow.value.data.collectionStatusMap.isEmpty())
        } finally {
            viewModel.viewModelScope.cancel()
            viewModel.container.cancel()
            userManager.cancel()
        }
    }

    private class ControllableCalendarSubjectRepository(
        private val calendarProvider: suspend () -> Result<Map<String, List<ComposeHomeSection>>>,
        private val snapshotProvider: suspend () -> Result<ComposeCollectionSnapshot>,
    ) : StubSubjectRepository() {
        var snapshotCallCount: Int = 0
            private set

        override suspend fun fetchCalendar(): Result<Map<String, List<ComposeHomeSection>>> =
            calendarProvider()

        override suspend fun fetchMyCollectionSnapshot(
            @SubjectType subjectType: Int,
            @CollectionType collectionType: Int,
            forceRefresh: Boolean,
        ): Result<ComposeCollectionSnapshot> {
            snapshotCallCount += 1
            return snapshotProvider()
        }
    }
}
