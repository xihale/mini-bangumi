package top.xihale.bangumi.mini.features.main.tab.home.page.mono

import androidx.compose.runtime.Immutable
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.response.base.ComposeSection
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoDisplay
import kotlinx.collections.immutable.persistentListOf

@Immutable
data class HomeMonoState(
    val sections: SerializeList<ComposeSection<ComposeMonoDisplay>> = persistentListOf(),
)


