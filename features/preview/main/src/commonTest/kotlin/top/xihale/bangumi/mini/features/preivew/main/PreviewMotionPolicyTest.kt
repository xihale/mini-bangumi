package top.xihale.bangumi.mini.features.preivew.main

import top.xihale.bangumi.mini.shared.core.types.settings.SettingNavigationAnimation
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PreviewMotionPolicyTest {

    @Test
    fun reducedMotionDisablesOriginTransformAndSnapsTransitionsForAllModes() {
        val modes = listOf(
            SettingNavigationAnimation.CONTAINER_TRANSFORM,
            SettingNavigationAnimation.SLIDE,
            SettingNavigationAnimation.FADE,
            SettingNavigationAnimation.NONE,
        )

        modes.forEach { mode ->
            val policy = resolvePreviewMotionPolicy(
                navigationAnimation = mode,
                reducedMotion = true,
            )
            assertTrue(policy.animationDisabled, "Expected animationDisabled=true for mode=$mode under reduced motion")
            assertFalse(policy.useOriginTransform, "Expected useOriginTransform=false for mode=$mode under reduced motion")
        }
    }

    @Test
    fun normalMotionRespectsUserNavigationAnimationSetting() {
        val containerPolicy = resolvePreviewMotionPolicy(
            navigationAnimation = SettingNavigationAnimation.CONTAINER_TRANSFORM,
            reducedMotion = false,
        )
        assertFalse(containerPolicy.animationDisabled)
        assertTrue(containerPolicy.useOriginTransform)

        val fadePolicy = resolvePreviewMotionPolicy(
            navigationAnimation = SettingNavigationAnimation.FADE,
            reducedMotion = false,
        )
        assertFalse(fadePolicy.animationDisabled)
        assertFalse(fadePolicy.useOriginTransform)

        val nonePolicy = resolvePreviewMotionPolicy(
            navigationAnimation = SettingNavigationAnimation.NONE,
            reducedMotion = false,
        )
        assertTrue(nonePolicy.animationDisabled)
        assertFalse(nonePolicy.useOriginTransform)
    }
}
