package top.xihale.bangumi.mini.shared.data

import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.json.Json
import top.xihale.bangumi.mini.shared.core.types.FeatureType
import top.xihale.bangumi.mini.shared.core.types.settings.SettingTrackingSortMode
import top.xihale.bangumi.mini.shared.core.types.settings.SettingUpdateChannel
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeSetting
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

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
        assertEquals(true, FeatureType.TYPE_RAKUEN in homeTab.homeActions)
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
        assertEquals(SettingTrackingSortMode.ON_AIR, decoded.ui.trackingSortMode)
        assertEquals(emptyList<Long>(), decoded.ui.pinnedTrackingSubjectIds)
        assertFalse(decoded.ui.trackingSlideHintDismissed)
        assertTrue(decoded.ui.trackingShowGameInAll)
    }

    @Test
    fun `trackingShowGameInAll serializes and deserializes round-trip`() {
        val disabled = ComposeSetting(
            ui = ComposeSetting.UIConfig(
                trackingShowGameInAll = false,
            ),
        )
        val encoded = json.encodeToString(ComposeSetting.serializer(), disabled)
        val decoded = json.decodeFromString(ComposeSetting.serializer(), encoded)

        assertFalse(decoded.ui.trackingShowGameInAll)
    }

    @Test
    fun `trackingSortMode serializes and deserializes round-trip for all modes`() {
        val modes = listOf(
            SettingTrackingSortMode.ON_AIR,
            SettingTrackingSortMode.RECENTLY_UPDATED,
            SettingTrackingSortMode.PROGRESS,
            SettingTrackingSortMode.RATING,
            SettingTrackingSortMode.TITLE,
        )
        modes.forEach { mode ->
            val original = ComposeSetting(
                ui = ComposeSetting.UIConfig(
                    trackingSortMode = mode,
                    trackingDesc = true,
                ),
            )
            val encoded = json.encodeToString(ComposeSetting.serializer(), original)
            val decoded = json.decodeFromString(ComposeSetting.serializer(), encoded)

            assertEquals(mode, decoded.ui.trackingSortMode)
            assertEquals(true, decoded.ui.trackingDesc)
        }
    }

    @Test
    fun `trackingSlideHintDismissed serializes and deserializes`() {
        val original = ComposeSetting(
            ui = ComposeSetting.UIConfig(
                trackingSlideHintDismissed = true,
            ),
        )
        val encoded = json.encodeToString(ComposeSetting.serializer(), original)
        val decoded = json.decodeFromString(ComposeSetting.serializer(), encoded)

        assertEquals(true, decoded.ui.trackingSlideHintDismissed)
    }

    @Test
    fun `defaultUpdateChannel selects PREVIEW for prerelease semver and RELEASE otherwise`() {
        assertEquals(
            SettingUpdateChannel.PREVIEW,
            ComposeSetting.NetworkConfig.defaultUpdateChannel("0.0.1-beta.1"),
        )
        assertEquals(
            SettingUpdateChannel.PREVIEW,
            ComposeSetting.NetworkConfig.defaultUpdateChannel("v1.2.3-rc.1"),
        )
        assertEquals(
            SettingUpdateChannel.RELEASE,
            ComposeSetting.NetworkConfig.defaultUpdateChannel("1.0.0"),
        )
        assertEquals(
            SettingUpdateChannel.RELEASE,
            ComposeSetting.NetworkConfig.defaultUpdateChannel("v2.3.4"),
        )
        assertEquals(
            SettingUpdateChannel.RELEASE,
            ComposeSetting.NetworkConfig.defaultUpdateChannel(""),
        )
        assertEquals(
            SettingUpdateChannel.RELEASE,
            ComposeSetting.NetworkConfig.defaultUpdateChannel("invalid"),
        )
    }

    @Test
    fun `legacy NetworkConfig json without updateChannelDefaultMigratedV1 preserves RELEASE and defaults flag to false`() {
        val legacyJson = """{"network":{"updateChannel":0}}"""
        val decoded = json.decodeFromString(ComposeSetting.serializer(), legacyJson)

        assertEquals(SettingUpdateChannel.RELEASE, decoded.network.updateChannel)
        assertFalse(decoded.network.updateChannelDefaultMigratedV1)
    }
}
