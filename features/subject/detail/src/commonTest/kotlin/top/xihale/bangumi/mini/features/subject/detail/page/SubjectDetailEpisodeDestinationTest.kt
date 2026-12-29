package top.xihale.bangumi.mini.features.subject.detail.page

import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SubjectDetailEpisodeDestinationTest {

    @Test
    fun `subjectDetailEpisodeDestination returns EpisodeDetail for positive episode id`() {
        assertEquals(
            Screen.EpisodeDetail(1L),
            subjectDetailEpisodeDestination(ComposeEpisode(id = 1L)),
        )
        assertEquals(
            Screen.EpisodeDetail(654321L),
            subjectDetailEpisodeDestination(ComposeEpisode(id = 654321L)),
        )
    }

    @Test
    fun `subjectDetailEpisodeDestination returns null for non-positive episode id`() {
        assertNull(subjectDetailEpisodeDestination(ComposeEpisode(id = 0L)))
        assertNull(subjectDetailEpisodeDestination(ComposeEpisode(id = -1L)))
    }
}
