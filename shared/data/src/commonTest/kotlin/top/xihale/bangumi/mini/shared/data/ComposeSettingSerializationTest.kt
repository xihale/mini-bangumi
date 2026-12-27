package top.xihale.bangumi.mini.shared.data

import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.json.Json
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeSetting
import kotlin.test.Test
import kotlin.test.assertEquals

class ComposeSettingSerializationTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun `pinnedTrackingSubjectIds serializes and deserializes in order`() {
        val original = ComposeSetting(
            ui = ComposeSetting.UIConfig(
                pinnedTrackingSubjectIds = persistentListOf(42L, 7L, 999L),
            ),
        )
        val encoded = json.encodeToString(ComposeSetting.serializer(), original)
        val decoded = json.decodeFromString(ComposeSetting.serializer(), encoded)

        assertEquals(listOf(42L, 7L, 999L), decoded.ui.pinnedTrackingSubjectIds)
    }

    @Test
    fun `legacy setting json without pinnedTrackingSubjectIds defaults to empty list`() {
        val legacyJson = """{"ui":{"trackingDesc":true}}"""
        val decoded = json.decodeFromString(ComposeSetting.serializer(), legacyJson)

        assertEquals(true, decoded.ui.trackingDesc)
        assertEquals(emptyList<Long>(), decoded.ui.pinnedTrackingSubjectIds)
    }
}
