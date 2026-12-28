package top.xihale.bangumi.mini.shared.data

import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.json.Json
import top.xihale.bangumi.mini.shared.core.types.FeatureType
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeSetting
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class ComposeSettingSerializationTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun `default HomeTabConfig includes Tracking in tab4`() {
        val homeTab = ComposeSetting.HomeTabConfig.Default
        assertEquals(FeatureType.TYPE_HOME, homeTab.tab1)
        assertEquals(FeatureType.TYPE_TIMELINE, homeTab.tab2)
        assertEquals(FeatureType.TYPE_SUBJECT_BROWSER, homeTab.tab3)
        assertEquals(FeatureType.TYPE_TRACKING, homeTab.tab4)
        assertEquals(FeatureType.TYPE_PROFILE, homeTab.tab5)
    }

    @Test
    fun `legacy HomeTabConfig json without trackingTabDefaultMigratedV1 preserves tab4 unset and defaults flag to false`() {
        val legacyJson = """{"homeTab":{"tab1":"home","tab2":"timeline","tab3":"subject_browser","tab4":"unset","tab5":"profile"}}"""
        val decoded = json.decodeFromString(ComposeSetting.serializer(), legacyJson)

        assertEquals(FeatureType.TYPE_UNSET, decoded.homeTab.tab4)
        assertFalse(decoded.homeTab.trackingTabDefaultMigratedV1)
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
