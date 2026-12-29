package top.xihale.bangumi.mini.shared.ui.view.zen

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 显示设置默认配置测试。
 */
class ZenDisplayOptionsTest {

    @Test
    fun defaultDisplayPreferencesMatchExpectedValues() {
        val defaults = ComposeZenDisplayPreferences.Default

        assertEquals(ZenViewMode.MINIMAL, defaults.viewMode)
        assertTrue(defaults.showRank)
        assertTrue(defaults.showScore)
        assertTrue(defaults.showDate)
        assertTrue(defaults.showComment)
        assertFalse(defaults.showTags)
    }
}
