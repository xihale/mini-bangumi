package top.xihale.bangumi.mini.shared.ui.view.subject

import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHostState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.jetbrains.compose.resources.StringResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.collect_cancel_success
import top.xihale.bangumi.mini.shared.core.exception.ApiException
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.LoadingState
import top.xihale.bangumi.mini.shared.data.manager.app.AppEvent
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectInterest
import top.xihale.bangumi.mini.shared.data.repository.CollectionRepository
import top.xihale.bangumi.mini.shared.data.repository.SubjectRepository
import top.xihale.bangumi.mini.shared.test.fixtures.StubCollectionRepository
import top.xihale.bangumi.mini.shared.test.fixtures.StubSubjectRepository
import top.xihale.bangumi.mini.shared.ui.component.dialog.sheet.BottomSheetDialogState
import top.xihale.bangumi.mini.shared.ui.component.popup.PopupTipState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SubjectQuickCollectControllerTest {

    private fun createController(
        isLogin: Boolean,
        scope: CoroutineScope = CoroutineScope(SupervisorJob()),
        subjectRepository: SubjectRepository? = null,
        collectionRepository: CollectionRepository? = null,
        personalStateStore: PersonalStateStore? = null,
        onRequireSignIn: () -> Unit = {},
        stringResolver: suspend (StringResource) -> String = { it.key },
    ): SubjectQuickCollectController {
        val sheetState = SheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            positionalThreshold = { 0f },
            velocityThreshold = { 0f },
        )
        return SubjectQuickCollectController(
            scope = scope,
            subjectRepositoryProvider = { subjectRepository ?: error("subjectRepository should not be accessed") },
            collectionRepositoryProvider = { collectionRepository ?: error("collectionRepository should not be accessed") },
            userManagerProvider = { error("userManager should not be accessed directly") },
            personalStateStoreProvider = { personalStateStore ?: error("personalStateStore should not be accessed") },
            tipState = PopupTipState(scope, SnackbarHostState()),
            dialogState = BottomSheetDialogState(sheetState = sheetState, cancelable = true),
            onRequireSignIn = onRequireSignIn,
            isLoginProvider = { isLogin },
        ).also {
            it.stringResolver = stringResolver
        }
    }

    @Test
    fun openForGuestInvokesRequireSignInWithoutOpeningDialog() {
        var signInRequests = 0
        val controller = createController(
            isLogin = false,
            onRequireSignIn = { signInRequests++ },
        )
        val subject = ComposeSubject(
            id = 12345L,
            name = "Test Subject",
            interest = ComposeSubjectInterest(type = CollectionType.DOING),
        )

        controller.open(subject)

        assertEquals(1, signInRequests)
        assertFalse(controller.dialogState.showing)
        assertEquals(ComposeSubject.Empty, controller.editingSubject)
    }

    @Test
    fun openForSignedInUserOpensDialogWithoutInvokingRequireSignIn() {
        var signInRequests = 0
        val controller = createController(
            isLogin = true,
            onRequireSignIn = { signInRequests++ },
        )
        val subject = ComposeSubject(
            id = 12345L,
            name = "Test Subject",
            interest = ComposeSubjectInterest(type = CollectionType.DOING),
        )

        controller.open(subject)

        assertEquals(0, signInRequests)
        assertTrue(controller.dialogState.showing)
        assertEquals(subject, controller.editingSubject)
        assertEquals(null, controller.initialCollectionTypeOverride)
    }

    @Test
    fun openWithInitialTypeOverrideStoresAndClearsOverrideAcrossOpens() {
        val controller = createController(isLogin = true)
        val subject = ComposeSubject(
            id = 54321L,
            name = "Finishing Anime",
            interest = ComposeSubjectInterest(type = CollectionType.DOING),
        )

        controller.open(subject, initialTypeOverride = CollectionType.DONE)
        assertTrue(controller.dialogState.showing)
        assertEquals(CollectionType.DONE, controller.initialCollectionTypeOverride)

        controller.open(subject)
        assertEquals(null, controller.initialCollectionTypeOverride)
    }

    @Test
    fun openIgnoresInvalidSubjectForGuestAndSignedInUser() {
        var signInRequests = 0
        val guestController = createController(
            isLogin = false,
            onRequireSignIn = { signInRequests++ },
        )

        guestController.open(ComposeSubject.Empty)
        guestController.open(ComposeSubject(id = 0L))

        assertEquals(0, signInRequests)
        assertFalse(guestController.dialogState.showing)
        assertEquals(ComposeSubject.Empty, guestController.editingSubject)
    }

    @Test
    fun submitIgnoresDuplicateCallsWhileInFlightAndAllowsRetryAfterFailure() = runTest {
        val firstGate = CompletableDeferred<Result<Unit>>()
        val secondGate = CompletableDeferred<Result<Unit>>()
        var submitCalls = 0

        val collectionRepository = object : StubCollectionRepository() {
            override suspend fun submitUpdateSubjectCollection(
                subjectId: Long,
                update: CollectionSubjectParam,
            ): Result<Unit> {
                submitCalls += 1
                return if (submitCalls == 1) firstGate.await() else secondGate.await()
            }
        }

        val controllerScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        try {
            val controller = createController(
                isLogin = true,
                scope = controllerScope,
                collectionRepository = collectionRepository,
                personalStateStore = PersonalStateStore(),
            )
            val subject = ComposeSubject(
                id = 12345L,
                name = "Test Subject",
                interest = ComposeSubjectInterest(type = CollectionType.DOING),
            )
            controller.open(subject)

            val param = CollectionSubjectParam(type = CollectionType.DONE, rate = 8)
            controller.submit(param)
            controller.submit(param)
            controller.submit(param)
            advanceUntilIdle()

            assertEquals(1, submitCalls)
            assertEquals(LoadingState.Loading, controller.collectionLoading)

            firstGate.complete(Result.failure(ApiException(message = "网络异常")))
            advanceUntilIdle()

            assertIs<LoadingState.Error>(controller.collectionLoading)

            // 失败后锁已释放，允许用户再次提交
            controller.submit(param)
            advanceUntilIdle()
            assertEquals(2, submitCalls)
            assertEquals(LoadingState.Loading, controller.collectionLoading)

            secondGate.complete(Result.failure(ApiException(message = "第二次失败")))
            advanceUntilIdle()
            assertIs<LoadingState.Error>(controller.collectionLoading)
        } finally {
            controllerScope.cancel()
        }
    }

    @Test
    fun removeSuccessUpdatesSubjectEmitsPersonalStateEventsAndResolvesToast() = runTest {
        val removedIds = mutableListOf<Long>()
        val resolvedResources = mutableListOf<StringResource>()
        val collectionRepository = object : StubCollectionRepository() {
            override suspend fun submitRemoveSubjectCollection(subjectId: Long): Result<Unit> {
                removedIds += subjectId
                return Result.success(Unit)
            }
        }
        val personalStateStore = PersonalStateStore()
        val subjectEvents = mutableListOf<AppEvent.SubjectUpdated>()
        val trackingEvents = mutableListOf<AppEvent.UpdateTrackingSuccess>()

        val controllerScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        try {
            controllerScope.launch {
                personalStateStore.onSubjectUpdated.collect { subjectEvents += it }
            }
            controllerScope.launch {
                personalStateStore.updateTrackingSuccess.collect { trackingEvents += it }
            }
            advanceUntilIdle()

            val controller = createController(
                isLogin = true,
                scope = controllerScope,
                collectionRepository = collectionRepository,
                personalStateStore = personalStateStore,
                stringResolver = { resource ->
                    resolvedResources += resource
                    "取消收藏成功"
                },
            )
            val subject = ComposeSubject(
                id = 54321L,
                name = "Collected Subject",
                interest = ComposeSubjectInterest(type = CollectionType.DOING, rate = 8),
            )
            controller.open(subject)

            controller.remove()
            advanceUntilIdle()

            assertEquals(listOf(54321L), removedIds)
            assertEquals(CollectionType.UNKNOWN, controller.editingSubject.interest.type)
            assertEquals(LoadingState.NotLoading, controller.collectionLoading)
            assertEquals(listOf(Res.string.collect_cancel_success), resolvedResources)

            assertEquals(1, subjectEvents.size)
            assertEquals(54321L, subjectEvents.single().id)
            assertTrue(subjectEvents.single().isMutation)
            assertEquals(CollectionType.UNKNOWN, subjectEvents.single().data.interest.type)
            assertEquals(
                CollectionType.UNKNOWN,
                personalStateStore.state.value.subjects[54321L]?.interest?.type,
            )

            assertEquals(1, trackingEvents.size)
            assertEquals(54321L, trackingEvents.single().id)
        } finally {
            controllerScope.cancel()
        }
    }

    @Test
    fun removeIgnoresDuplicateCallsWhileInFlightAndAllowsRetryAfterFailure() = runTest {
        val firstGate = CompletableDeferred<Result<Unit>>()
        val secondGate = CompletableDeferred<Result<Unit>>()
        var removeCalls = 0
        var submitCalls = 0

        val collectionRepository = object : StubCollectionRepository() {
            override suspend fun submitRemoveSubjectCollection(subjectId: Long): Result<Unit> {
                removeCalls += 1
                return if (removeCalls == 1) firstGate.await() else secondGate.await()
            }

            override suspend fun submitUpdateSubjectCollection(
                subjectId: Long,
                update: CollectionSubjectParam,
            ): Result<Unit> {
                submitCalls += 1
                return Result.success(Unit)
            }
        }

        val controllerScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        try {
            val controller = createController(
                isLogin = true,
                scope = controllerScope,
                collectionRepository = collectionRepository,
                personalStateStore = PersonalStateStore(),
            )
            val subject = ComposeSubject(
                id = 24680L,
                name = "Retry Subject",
                interest = ComposeSubjectInterest(type = CollectionType.DONE),
            )
            controller.open(subject)

            controller.remove()
            controller.remove()
            controller.submit(CollectionSubjectParam(type = CollectionType.DOING))
            advanceUntilIdle()

            assertEquals(1, removeCalls)
            assertEquals(0, submitCalls)
            assertEquals(LoadingState.Loading, controller.collectionLoading)

            firstGate.complete(Result.failure(ApiException(message = "删除失败")))
            advanceUntilIdle()

            assertIs<LoadingState.Error>(controller.collectionLoading)
            assertTrue(controller.dialogState.showing)
            assertEquals(CollectionType.DONE, controller.editingSubject.interest.type)

            // 失败后锁已释放，允许用户重试删除
            controller.remove()
            advanceUntilIdle()
            assertEquals(2, removeCalls)
            assertEquals(LoadingState.Loading, controller.collectionLoading)

            secondGate.complete(Result.success(Unit))
            advanceUntilIdle()
            assertEquals(LoadingState.NotLoading, controller.collectionLoading)
            assertEquals(CollectionType.UNKNOWN, controller.editingSubject.interest.type)
        } finally {
            controllerScope.cancel()
        }
    }

    @Test
    fun removeIgnoresEmptyAndUncollectedSubjects() = runTest {
        var removeCalls = 0
        val detailGate = CompletableDeferred<Result<ComposeSubject>>()
        val subjectRepository = object : StubSubjectRepository() {
            override suspend fun fetchSubjectDetail(subjectId: Long): Result<ComposeSubject> {
                return detailGate.await()
            }
        }
        val collectionRepository = object : StubCollectionRepository() {
            override suspend fun submitRemoveSubjectCollection(subjectId: Long): Result<Unit> {
                removeCalls += 1
                return Result.success(Unit)
            }
        }

        val controllerScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        try {
            val controller = createController(
                isLogin = true,
                scope = controllerScope,
                subjectRepository = subjectRepository,
                collectionRepository = collectionRepository,
                personalStateStore = PersonalStateStore(),
            )

            // 未打开任何条目时直接忽略
            controller.remove()
            advanceUntilIdle()
            assertEquals(0, removeCalls)
            assertEquals(LoadingState.NotLoading, controller.collectionLoading)

            // 未收藏条目（含后台回填详情尚未返回时）直接忽略
            val uncollected = ComposeSubject(
                id = 13579L,
                name = "Uncollected Subject",
                interest = ComposeSubjectInterest(type = CollectionType.UNKNOWN),
            )
            controller.open(uncollected)
            controller.remove()
            advanceUntilIdle()
            assertEquals(0, removeCalls)
            assertEquals(CollectionType.UNKNOWN, controller.editingSubject.interest.type)

            // 回填完成后若仍为未收藏，继续忽略
            detailGate.complete(Result.success(uncollected))
            advanceUntilIdle()
            controller.remove()
            advanceUntilIdle()
            assertEquals(0, removeCalls)
            assertEquals(LoadingState.NotLoading, controller.collectionLoading)
        } finally {
            controllerScope.cancel()
        }
    }
}
