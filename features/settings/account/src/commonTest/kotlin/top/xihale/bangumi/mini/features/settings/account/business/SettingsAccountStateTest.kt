package top.xihale.bangumi.mini.features.settings.account.business

import kotlinx.collections.immutable.persistentMapOf
import top.xihale.bangumi.mini.shared.core.types.EditInfoType
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class SettingsAccountStateTest {

    private fun baselineState(): SettingsAccountState {
        val items = persistentMapOf(
            EditInfoType.TYPE_NICKNAME to "BangumiUser",
            EditInfoType.TYPE_SIGN to "hello",
        )
        val networkItems = persistentMapOf(
            EditInfoType.TYPE_INTERNET_GITHUB to "xihale",
        )
        return SettingsAccountState(
            items = items,
            networkItems = networkItems,
            initialItems = items,
            initialNetworkItems = networkItems,
        )
    }

    @Test
    fun hasUnsavedChanges_isFalseForDefaultAndLoadedBaseline() {
        assertFalse(SettingsAccountState().hasUnsavedChanges)
        assertFalse(baselineState().hasUnsavedChanges)
    }

    @Test
    fun hasUnsavedChanges_isTrueWhenAvatarBytesPresent() {
        val state = baselineState().copy(avatarBytes = byteArrayOf(1, 2, 3))
        assertTrue(state.hasUnsavedChanges)
    }

    @Test
    fun hasUnsavedChanges_tracksProfileAndNetworkItemEditsAndReverts() {
        val baseline = baselineState()

        val editedProfile = baseline.copy(
            items = persistentMapOf(
                EditInfoType.TYPE_NICKNAME to "UpdatedUser",
                EditInfoType.TYPE_SIGN to "hello",
            )
        )
        assertTrue(editedProfile.hasUnsavedChanges)
        assertFalse(editedProfile.copy(items = baseline.initialItems).hasUnsavedChanges)

        val editedNetwork = baseline.copy(
            networkItems = persistentMapOf(
                EditInfoType.TYPE_INTERNET_GITHUB to "another-handle",
            )
        )
        assertTrue(editedNetwork.hasUnsavedChanges)
        assertFalse(editedNetwork.copy(networkItems = baseline.initialNetworkItems).hasUnsavedChanges)
    }

    @Test
    fun equals_considersBaselineFields() {
        val baseline = baselineState()
        val differentBaseline = baseline.copy(
            initialItems = persistentMapOf(
                EditInfoType.TYPE_NICKNAME to "Other",
                EditInfoType.TYPE_SIGN to "hello",
            )
        )
        assertNotEquals(baseline, differentBaseline)
    }
}
