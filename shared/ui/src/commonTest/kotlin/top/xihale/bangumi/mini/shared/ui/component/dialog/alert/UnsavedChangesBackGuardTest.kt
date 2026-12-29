package top.xihale.bangumi.mini.shared.ui.component.dialog.alert

import kotlin.test.Test
import kotlin.test.assertEquals

class UnsavedChangesBackGuardTest {

    @Test
    fun requestExit_exitsImmediatelyWhenClean() {
        var dirty = false
        var dialogShown = 0
        var discarded = 0
        val controller = UnsavedChangesBackGuardController(
            hasUnsavedChanges = { dirty },
            onShowDialog = { dialogShown++ },
            onDiscard = { discarded++ },
        )

        controller.requestExit()

        assertEquals(0, dialogShown)
        assertEquals(1, discarded)
    }

    @Test
    fun requestExit_showsDialogWhenDirty_andOnlyDiscardsOnConfirm() {
        var dirty = true
        var dialogShown = 0
        var discarded = 0
        val controller = UnsavedChangesBackGuardController(
            hasUnsavedChanges = { dirty },
            onShowDialog = { dialogShown++ },
            onDiscard = { discarded++ },
        )

        controller.requestExit()
        assertEquals(1, dialogShown)
        assertEquals(0, discarded)

        controller.confirmDiscard()
        assertEquals(1, dialogShown)
        assertEquals(1, discarded)
    }

    @Test
    fun onSystemBack_tracksDynamicDirtyStateTransitions() {
        var dirty = false
        var dialogShown = 0
        var discarded = 0
        val controller = UnsavedChangesBackGuardController(
            hasUnsavedChanges = { dirty },
            onShowDialog = { dialogShown++ },
            onDiscard = { discarded++ },
        )

        dirty = true
        controller.onSystemBack()
        assertEquals(1, dialogShown)
        assertEquals(0, discarded)

        dirty = false
        controller.requestExit()
        assertEquals(1, dialogShown)
        assertEquals(1, discarded)
    }

    @Test
    fun requestExit_promptsRepeatedlyWhenCancelledWhileDirty() {
        var dialogShown = 0
        var discarded = 0
        val controller = UnsavedChangesBackGuardController(
            hasUnsavedChanges = { true },
            onShowDialog = { dialogShown++ },
            onDiscard = { discarded++ },
        )

        controller.requestExit()
        controller.requestExit()

        assertEquals(2, dialogShown)
        assertEquals(0, discarded)

        controller.confirmDiscard()
        assertEquals(2, dialogShown)
        assertEquals(1, discarded)
    }
}
