package top.xihale.bangumi.mini.features.preivew.main.business

import androidx.compose.runtime.Immutable
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf

/**
 * [PreviewMainState]
 *
 * @author why
 * @since 2025/1/12
 */
@Immutable
data class PreviewMainState(
    val index: Int,
    val title: String,
    val items: SerializeList<String> = persistentListOf(),
    val contextMenus: PersistentList<ComposeTextTab<Int>> = persistentListOf(),
)
