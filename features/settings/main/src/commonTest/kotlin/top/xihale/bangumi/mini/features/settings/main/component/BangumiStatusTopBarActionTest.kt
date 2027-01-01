package top.xihale.bangumi.mini.features.settings.main.component

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BangumiStatusTopBarActionTest {

    @Test
    fun okStatusDoesNotBreatheWhileAbnormalOrUnknownStatusesDo() {
        assertFalse(shouldStatusDotBreathe("ok"))
        assertTrue(shouldStatusDotBreathe("degraded"))
        assertTrue(shouldStatusDotBreathe("down"))
        assertTrue(shouldStatusDotBreathe(null))
        assertTrue(shouldStatusDotBreathe("unknown"))
    }

    @Test
    fun reducedMotionAlwaysSuppressesStatusBreathingTransition() {
        assertFalse(shouldRunStatusBreathing(enabled = true, reducedMotion = true))
        assertFalse(shouldRunStatusBreathing(enabled = false, reducedMotion = true))
        assertFalse(shouldRunStatusBreathing(enabled = false, reducedMotion = false))
        assertTrue(shouldRunStatusBreathing(enabled = true, reducedMotion = false))
    }
}
