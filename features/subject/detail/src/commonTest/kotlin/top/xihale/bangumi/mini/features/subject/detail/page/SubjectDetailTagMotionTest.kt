package top.xihale.bangumi.mini.features.subject.detail.page

import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme
import androidx.compose.ui.unit.IntSize
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class SubjectDetailTagMotionTest {

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Test
    fun subjectDetailTagUsesSnapUnderReducedMotionAndMotionSchemeOtherwise() {
        val expressiveScheme = MotionScheme.expressive()
        val reducedSpec = resolveSubjectDetailTagContentSizeSpec(
            reducedMotion = true,
            motionScheme = expressiveScheme,
        )
        assertIs<SnapSpec<IntSize>>(reducedSpec)

        val normalSpec = resolveSubjectDetailTagContentSizeSpec(
            reducedMotion = false,
            motionScheme = expressiveScheme,
        )
        val expectedSpring = expressiveScheme.defaultSpatialSpec<IntSize>() as SpringSpec<IntSize>
        val actualSpring = assertIs<SpringSpec<IntSize>>(normalSpec)
        assertEquals(expectedSpring.dampingRatio, actualSpring.dampingRatio)
        assertEquals(expectedSpring.stiffness, actualSpring.stiffness)
    }
}
