package top.xihale.bangumi.mini.features.community.group.business

import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import org.orbitmvi.orbit.syntax.Syntax
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.postRequireLogin
import top.xihale.bangumi.mini.shared.core.mvi.postToast
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.mvi.reduceError
import top.xihale.bangumi.mini.shared.core.mvi.withActionLoading
import top.xihale.bangumi.mini.shared.core.types.PublishPostType
import top.xihale.bangumi.mini.shared.core.types.list.ListTopicType
import top.xihale.bangumi.mini.shared.core.utils.toUiError
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.manager.bbcodeToHtml
import top.xihale.bangumi.mini.shared.data.model.request.list.topic.ListTopicParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.topic.ComposeTopicDetail
import top.xihale.bangumi.mini.shared.data.repository.GroupRepository
import top.xihale.bangumi.mini.shared.data.repository.TopicRepository
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * 小组详情页状态控制器，负责加载小组信息、管理加入/退出状态及提供小组话题分页流。
 *
 * @param args 小组详情页路由参数。
 * @param groupRepository 小组数据仓库。
 * @param topicRepository 话题数据仓库，用于分页加载小组话题。
 * @param userManager 当前登录用户管理器。
 * @param personalStateStore 全局个人状态事件存储，用于监听小组话题发布成功事件。
 */
class GroupDetailViewModel(
    private val args: Screen.GroupDetail,
    private val groupRepository: GroupRepository,
    private val topicRepository: TopicRepository,
    private val userManager: UserManager,
    private val personalStateStore: PersonalStateStore,
) : BaseViewModel<GroupDetailState, GroupDetailSideEffect, GroupDetailEvent.Action>() {

    private val topicsController = topicRepository.fetchTopicPager(
        ListTopicParam(
            type = ListTopicType.GROUP_TARGET,
            groupName = args.groupName,
        ),
    )

    /**
     * 小组话题分页数据流。
     */
    val topics: Flow<PagingData<ComposeTopicDetail>> = topicsController.cachedIn(viewModelScope)

    init {
        viewModelScope.launch {
            personalStateStore.publishSuccess
                .filter {
                    it.type == PublishPostType.TOPIC_GROUP && it.publishAttachId == args.groupName
                }
                .collect {
                    topicsController.refresh()
                }
        }
    }

    override fun initBaseState(): UiState<GroupDetailState> = UiState(
        data = createInitialState(),
        status = PageStatus.Loading,
    )

    override fun createInitialState(): GroupDetailState = GroupDetailState()

    override fun onEvent(event: GroupDetailEvent.Action) {
        when (event) {
            is GroupDetailEvent.Action.OnRefresh -> {
                if (!event.loading) {
                    topicsController.refresh()
                }
                refresh(contentLoading = event.loading)
            }

            GroupDetailEvent.Action.OnToggleMembership -> onToggleMembership()
        }
    }

    /**
     * 提交加入或退出小组请求，并同步更新本地小组信息与简介 HTML。
     */
    private fun onToggleMembership() = intent {
        if (!userManager.isLogin) {
            postRequireLogin()
            return@intent
        }

        val currentGroup = state.data.group
        if (state.data.isMembershipUpdating || currentGroup.name.isBlank()) return@intent

        val targetJoin = !currentGroup.isJoined
        reduceData { state.copy(isMembershipUpdating = true) }

        withActionLoading {
            groupRepository.submitJoinOrExitGroup(
                name = args.groupName,
                isJoin = targetJoin,
            )
        }.onFailure {
            reduceData { state.copy(isMembershipUpdating = false) }
        }.onSuccess { updatedGroup ->
            reduceData {
                state.copy(
                    group = updatedGroup,
                    descriptionHtml = updatedGroup.description.bbcodeToHtml(),
                    isMembershipUpdating = false,
                )
            }
        }
    }

    override suspend fun Syntax<UiState<GroupDetailState>, UiSideEffect<GroupDetailSideEffect>>.refreshSync() {
        groupRepository.fetchGroupDetail(args.groupName)
            .onFailure { reduceError { it } }
            .onSuccess { group ->
                reduceData {
                    state.copy(
                        group = group,
                        descriptionHtml = group.description.bbcodeToHtml(),
                    )
                }
            }
    }
}
