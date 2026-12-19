package top.xihale.bangumi.mini.features.mono.detail.business

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_album
import top.xihale.bangumi.mini.core_resource.resources.global_anime_pictures
import top.xihale.bangumi.mini.core_resource.resources.global_character
import top.xihale.bangumi.mini.core_resource.resources.global_collabs
import top.xihale.bangumi.mini.core_resource.resources.global_collection
import top.xihale.bangumi.mini.core_resource.resources.global_index
import top.xihale.bangumi.mini.core_resource.resources.global_works
import top.xihale.bangumi.mini.core_resource.resources.subject_tab_overview
import top.xihale.bangumi.mini.shared.core.types.MonoDetailTab
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.list.ListSubjectType
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.ListSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectPersonWorkBody
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMono
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoInfo
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposePersonPosition
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * [MonoDetailState]
 *
 * @author why
 * @since 2025/1/12
 */
@Immutable
@Serializable
data class MonoDetailState(
    @SerialName("id") val id: Long,
    @SerialName("type") @field:MonoType val type: Int = MonoType.UNKNOWN,
    @SerialName("mono") val mono: ComposeMono = ComposeMono.Empty,
    @SerialName("casts") val casts: SerializeList<ComposeMonoInfo> = persistentListOf(),
    @SerialName("works") val works: SerializeList<ComposeSubjectRelation> = persistentListOf(),
    @SerialName("positions") val positions: SerializeList<ComposePersonPosition> = persistentListOf(),
    @SerialName("comments") val comments: SerializeList<ComposeReply> = persistentListOf(),
) {


    @Composable
    fun rememberTabs() = remember(type) {
        if (type == MonoType.PERSON) {
            persistentListOf(
                ComposeTextTab(MonoDetailTab.OVERVIEW, Res.string.subject_tab_overview),
                ComposeTextTab(MonoDetailTab.CASTS, Res.string.global_character),
                ComposeTextTab(MonoDetailTab.WORKS, Res.string.global_works),
                ComposeTextTab(MonoDetailTab.COLLABS, Res.string.global_collabs),
                ComposeTextTab(MonoDetailTab.INDEX, Res.string.global_index),
                ComposeTextTab(MonoDetailTab.COLLECTIONS, Res.string.global_collection),
            )
        } else {
            persistentListOf(
                ComposeTextTab(MonoDetailTab.OVERVIEW, Res.string.subject_tab_overview),
                ComposeTextTab(MonoDetailTab.CASTS, Res.string.global_character),
                ComposeTextTab(MonoDetailTab.COLLECTIONS, Res.string.global_collection),
                ComposeTextTab(MonoDetailTab.ALBUM, Res.string.global_album),
                ComposeTextTab(MonoDetailTab.ANIME_PICTURES, Res.string.global_anime_pictures),
                ComposeTextTab(MonoDetailTab.INDEX, Res.string.global_index),
            )
        }
    }


    @Composable
    fun rememberPersonWorkParam(@SubjectType subjectType: Int, position: Int): ListSubjectParam {
        return remember(subjectType, position) {
            ListSubjectParam(
                type = ListSubjectType.PERSON_WORK,
                personWork = SubjectPersonWorkBody(
                    personId = id,
                    subjectType = subjectType,
                    position = position,
                )
            )
        }
    }
}
