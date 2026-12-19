package top.xihale.bangumi.mini.shared.data.repository.impl

import top.xihale.bangumi.mini.shared.core.utils.defaultJson
import top.xihale.bangumi.mini.shared.core.utils.runResult
import top.xihale.bangumi.mini.shared.data.api.client.ApiClient
import top.xihale.bangumi.mini.shared.data.model.request.anilist.ComposeAniListGraphQLRequest
import top.xihale.bangumi.mini.shared.data.model.response.anilist.ComposeAniListMedia
import top.xihale.bangumi.mini.shared.data.model.response.anilist.ComposeAniListPage
import top.xihale.bangumi.mini.shared.data.model.response.anilist.ComposeAniListSearchResponse
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.repository.AniListRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.decodeFromJsonElement

/**
 * [AniListRepositoryImpl]
 *
 * AniList 数据仓库实现类
 *
 * @author why
 * @since 2026/1/25
 */
class AniListRepositoryImpl(
    private val client: ApiClient,
) : AniListRepository {
    override suspend fun queryGraphQL(request: ComposeAniListGraphQLRequest): Result<ComposeAniListSearchResponse> = client.requestAniListApi {
        queryGraphQL(request)
    }

    override suspend fun fetchAniListMediaBySubjects(subjects: List<ComposeSubject>): Result<Map<Long, ComposeAniListMedia>> = runResult {
        if (subjects.isEmpty()) return@runResult emptyMap()

        // 1. 自动组装单次 GraphQL 批量别名 Query
        val request = ComposeAniListGraphQLRequest.buildBatchSubjectsQuery(subjects)
        if (request.query.isBlank()) return@runResult subjects.associate { it.id to ComposeAniListMedia.Empty }

        // 2. 发起单次 HTTP POST 请求
        val response = client.aniListApi.queryGraphQL(request)
        val dataObject = response.data ?: return@runResult subjects.associate { it.id to ComposeAniListMedia.Empty }

        // 3. 解析并映射返回结果（CPU 解析切到 Dispatchers.Default）
        withContext(Dispatchers.Default) {
            subjects.associate { subject ->
                val subjectKey = "s_${subject.id}"
                val pageElement = dataObject[subjectKey]
                val media = runCatching {
                    val pageData = pageElement?.let { defaultJson.decodeFromJsonElement<ComposeAniListPage>(it) }
                    pageData?.media?.firstOrNull()
                }.getOrNull() ?: ComposeAniListMedia.Empty

                subject.id to media
            }
        }
    }
}
