package top.xihale.bangumi.mini.features.index.detail.page

import androidx.compose.runtime.Immutable
import top.xihale.bangumi.mini.shared.core.types.IndexCatWebTabType

@Immutable
data class IndexDetailPageState(
    val type: String = IndexCatWebTabType.ALL,
)
