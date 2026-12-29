package top.xihale.bangumi.mini.features.main.tab.tracking.page

import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TrackingEpisodeDestinationTest {

    @Test
    fun `trackingEpisodeDetailDestination returns EpisodeDetail for positive episode id`() {
        assertEquals(
            Screen.EpisodeDetail(1L),
            trackingEpisodeDetailDestination(ComposeEpisode(id = 1L)),
        )
        assertEquals(
            Screen.EpisodeDetail(123456L),
            trackingEpisodeDetailDestination(ComposeEpisode(id = 123456L)),
        )
    }

    @Test
    fun `trackingEpisodeDetailDestination returns null for non-positive episode id`() {
        assertNull(trackingEpisodeDetailDestination(ComposeEpisode(id = 0L)))
        assertNull(trackingEpisodeDetailDestination(ComposeEpisode(id = -1L)))
    }
}
