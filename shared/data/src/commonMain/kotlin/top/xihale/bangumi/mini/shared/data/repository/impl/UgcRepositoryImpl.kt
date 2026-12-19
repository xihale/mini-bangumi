package top.xihale.bangumi.mini.shared.data.repository.impl

import androidx.paging.PagingConfig
import top.xihale.bangumi.mini.shared.data.api.client.ApiClient
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.manager.bbcodeToHtml
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeDollarItem
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeGroupHomepage
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeStatus
import top.xihale.bangumi.mini.shared.data.parser.bgm.BlogParser
import top.xihale.bangumi.mini.shared.data.parser.bgm.GroupParser
import top.xihale.bangumi.mini.shared.data.repository.UgcRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class UgcRepositoryImpl(
    private val client: ApiClient,
    private val pagingConfig: PagingConfig,
    private val blogParser: BlogParser,
    private val groupParser: GroupParser,
    private val userManager: UserManager,
) : UgcRepository {

    override suspend fun fetchDollarsChat(): Result<List<ComposeDollarItem>> = client.requestWebApi {
        val rawItems = fetchDollarChat()
        withContext(Dispatchers.Default) {
            rawItems.map {
                it.copy(
                    content = it.msg.bbcodeToHtml(),
                    avatar = "https://bgm.tv/pic/user/l/" + it.avatar
                )
            }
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
