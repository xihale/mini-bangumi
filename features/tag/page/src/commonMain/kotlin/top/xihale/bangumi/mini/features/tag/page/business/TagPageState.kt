package top.xihale.bangumi.mini.features.tag.page.business

import androidx.compose.runtime.Immutable
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeTag
import kotlinx.collections.immutable.persistentListOf

/**
 * [TagPageState]
 *
 * @author why
 * @since 2025/1/12
 */
@Immutable
data class TagPageState(
    val tags: SerializeList<ComposeTag> = persistentListOf(),
    val keyword: String = "",
    @field:SubjectType val subjectType: Int = SubjectType.ANIME,
)
