package top.xihale.bangumi.mini.shared.ui.view.subject

import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHostState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import top.xihale.bangumi.mini.shared.core.exception.ApiException
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.LoadingState
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectInterest
import top.xihale.bangumi.mini.shared.data.repository.CollectionRepository
import top.xihale.bangumi.mini.shared.test.fixtures.StubCollectionRepository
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
        collectionRepository: CollectionRepository? = null,
        personalStateStore: PersonalStateStore? = null,
        onRequireSignIn: () -> Unit = {},
    ): SubjectQuickCollectController {
        val sheetState = SheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            positionalThreshold = { 0f },
            velocityThreshold = { 0f },
        )
        return SubjectQuickCollectController(
            scope = scope,
            subjectRepositoryProvider = { error("subjectRepository should not be accessed") },
            collectionRepositoryProvider = { collectionRepository ?: error("collectionRepository should not be accessed") },
            userManagerProvider = { error("userManager should not be accessed directly") },
            personalStateStoreProvider = { personalStateStore ?: error("personalStateStore should not be accessed") },
            tipState = PopupTipState(scope, SnackbarHostState()),
            dialogState = BottomSheetDialogState(sheetState = sheetState, cancelable = true),
            onRequireSignIn = onRequireSignIn,
            isLoginProvider = { isLogin },
        )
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
}
