package top.xihale.bangumi.mini.shared.ui.view.subject

import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHostState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectInterest
import top.xihale.bangumi.mini.shared.ui.component.dialog.sheet.BottomSheetDialogState
import top.xihale.bangumi.mini.shared.ui.component.popup.PopupTipState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SubjectQuickCollectControllerTest {

    private fun createController(
        isLogin: Boolean,
        onRequireSignIn: () -> Unit = {},
    ): SubjectQuickCollectController {
        val scope = CoroutineScope(SupervisorJob())
        val sheetState = SheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            positionalThreshold = { 0f },
            velocityThreshold = { 0f },
        )
        return SubjectQuickCollectController(
            scope = scope,
            subjectRepositoryProvider = { error("subjectRepository should not be accessed") },
            collectionRepositoryProvider = { error("collectionRepository should not be accessed") },
            userManagerProvider = { error("userManager should not be accessed directly") },
            personalStateStoreProvider = { error("personalStateStore should not be accessed") },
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
}
