@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)

package top.xihale.bangumi.mini.shared.ui.component.navigation

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.ui.geometry.Rect
import top.xihale.bangumi.mini.shared.core.types.settings.SettingNavigationAnimation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ScreenAnimationTest {

    @Test
    fun containerTransformPopFadeAndScaleHaveMatchingDurationWithoutDeadTail() {
        val popFade = ContainerTransformNavTransitions.SPEC_POP_EXIT_FADE
        val popScale = ContainerTransformNavTransitions.SPEC_POP_EXIT_SCALE

        assertEquals(CONTAINER_TRANSFORM_EXIT_DURATION_MS, popFade.durationMillis)
        assertEquals(CONTAINER_TRANSFORM_EXIT_DURATION_MS, popScale.durationMillis)
        assertEquals(popFade.durationMillis, popScale.durationMillis)
        assertTrue(popFade.durationMillis in 200..240)
        assertEquals(0, popFade.delay)
        assertEquals(0, popScale.delay)
    }

    @Test
    fun containerTransformEnterSpecsUseSnappyTimingsWithoutDelayedLinearExit() {
        val enterFade = ContainerTransformNavTransitions.SPEC_ENTER_FADE
        val enterScale = ContainerTransformNavTransitions.SPEC_ENTER_SCALE
        val exitFade = ContainerTransformNavTransitions.SPEC_EXIT_FADE

        assertTrue(enterFade.durationMillis in 260..300)
        assertTrue(enterScale.durationMillis in 260..300)
        assertEquals(CONTAINER_TRANSFORM_EXIT_DURATION_MS, exitFade.durationMillis)
        assertEquals(0, exitFade.delay)
        assertNotEquals(LinearEasing, exitFade.easing)
    }

    @Test
    fun zenBoundsTransformMatchesMaterial3ExpressiveSpatialSpring() {
        val spec = ZenBoundsTransform.createAnimationSpec(Rect.Zero, Rect(0f, 0f, 100f, 100f))
        val springSpec = assertIs<SpringSpec<Rect>>(spec)

        assertEquals(380f, springSpec.stiffness)
        assertEquals(0.9f, springSpec.dampingRatio)
        assertEquals(280, CONTAINER_TRANSFORM_DURATION_MS)
        assertEquals(220, CONTAINER_TRANSFORM_EXIT_DURATION_MS)
        assertTrue(CONTAINER_TRANSFORM_EXIT_DURATION_MS <= CONTAINER_TRANSFORM_DURATION_MS)
    }

    @Test
    fun predictiveBackFadeKeepsTopScreenLargelyOpaqueThroughMidSwipe() {
        assertEquals(0f, PredictiveBackFadeEasing.transform(0f))
        assertEquals(1f, PredictiveBackFadeEasing.transform(1f))

        // 50% gesture progress must keep alpha >= 90% (fade progress <= 10%) to avoid text bleed-through.
        val fadeAtHalf = PredictiveBackFadeEasing.transform(0.5f)
        assertTrue(fadeAtHalf <= 0.10f, "Expected fade <= 0.10 at 50% progress, got $fadeAtHalf")

        // Late-accelerating curve must still progress monotonically through the second half.
        val fadeAtThreeQuarters = PredictiveBackFadeEasing.transform(0.75f)
        assertTrue(fadeAtThreeQuarters > fadeAtHalf)
        assertTrue(fadeAtThreeQuarters < 1f)
        assertEquals(PredictiveBackFadeEasing, SPEC_PREDICTIVE_FLOAT.easing)
    }

    @Test
    fun slideTransitionEasingDistributesMotionAcrossFullDuration() {
        val progressAtQuarter = SlideTransitionEasing.transform(0.25f)
        val progressAtHalf = SlideTransitionEasing.transform(0.5f)
        val remainingSecondHalf = 1f - progressAtHalf

        assertTrue(
            progressAtQuarter < 0.60f,
            "Expected smooth start instead of 95% snap at 25% duration, got $progressAtQuarter",
        )
        assertTrue(
            remainingSecondHalf >= 0.20f,
            "Expected meaningful motion in second half without visual stall, remaining=$remainingSecondHalf",
        )
        assertEquals(SlideTransitionEasing, SPEC_OFFSET.easing)
        assertEquals(SlideTransitionEasing, SPEC_FLOAT.easing)
    }

    @Test
    fun pagerNavHostUsesFastCrossfadeAndRespectsNoneSetting() {
        assertEquals(150, TabCrossfadeNavTransitions.DURATION_MS)
        assertEquals(150, TabCrossfadeNavTransitions.SPEC_FADE.durationMillis)
        assertFalse(isPagerCrossfadeEnabled(SettingNavigationAnimation.NONE))
        assertTrue(isPagerCrossfadeEnabled(SettingNavigationAnimation.CONTAINER_TRANSFORM))
        assertTrue(isPagerCrossfadeEnabled(SettingNavigationAnimation.SLIDE))
        assertTrue(isPagerCrossfadeEnabled(SettingNavigationAnimation.FADE))
    }
}
