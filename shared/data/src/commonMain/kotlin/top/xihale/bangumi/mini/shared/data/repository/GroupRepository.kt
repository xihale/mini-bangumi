package top.xihale.bangumi.mini.shared.data.repository

import top.xihale.bangumi.mini.shared.data.model.request.list.group.ListGroupParam
import top.xihale.bangumi.mini.shared.data.model.response.base.ComposeId
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeGroup
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController

interface GroupRepository {
    fun fetchGroupPager(param: ListGroupParam): MemoryPagingController<ComposeGroup, String>

    suspend fun fetchGroupDetail(name: String): Result<ComposeGroup>

    suspend fun submitJoinOrExitGroup(name: String, isJoin: Boolean): Result<ComposeGroup>

    suspend fun submitCreateGroupTopic(
        groupName: String,
        title: String,
        content: String,
        turnstile: String,
    ): Result<ComposeId>
}
