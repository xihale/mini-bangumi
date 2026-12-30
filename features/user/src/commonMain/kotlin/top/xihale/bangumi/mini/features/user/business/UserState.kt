package top.xihale.bangumi.mini.features.user.business

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_blog
import top.xihale.bangumi.mini.core_resource.resources.global_collection
import top.xihale.bangumi.mini.core_resource.resources.global_friend
import top.xihale.bangumi.mini.core_resource.resources.global_group
import top.xihale.bangumi.mini.core_resource.resources.global_timeline
import top.xihale.bangumi.mini.core_resource.resources.profile_bio
import top.xihale.bangumi.mini.core_resource.resources.profile_state
import top.xihale.bangumi.mini.core_resource.resources.profile_time_machine
import top.xihale.bangumi.mini.features.user.collection.ComposeZenCollectionState
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.ProfileMenu
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.response.base.ComposeSection
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab

/**
 * 目标用户社交关系加载状态机。
 */
@Immutable
sealed interface RelationshipStatus {
    /**
     * 正在加载好友与绝交关系状态。
     */
    @Immutable
    data object Loading : RelationshipStatus

    /**
     * 社交关系加载完成。
     *
     * @param isFriend 目标用户是否在当前登录用户的好友列表中。
     * @param isBlocked 目标用户是否在当前登录用户的绝交名单中。
     */
    @Immutable
    data class Loaded(
        val isFriend: Boolean,
        val isBlocked: Boolean,
    ) : RelationshipStatus

    /**
     * 好友与绝交列表请求均失败。
     */
    @Immutable
    data object Failed : RelationshipStatus
}

/**
 * 用户主页不可变状态模型。
 *
 * @param username 目标用户名。
 * @param user 用户基础资料与统计信息。
 * @param timeMachine 时光机分组展示条目。
 * @param selectedCollectType 持久化的默认收藏状态维度，取值见 [CollectionType]。
 * @param selectedSubjectType 持久化的默认条目类型维度，取值见 [SubjectType]。
 * @param collection 瞬态 Zen 收藏视图状态（快照与展示偏好由各自独立缓存管理，避免重复落盘）。
 * @param canShowSocialActions 当前会话是否允许展示他人主页社交操作（好友、私信、绝交）。
 * @param relationshipStatus 目标用户的社交关系加载状态机（加载中、已加载、失败）。
 * @param isRelationshipBusy 是否正在执行好友或绝交关系变更请求。
 * @param isSendingPm 是否正在发送站内私信。
 */
@Immutable
@Serializable
data class UserState(
    @SerialName("username") val username: String = "",
    @SerialName("user") val user: ComposeUser = ComposeUser.Empty,
    @SerialName("time_machine") val timeMachine: SerializeList<ComposeSection<ComposeSubject>> = persistentListOf(),
    @field:CollectionType
    @SerialName("selectedCollectType") val selectedCollectType: Int = CollectionType.DONE,
    @field:SubjectType
    @SerialName("selectedSubjectType") val selectedSubjectType: Int = SubjectType.ANIME,
    @Transient val collection: ComposeZenCollectionState = ComposeZenCollectionState(
        subjectType = selectedSubjectType,
        collectionType = selectedCollectType,
    ),
    @Transient val canShowSocialActions: Boolean = false,
    @Transient val relationshipStatus: RelationshipStatus = RelationshipStatus.Loading,
    @Transient val isRelationshipBusy: Boolean = false,
    @Transient val isSendingPm: Boolean = false,
) {
    /**
     * 目标用户是否在当前登录用户的好友列表中（仅在 [RelationshipStatus.Loaded] 态为真）。
     */
    val isFriend: Boolean
        get() = (relationshipStatus as? RelationshipStatus.Loaded)?.isFriend == true

    /**
     * 目标用户是否在当前登录用户的绝交名单中（仅在 [RelationshipStatus.Loaded] 态为真）。
     */
    val isBlocked: Boolean
        get() = (relationshipStatus as? RelationshipStatus.Loaded)?.isBlocked == true

    /**
     * 构造用户主页固定标签页集合。
     */
    @Composable
    fun rememberTabs() = remember {
        persistentListOf(
            ComposeTextTab(ProfileMenu.TIME_MACHINE, Res.string.profile_time_machine),
            ComposeTextTab(ProfileMenu.BIO, Res.string.profile_bio),
            ComposeTextTab(ProfileMenu.COLLECTION, Res.string.global_collection),
            ComposeTextTab(ProfileMenu.TIMELINE, Res.string.global_timeline),
            ComposeTextTab(ProfileMenu.GROUP, Res.string.global_group),
            ComposeTextTab(ProfileMenu.BLOG, Res.string.global_blog),
            ComposeTextTab(ProfileMenu.FRIEND, Res.string.global_friend),
            ComposeTextTab(ProfileMenu.STATE, Res.string.profile_state),
        )
    }
}
