package top.xihale.bangumi.mini.features.index.page.dialog

import androidx.compose.runtime.Immutable
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.response.bgm.index.ComposeIndex
import kotlinx.collections.immutable.persistentListOf

/**
 * [IndexDialogState]
 *
 * @author why
 * @since 2025/1/12
 */
@Immutable
data class IndexDialogState(
    val indexList: SerializeList<ComposeIndex> = persistentListOf(),
    val creatingIndex: Boolean = false,
)
