package top.xihale.bangumi.mini.shared.ui.view.episode

import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 剧集格子下拉菜单挂载判定测试。
 */
class EpisodeCellMenuTest {

    @Test
    fun nonSplitterEpisodeMountsDropMenu() {
        val normalEpisode = ComposeEpisode(
            id = 1001L,
            sortOrder = 1.0,
            splitter = "",
        )

        assertTrue(shouldMountEpisodeDropMenu(normalEpisode))
    }

    @Test
    fun splitterCellDoesNotMountDropMenu() {
        val splitterCell = ComposeEpisode(
            id = 0L,
            sortOrder = 0.0,
            splitter = "SP",
        )

        assertFalse(shouldMountEpisodeDropMenu(splitterCell))
    }
}
