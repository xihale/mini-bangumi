package top.xihale.bangumi.mini.features.main.tab.timeline.business

import androidx.compose.runtime.Immutable
import top.xihale.bangumi.mini.shared.core.types.TimelineTab
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import kotlinx.collections.immutable.persistentListOf

/**
 * [TimelineState]
 *
 * @author why
 * @since 2025/1/12
 */
@Immutable
data class TimelineState(
    val actions: SerializeList<ComposeTextTab<Int>> = persistentListOf(),
    val selectedMode: Int = TimelineTab.TIMELINE_FRIEND
)
