package top.xihale.bangumi.mini.shared.data.repository

import top.xihale.bangumi.mini.shared.data.model.response.base.ComposeId
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeGroup

interface GroupRepository {
    suspend fun fetchGroupDetail(name: String): Result<ComposeGroup>

    suspend fun submitJoinOrExitGroup(name: String, isJoin: Boolean): Result<ComposeGroup>

    suspend fun submitCreateGroupTopic(
        groupName: String,
        title: String,
        content: String,
        turnstile: String,
    ): Result<ComposeId>
}
