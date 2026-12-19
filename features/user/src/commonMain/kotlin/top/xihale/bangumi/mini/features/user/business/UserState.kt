package top.xihale.bangumi.mini.features.user.business

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_collection
import top.xihale.bangumi.mini.core_resource.resources.global_friend
import top.xihale.bangumi.mini.core_resource.resources.global_timeline
import top.xihale.bangumi.mini.core_resource.resources.profile_bio
import top.xihale.bangumi.mini.core_resource.resources.profile_state
import top.xihale.bangumi.mini.core_resource.resources.profile_time_machine
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.CollectionWebSortType
import top.xihale.bangumi.mini.shared.core.types.ProfileMenu
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.list.ListSubjectType
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.ListSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectCollectionBody
import top.xihale.bangumi.mini.shared.data.model.response.base.ComposeSection
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * [UserState]
 *
 * @author why
 * @since 2025/1/12
 */
@Immutable
@Serializable
data class UserState(
    @SerialName("username") val username: String = "",
    @SerialName("user") val user: ComposeUser = ComposeUser.Empty,
    @SerialName("time_machine") val timeMachine: SerializeList<ComposeSection<ComposeSubject>> = persistentListOf(),

    /**
     * 收藏 TAB 过滤项目
     */
    @field:CollectionType
    @SerialName("selectedCollectType") val selectedCollectType: Int = CollectionType.DONE,
    @field:SubjectType
    @SerialName("selectedSubjectType") val selectedSubjectType: Int = SubjectType.ANIME,
    @field:CollectionWebSortType
    @SerialName("selectedCollectSort") val selectedCollectSort: String = CollectionWebSortType.COLLECT_TIME,
) {

    @Composable
    fun rememberListSubjectParam(username: String): ListSubjectParam {
        return remember(selectedCollectType, selectedSubjectType, selectedCollectSort, username) {
            ListSubjectParam(
                type = ListSubjectType.USER_COLLECTION,
                collection = SubjectCollectionBody(
                    username = username,
                    subjectType = selectedSubjectType,
                    collectionType = selectedCollectType,
                    collectionSort = selectedCollectSort
                )
            )
        }
    }

    @Composable
    fun rememberTabs() = remember {
        persistentListOf(
            ComposeTextTab(ProfileMenu.TIME_MACHINE, Res.string.profile_time_machine),
            ComposeTextTab(ProfileMenu.BIO, Res.string.profile_bio),
            ComposeTextTab(ProfileMenu.COLLECTION, Res.string.global_collection),
            ComposeTextTab(ProfileMenu.TIMELINE, Res.string.global_timeline),
            ComposeTextTab(ProfileMenu.FRIEND, Res.string.global_friend),
            ComposeTextTab(ProfileMenu.STATE, Res.string.profile_state),
        )
    }
}
