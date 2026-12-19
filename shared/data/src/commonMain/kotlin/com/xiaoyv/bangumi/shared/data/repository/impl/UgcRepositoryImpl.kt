package com.xiaoyv.bangumi.shared.data.repository.impl

import androidx.paging.PagingConfig
import com.xiaoyv.bangumi.shared.data.api.client.ApiClient
import com.xiaoyv.bangumi.shared.data.manager.app.UserManager
import com.xiaoyv.bangumi.shared.data.manager.bbcodeToHtml
import com.xiaoyv.bangumi.shared.data.model.response.bgm.ComposeDollarItem
import com.xiaoyv.bangumi.shared.data.model.response.bgm.ComposeGroupHomepage
import com.xiaoyv.bangumi.shared.data.model.response.bgm.ComposeStatus
import com.xiaoyv.bangumi.shared.data.parser.bgm.BlogParser
import com.xiaoyv.bangumi.shared.data.parser.bgm.GroupParser
import com.xiaoyv.bangumi.shared.data.repository.UgcRepository

class UgcRepositoryImpl(
    private val client: ApiClient,
    private val pagingConfig: PagingConfig,
    private val blogParser: BlogParser,
    private val groupParser: GroupParser,
    private val userManager: UserManager,
) : UgcRepository {

    override suspend fun fetchDollarsChat(): Result<List<ComposeDollarItem>> = client.requestWebApi {
        fetchDollarChat().map {
            it.copy(
                content = it.msg.bbcodeToHtml(),
                avatar = "https://bgm.tv/pic/user/l/" + it.avatar
            )
        }
    }

    override suspend fun fetchGroupHomepage(): Result<ComposeGroupHomepage> = client.requestWebApi {
        with(groupParser) {
            fetchGroupHomepage()
                .fetchGroupHomepageConverted()
        }
    }

    override suspend fun summitDollarsChat(message: String): Result<ComposeStatus> = client.requestWebApi {
        summitDollarsChat(message = message)
    }
}
