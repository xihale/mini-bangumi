package top.xihale.bangumi.mini.shared.data.repository.impl

import androidx.paging.PagingConfig
import top.xihale.bangumi.mini.shared.core.types.list.ListGroupType
import top.xihale.bangumi.mini.shared.core.utils.requireNoError
import top.xihale.bangumi.mini.shared.data.api.client.ApiClient
import top.xihale.bangumi.mini.shared.data.cache.SingleFlight
import top.xihale.bangumi.mini.shared.data.manager.app.PreferenceStore
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CreateGroupTopicRequest
import top.xihale.bangumi.mini.shared.data.model.request.list.group.ListGroupParam
import top.xihale.bangumi.mini.shared.data.model.response.base.ComposeId
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeGroup
import top.xihale.bangumi.mini.shared.data.repository.GroupRepository
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController
import top.xihale.bangumi.mini.shared.data.repository.datasource.createMemoryOffsetLimitPagingController

class GroupRepositoryImpl(
    private val client: ApiClient,
    private val pagingConfig: PagingConfig,
    private val preferenceStore: PreferenceStore,
) : GroupRepository {

    private val singleFlight = SingleFlight()

    override fun fetchGroupPager(param: ListGroupParam): MemoryPagingController<ComposeGroup, String> {
        return createMemoryOffsetLimitPagingController(
            pagingConfig = pagingConfig,
            idSelector = { it.name },
            onLoadData = {
                when (param.type) {
                    ListGroupType.BROWSER -> client.nextGroupApi.getGroups(
                        mode = param.browser.mode.value,
                        sort = param.browser.sort,
                        offset = it,
                        limit = pagingConfig.pageSize,
                    ).result

                    ListGroupType.USER -> client.nextUserApi.getUserGroups(
                        username = param.username,
                        offset = it,
                        limit = pagingConfig.pageSize,
                    ).result

                    else -> error("暂不支持该类型")
                }
            },
        )
    }

    override suspend fun fetchGroupDetail(name: String): Result<ComposeGroup> =
        singleFlight.execute("group_detail:$name") {
            client.requestNextGroupApi {
                getGroup(name)
            }
        }

    override suspend fun submitJoinOrExitGroup(
        name: String,
        isJoin: Boolean,
    ): Result<ComposeGroup> = client.requestWebApi(disableRedirect = true) {
        if (isJoin) {
            submitJoinGroup(name, preferenceStore.userInfo.formHash).requireNoError()
        } else {
            submitExitGroup(name, preferenceStore.userInfo.formHash).requireNoError()
        }
        client.nextGroupApi.getGroup(name)
    }

    override suspend fun submitCreateGroupTopic(
        groupName: String,
        title: String,
        content: String,
        turnstile: String
    ): Result<ComposeId> = client.requestNextGroupApi {
        createGroupTopic(
            groupName = groupName,
            createGroupTopicRequest = CreateGroupTopicRequest(
                title = title,
                content = content,
                turnstileToken = turnstile
            )
        )
    }
}
