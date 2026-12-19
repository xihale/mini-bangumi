package top.xihale.bangumi.mini.features.main.tab.profile.business

import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_collection
import top.xihale.bangumi.mini.core_resource.resources.global_friend
import top.xihale.bangumi.mini.core_resource.resources.global_index
import top.xihale.bangumi.mini.core_resource.resources.global_mono
import top.xihale.bangumi.mini.core_resource.resources.global_timeline
import top.xihale.bangumi.mini.core_resource.resources.index_my_collection
import top.xihale.bangumi.mini.core_resource.resources.index_my_create
import top.xihale.bangumi.mini.core_resource.resources.profile_bio
import top.xihale.bangumi.mini.core_resource.resources.profile_state
import top.xihale.bangumi.mini.core_resource.resources.profile_time_machine
import top.xihale.bangumi.mini.core_resource.resources.type_topic_crt
import top.xihale.bangumi.mini.core_resource.resources.type_topic_person
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.ProfileMenu
import top.xihale.bangumi.mini.shared.core.types.ProfileTab
import top.xihale.bangumi.mini.shared.core.types.list.ListIndexType
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import kotlinx.collections.immutable.persistentListOf

/**
 * [ProfileViewModel]
 *
 * @author why
 * @since 2025/1/12
 */
class ProfileViewModel :
    BaseViewModel<ProfileState, ProfileSideEffect, ProfileEvent.Action>() {

    override fun createInitialState() = ProfileState(
        tabs = persistentListOf(
            ComposeTextTab(ProfileTab.COLLECTION, label = Res.string.global_collection),
            ComposeTextTab(ProfileTab.MONO, label = Res.string.global_mono),
            ComposeTextTab(ProfileTab.INDEX, label = Res.string.global_index),
            ComposeTextTab(ProfileTab.FRIEND, label = Res.string.global_friend),
        ),
        topBarMenu = persistentListOf(
            ComposeTextTab(ProfileMenu.TIME_MACHINE, label = Res.string.profile_time_machine),
            ComposeTextTab(ProfileMenu.BIO, label = Res.string.profile_bio),
            ComposeTextTab(ProfileMenu.COLLECTION, label = Res.string.global_collection),
            ComposeTextTab(ProfileMenu.TIMELINE, label = Res.string.global_timeline),
            ComposeTextTab(ProfileMenu.FRIEND, label = Res.string.global_friend),
            ComposeTextTab(ProfileMenu.STATE, label = Res.string.profile_state),
        ),
        monoTypeFilters = persistentListOf(
            ComposeTextTab(MonoType.CHARACTER, Res.string.type_topic_crt),
            ComposeTextTab(MonoType.PERSON, Res.string.type_topic_person),
        ),
        indexFilters = persistentListOf(
            ComposeTextTab(ListIndexType.USER_CREATE, Res.string.index_my_create),
            ComposeTextTab(ListIndexType.USER_COLLECTION, Res.string.index_my_collection),
        ),
    )

    override fun onEvent(event: ProfileEvent.Action) {
        when (event) {
            ProfileEvent.Action.OnRefresh -> refresh(contentLoading = false)
            is ProfileEvent.Action.OnChangeSubjectTypeFilter -> onChangeSubjectTypeFilter(event.type)
            is ProfileEvent.Action.OnChangeCollectionTypeFilter -> onChangeCollectionTypeFilter(event.type)
            is ProfileEvent.Action.OnChangeCollectionSortFilter -> onChangeCollectionSortFilter(event.type)
        }
    }

    private fun onChangeCollectionSortFilter(type: String) = intent {
        reduceData { state.copy(selectedCollectSort = type) }
    }

    private fun onChangeCollectionTypeFilter(type: Int) = intent {
        reduceData { state.copy(selectedCollectType = type) }
    }

    private fun onChangeSubjectTypeFilter(type: Int) = intent {
        reduceData { state.copy(selectedSubjectType = type) }
    }
}
