package top.xihale.bangumi.mini.features.index.detail.business

import androidx.compose.runtime.Immutable
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.index.ComposeIndex
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import kotlinx.collections.immutable.persistentListOf

/**
 * [IndexDetailState]
 *
 * @author why
 * @since 2025/1/12
 */
@Immutable
data class IndexDetailState(
    val id: Long = 0L,
    val index: ComposeIndex = ComposeIndex.Empty,
    val tabs: SerializeList<ComposeTextTab<String>> = persistentListOf(),
    val replies: SerializeList<ComposeReply> = persistentListOf(),
    val isOwner: Boolean = false,
    val updatingIndex: Boolean = false,
)
