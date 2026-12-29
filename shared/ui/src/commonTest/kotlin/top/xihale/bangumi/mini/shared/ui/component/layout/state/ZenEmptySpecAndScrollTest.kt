package top.xihale.bangumi.mini.shared.ui.component.layout.state

import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.empty_filter_title
import top.xihale.bangumi.mini.core_resource.resources.empty_mono_filter_subtitle
import top.xihale.bangumi.mini.core_resource.resources.empty_reset_filters
import top.xihale.bangumi.mini.core_resource.resources.global_empty_content
import top.xihale.bangumi.mini.core_resource.resources.global_refresh
import top.xihale.bangumi.mini.core_resource.resources.ic_action_image
import top.xihale.bangumi.mini.core_resource.resources.ic_filter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ZenEmptySpecAndScrollTest {

    @Test
    fun sharedPagingWrappersDefaultUserScrollEnabledToTrue() {
        assertTrue(DEFAULT_PAGING_USER_SCROLL_ENABLED)
    }

    @Test
    fun stateEmptyAndErrorMinHeightIsCompact() {
        assertEquals(240.dp, DefaultStateLayoutMinHeight)
    }

    @Test
    fun resolveEffectiveEmptySpecFallsBackToDefaultWhenNull() {
        val spec = resolveEffectiveEmptySpec(null)

        assertEquals(Res.drawable.ic_action_image, spec.icon)
        assertEquals(Res.string.global_empty_content, spec.titleRes)
        assertNull(spec.title)
        assertNull(spec.subtitle)
        assertNull(spec.subtitleRes)
        assertNotNull(spec.primaryAction)
        assertTrue(spec.primaryAction.bindRefresh)
        assertEquals(Res.string.global_refresh, spec.primaryAction.textRes)
        assertNull(spec.secondaryAction)
    }

    @Test
    fun resolveEffectiveEmptySpecPreservesCustomSpec() {
        val resetAction = ZenEmptyAction(
            textRes = Res.string.empty_reset_filters,
            onClick = {},
        )
        val refreshAction = ZenEmptyAction.refresh()
        val custom = ZenEmptySpec(
            icon = Res.drawable.ic_filter,
            titleRes = Res.string.empty_filter_title,
            subtitleRes = Res.string.empty_mono_filter_subtitle,
            primaryAction = resetAction,
            secondaryAction = refreshAction,
        )

        val resolved = resolveEffectiveEmptySpec(custom)

        assertEquals(custom, resolved)
        assertEquals(Res.drawable.ic_filter, resolved.icon)
        assertEquals(Res.string.empty_filter_title, resolved.titleRes)
        assertEquals(Res.string.empty_mono_filter_subtitle, resolved.subtitleRes)
        assertEquals(resetAction, resolved.primaryAction)
        assertEquals(refreshAction, resolved.secondaryAction)
    }

    @Test
    fun resolveZenEmptyActionBindsRefreshCallbackWhenBindRefreshIsTrue() {
        var refreshCalls = 0
        val resolved = resolveZenEmptyAction(
            action = ZenEmptyAction.refresh(),
            resolvedText = "刷新",
            onRefresh = { refreshCalls++ },
        )

        assertNotNull(resolved)
        assertEquals("刷新", resolved.text)
        resolved.onClick()
        assertEquals(1, refreshCalls)
    }

    @Test
    fun resolveZenEmptyActionPrefersExplicitOnClickOverRefresh() {
        var resetCalls = 0
        var refreshCalls = 0
        val action = ZenEmptyAction(
            textRes = Res.string.empty_reset_filters,
            onClick = { resetCalls++ },
            bindRefresh = true,
        )

        val resolved = resolveZenEmptyAction(
            action = action,
            resolvedText = "重置筛选",
            onRefresh = { refreshCalls++ },
        )

        assertNotNull(resolved)
        assertEquals("重置筛选", resolved.text)
        resolved.onClick()
        assertEquals(1, resetCalls)
        assertEquals(0, refreshCalls)
    }

    @Test
    fun resolveZenEmptyActionReturnsNullWhenHiddenOrIncomplete() {
        val noop = {}

        assertNull(resolveZenEmptyAction(action = null, resolvedText = "刷新", onRefresh = noop))
        assertNull(resolveZenEmptyAction(action = ZenEmptyAction.refresh(), resolvedText = null, onRefresh = noop))
        assertNull(resolveZenEmptyAction(action = ZenEmptyAction.refresh(), resolvedText = "   ", onRefresh = noop))
        assertNull(
            resolveZenEmptyAction(
                action = ZenEmptyAction(text = "无回调动作", onClick = null, bindRefresh = false),
                resolvedText = "无回调动作",
                onRefresh = noop,
            )
        )
        assertNull(
            resolveZenEmptyAction(
                action = ZenEmptyAction.refresh(),
                resolvedText = "刷新",
                onRefresh = null,
            )
        )
    }

    @Test
    fun filterEmptySpecResolvesIndependentPrimaryAndSecondaryActions() {
        var resetCalls = 0
        var refreshCalls = 0
        val spec = ZenEmptySpec(
            icon = Res.drawable.ic_filter,
            titleRes = Res.string.empty_filter_title,
            subtitleRes = Res.string.empty_mono_filter_subtitle,
            primaryAction = ZenEmptyAction(
                textRes = Res.string.empty_reset_filters,
                onClick = { resetCalls++ },
            ),
            secondaryAction = ZenEmptyAction.refresh(),
        )

        val primary = resolveZenEmptyAction(
            action = spec.primaryAction,
            resolvedText = "重置筛选",
            onRefresh = { refreshCalls++ },
        )
        val secondary = resolveZenEmptyAction(
            action = spec.secondaryAction,
            resolvedText = "刷新",
            onRefresh = { refreshCalls++ },
        )

        assertNotNull(primary)
        assertNotNull(secondary)
        primary.onClick()
        secondary.onClick()
        assertEquals(1, resetCalls)
        assertEquals(1, refreshCalls)
    }
}
