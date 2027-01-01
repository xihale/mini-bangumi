package top.xihale.bangumi.mini.shared.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.tween
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.MonotonicFrameClock
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import top.xihale.bangumi.mini.shared.core.types.settings.SettingNavigationAnimation
import top.xihale.bangumi.mini.shared.ui.component.emoji.shouldAnimateReactionBounce
import top.xihale.bangumi.mini.shared.ui.component.emoji.shouldTriggerReactionExplosion
import top.xihale.bangumi.mini.shared.ui.component.image.DEFAULT_IMAGE_CROSSFADE_MS
import top.xihale.bangumi.mini.shared.ui.component.image.resolveImageCrossfadeDurationMs
import top.xihale.bangumi.mini.shared.ui.component.navigation.resolveEffectiveNavigationAnimation
import top.xihale.bangumi.mini.shared.ui.view.zen.resolveZenQuickScrubEnterDelayMs
import top.xihale.bangumi.mini.shared.ui.view.zen.resolveZenQuickScrubPopupInteractive
import top.xihale.bangumi.mini.shared.ui.view.zen.shouldDismissZenQuickScrubImmediately
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ReducedMotionAndFadeFeedbackTest {

    @Test
    fun reducedMotionScaleDetectionHandlesAndroidScaleAnimatorsAndFallback() {
        assertTrue(isReducedMotionFromScale(animatorDurationScale = 0f, animatorsEnabled = true))
        assertTrue(isReducedMotionFromScale(animatorDurationScale = -1f, animatorsEnabled = true))
        assertTrue(isReducedMotionFromScale(animatorDurationScale = 1f, animatorsEnabled = false))
        assertFalse(isReducedMotionFromScale(animatorDurationScale = 1f, animatorsEnabled = true))
        assertFalse(isReducedMotionFromScale(animatorDurationScale = 0.5f, animatorsEnabled = true))

        // Fallback to MotionDurationScale when platform animator scale is unavailable
        assertTrue(
            isReducedMotionFromScale(
                animatorDurationScale = null,
                animatorsEnabled = true,
                motionDurationScaleFactor = 0f,
            )
        )
        assertFalse(
            isReducedMotionFromScale(
                animatorDurationScale = null,
                animatorsEnabled = true,
                motionDurationScaleFactor = 1f,
            )
        )
        assertFalse(
            isReducedMotionFromScale(
                animatorDurationScale = null,
                animatorsEnabled = true,
                motionDurationScaleFactor = null,
            )
        )
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Test
    fun bgmMotionSchemeSwitchesBetweenStandardAndExpressive() {
        val standardScheme = resolveBgmMotionScheme(reducedMotion = true)
        val expressiveScheme = resolveBgmMotionScheme(reducedMotion = false)

        val expectedStandardSpec = MotionScheme.standard().defaultSpatialSpec<Float>() as SpringSpec<Float>
        val actualStandardSpec = standardScheme.defaultSpatialSpec<Float>() as SpringSpec<Float>
        assertEquals(expectedStandardSpec.dampingRatio, actualStandardSpec.dampingRatio)
        assertEquals(expectedStandardSpec.stiffness, actualStandardSpec.stiffness)

        val expectedExpressiveSpec = MotionScheme.expressive().defaultSpatialSpec<Float>() as SpringSpec<Float>
        val actualExpressiveSpec = expressiveScheme.defaultSpatialSpec<Float>() as SpringSpec<Float>
        assertEquals(expectedExpressiveSpec.dampingRatio, actualExpressiveSpec.dampingRatio)
        assertEquals(expectedExpressiveSpec.stiffness, actualExpressiveSpec.stiffness)

        assertTrue(
            actualStandardSpec.dampingRatio > actualExpressiveSpec.dampingRatio,
            "Expected standard motion scheme to be less bouncy than expressive",
        )
    }

    @Test
    fun screenNavHostDisablesSpatialTransitionsWhenReducedMotionActive() {
        assertEquals(
            SettingNavigationAnimation.NONE,
            resolveEffectiveNavigationAnimation(
                navigationAnimation = SettingNavigationAnimation.CONTAINER_TRANSFORM,
                reducedMotion = true,
            ),
        )
        assertEquals(
            SettingNavigationAnimation.NONE,
            resolveEffectiveNavigationAnimation(
                navigationAnimation = SettingNavigationAnimation.SLIDE,
                reducedMotion = true,
            ),
        )
        assertEquals(
            SettingNavigationAnimation.FADE,
            resolveEffectiveNavigationAnimation(
                navigationAnimation = SettingNavigationAnimation.FADE,
                reducedMotion = true,
            ),
        )
        assertEquals(
            SettingNavigationAnimation.NONE,
            resolveEffectiveNavigationAnimation(
                navigationAnimation = SettingNavigationAnimation.NONE,
                reducedMotion = true,
            ),
        )

        // When reduced motion is off, user preference is preserved
        assertEquals(
            SettingNavigationAnimation.CONTAINER_TRANSFORM,
            resolveEffectiveNavigationAnimation(
                navigationAnimation = SettingNavigationAnimation.CONTAINER_TRANSFORM,
                reducedMotion = false,
            ),
        )
        assertEquals(
            SettingNavigationAnimation.SLIDE,
            resolveEffectiveNavigationAnimation(
                navigationAnimation = SettingNavigationAnimation.SLIDE,
                reducedMotion = false,
            ),
        )
    }

    @Test
    fun zenQuickScrubSkipsStaggerDelayUnderReducedMotion() {
        assertEquals(0L, resolveZenQuickScrubEnterDelayMs(index = 0, reducedMotion = true))
        assertEquals(0L, resolveZenQuickScrubEnterDelayMs(index = 3, reducedMotion = true))
        assertEquals(0L, resolveZenQuickScrubEnterDelayMs(index = 10, reducedMotion = true))

        assertEquals(0L, resolveZenQuickScrubEnterDelayMs(index = 0, reducedMotion = false))
        assertEquals(24L, resolveZenQuickScrubEnterDelayMs(index = 2, reducedMotion = false))
        assertEquals(60L, resolveZenQuickScrubEnterDelayMs(index = 8, reducedMotion = false))
    }

    @Test
    fun zenQuickScrubDismissesImmediatelyUnderReducedMotionAndReleasesTouchesDuringExit() {
        assertTrue(shouldDismissZenQuickScrubImmediately(reducedMotion = true))
        assertFalse(shouldDismissZenQuickScrubImmediately(reducedMotion = false))

        assertTrue(resolveZenQuickScrubPopupInteractive(isScrubbing = false, cardShown = true))
        assertFalse(resolveZenQuickScrubPopupInteractive(isScrubbing = false, cardShown = false))
        assertFalse(resolveZenQuickScrubPopupInteractive(isScrubbing = true, cardShown = true))
        assertFalse(resolveZenQuickScrubPopupInteractive(isScrubbing = true, cardShown = false))
    }

    @Test
    fun reactionChipSuppressesExplosionOnUnselectAndReducedMotion() {
        assertTrue(shouldTriggerReactionExplosion(isCurrentlySelected = false, reducedMotion = false))
        assertFalse(shouldTriggerReactionExplosion(isCurrentlySelected = true, reducedMotion = false))
        assertFalse(shouldTriggerReactionExplosion(isCurrentlySelected = false, reducedMotion = true))
        assertFalse(shouldTriggerReactionExplosion(isCurrentlySelected = true, reducedMotion = true))

        assertTrue(shouldAnimateReactionBounce(reducedMotion = false))
        assertFalse(shouldAnimateReactionBounce(reducedMotion = true))
    }

    @Test
    fun imageCrossfadeDurationUses150MsDefaultAndDisablesUnderReducedMotion() {
        assertEquals(DEFAULT_IMAGE_CROSSFADE_MS, resolveImageCrossfadeDurationMs(reducedMotion = false))
        assertEquals(150, resolveImageCrossfadeDurationMs(reducedMotion = false))
        assertEquals(0, resolveImageCrossfadeDurationMs(reducedMotion = true))
    }

    @Test
    fun defaultIndicationEqualityAndTargetAlphaRespectReducedMotion() {
        val lightNormal = DefaultIndication(darkTheme = false, reducedMotion = false)
        val lightReduced = DefaultIndication(darkTheme = false, reducedMotion = true)
        val darkNormal = DefaultIndication(darkTheme = true, reducedMotion = false)
        val darkReduced = DefaultIndication(darkTheme = true, reducedMotion = true)

        assertEquals(DefaultIndication(darkTheme = false), lightNormal)
        assertEquals(DefaultIndication(darkTheme = false, reducedMotion = true), lightReduced)
        assertEquals(lightReduced.hashCode(), DefaultIndication(darkTheme = false, reducedMotion = true).hashCode())
        assertNotEquals(lightNormal, lightReduced)
        assertNotEquals(darkNormal, darkReduced)
        assertNotEquals(lightReduced, darkReduced)

        val pressedAlpha = lightNormal.pressedColor.alpha
        val hoverAlpha = lightNormal.hoveredOrFocusedColor.alpha

        assertEquals(
            pressedAlpha,
            resolveIndicationTargetAlpha(
                isPressed = true,
                isHovered = true,
                isFocused = false,
                pressedAlpha = pressedAlpha,
                hoveredOrFocusedAlpha = hoverAlpha,
            ),
        )
        assertEquals(
            hoverAlpha,
            resolveIndicationTargetAlpha(
                isPressed = false,
                isHovered = true,
                isFocused = false,
                pressedAlpha = pressedAlpha,
                hoveredOrFocusedAlpha = hoverAlpha,
            ),
        )
        assertEquals(
            hoverAlpha,
            resolveIndicationTargetAlpha(
                isPressed = false,
                isHovered = false,
                isFocused = true,
                pressedAlpha = pressedAlpha,
                hoveredOrFocusedAlpha = hoverAlpha,
            ),
        )
        assertEquals(
            0f,
            resolveIndicationTargetAlpha(
                isPressed = false,
                isHovered = false,
                isFocused = false,
                pressedAlpha = pressedAlpha,
                hoveredOrFocusedAlpha = hoverAlpha,
            ),
        )

        assertEquals(
            DEFAULT_INDICATION_FADE_IN_MS,
            resolveIndicationFadeDurationMs(currentAlpha = 0f, targetAlpha = pressedAlpha, reducedMotion = false),
        )
        assertEquals(
            DEFAULT_INDICATION_FADE_OUT_MS,
            resolveIndicationFadeDurationMs(currentAlpha = pressedAlpha, targetAlpha = 0f, reducedMotion = false),
        )
        assertEquals(
            0,
            resolveIndicationFadeDurationMs(currentAlpha = 0f, targetAlpha = pressedAlpha, reducedMotion = true),
        )
        assertEquals(
            0,
            resolveIndicationFadeDurationMs(currentAlpha = pressedAlpha, targetAlpha = 0f, reducedMotion = true),
        )
    }

    @Test
    fun fadeIndicationAnimatableInterpolatesWhenEnabledAndSnapsWhenReduced() = runTest {
        val frameClock = object : MonotonicFrameClock {
            private var frameTimeNanos = 0L
            override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
                delay(16L)
                frameTimeNanos += 16_000_000L
                return onFrame(frameTimeNanos)
            }
        }

        val indication = DefaultIndication(darkTheme = false, reducedMotion = false)
        val pressedAlpha = indication.pressedColor.alpha
        val animatable = Animatable(0f)
        val fadeInSamples = mutableListOf<Float>()
        val fadeOutSamples = mutableListOf<Float>()

        withContext(frameClock) {
            val enterJob = launch {
                val enterDuration = resolveIndicationFadeDurationMs(
                    currentAlpha = animatable.value,
                    targetAlpha = pressedAlpha,
                    reducedMotion = false,
                )
                animatable.animateTo(
                    targetValue = pressedAlpha,
                    animationSpec = tween(durationMillis = enterDuration),
                ) {
                    fadeInSamples.add(value)
                }
            }
            enterJob.join()
            assertEquals(pressedAlpha, animatable.value, absoluteTolerance = 1e-4f)
            assertTrue(
                fadeInSamples.any { it > 0f && it < pressedAlpha },
                "Expected intermediate alpha values during press fade-in, got $fadeInSamples",
            )

            val exitJob = launch {
                val exitDuration = resolveIndicationFadeDurationMs(
                    currentAlpha = animatable.value,
                    targetAlpha = 0f,
                    reducedMotion = false,
                )
                animatable.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = exitDuration),
                ) {
                    fadeOutSamples.add(value)
                }
            }
            exitJob.join()
            assertEquals(0f, animatable.value, absoluteTolerance = 1e-4f)
            assertTrue(
                fadeOutSamples.any { it > 0f && it < pressedAlpha },
                "Expected intermediate alpha values during release fade-out, got $fadeOutSamples",
            )
        }
    }
}
