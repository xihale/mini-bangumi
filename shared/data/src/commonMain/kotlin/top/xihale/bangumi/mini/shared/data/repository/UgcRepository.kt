package top.xihale.bangumi.mini.shared.data.repository

import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeDollarItem
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeGroupHomepage
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeStatus

interface UgcRepository {
    suspend fun fetchDollarsChat(): Result<List<ComposeDollarItem>>

    suspend fun fetchGroupHomepage(): Result<ComposeGroupHomepage>

    suspend fun summitDollarsChat(message: String): Result<ComposeStatus>
}
