package top.xihale.bangumi.mini.shared.data.repository.impl

import androidx.paging.PagingConfig
import top.xihale.bangumi.mini.shared.core.types.MonoCastType
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.core.types.list.ListMonoType
import top.xihale.bangumi.mini.shared.core.utils.debugLog
import top.xihale.bangumi.mini.shared.core.utils.runResult
import top.xihale.bangumi.mini.shared.core.utils.toApiPage
import top.xihale.bangumi.mini.shared.data.api.client.ApiClient
import top.xihale.bangumi.mini.shared.data.cache.CacheKey
import top.xihale.bangumi.mini.shared.data.cache.CacheOptions
import top.xihale.bangumi.mini.shared.data.cache.MultiLevelCache
import top.xihale.bangumi.mini.shared.data.cache.SingleFlight
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CreateCommentParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.SearchCharacterFilter
import top.xihale.bangumi.mini.shared.data.model.request.bgm.SearchCharacterParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.SearchPersonFilter
import top.xihale.bangumi.mini.shared.data.model.request.bgm.SearchPersonParam
import top.xihale.bangumi.mini.shared.data.model.request.list.mono.ListMonoParam
import top.xihale.bangumi.mini.shared.data.model.request.list.mono.ListPersonCastParam
import top.xihale.bangumi.mini.shared.data.model.response.base.ComposeId
import top.xihale.bangumi.mini.shared.data.model.response.base.ComposeSection
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMono
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoDisplay
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoInfo
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoWebInfo
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposePage
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposePersonPosition
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.loadAllData
import top.xihale.bangumi.mini.shared.data.model.response.bgm.normalizedRepliesAsync
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.data.parser.bgm.MonoParser
import top.xihale.bangumi.mini.shared.data.repository.MonoRepository
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController
import top.xihale.bangumi.mini.shared.data.repository.datasource.createMemoryOffsetLimitPagingController
import top.xihale.bangumi.mini.shared.data.repository.datasource.store.PagingCacheAdapter
import top.xihale.bangumi.mini.shared.data.repository.datasource.store.createMultiLevelPagingCacheAdapter

/**
 * [MonoRepositoryImpl]
 *
 * @since 2025/5/18
 */
class MonoRepositoryImpl(
    private val client: ApiClient,
    private val pagingConfig: PagingConfig,
    private val monoParser: MonoParser,
    private val userManager: UserManager,
    private val multiLevelCache: MultiLevelCache,
    private val characterCastsPageFetcher: (suspend (
        characterId: Long,
        offset: Int,
        limit: Int,
    ) -> ComposePage<ComposeMonoInfo>)? = null,
) : MonoRepository {

    private val singleFlight = SingleFlight()

    private fun createMyMonoCacheAdapter(param: ListMonoParam): PagingCacheAdapter<ComposeMonoDisplay>? {
        val username = param.collection.username
        val isMyCollection = param.type == ListMonoType.USER_COLLECTION &&
            userManager.isLogin &&
            username.isNotBlank() &&
            userManager.userInfo.username == username
        if (!isMyCollection) return null

        return createMultiLevelPagingCacheAdapter(
            multiLevelCache = multiLevelCache,
            cacheKey = CacheKey.build(CacheNamespace.MONO, "my_collection", param.uniqueKey),
            options = CacheOptions(
                namespace = CacheNamespace.MONO,
                scope = CacheScope.USER,
                tags = setOf("my_mono_collection", "collection:mono:$username"),
            ),
            isOffsetBased = true,
        )
    }

    override fun fetchMonoListPager(param: ListMonoParam): MemoryPagingController<ComposeMonoDisplay, String> {
        return createMemoryOffsetLimitPagingController(
            pagingConfig = pagingConfig,
            idSelector = { it.key },
            cacheAdapter = createMyMonoCacheAdapter(param),
            onLoadData = {
                fetchMonoListByType(param, it, pagingConfig.pageSize).getOrThrow()
            }
        )
    }

    override suspend fun fetchPersonWorkPosition(monoId: Long): Result<List<ComposePersonPosition>> = client.requestWebApi {
        with(monoParser) {
            fetchPersonWorkPosition(monoId)
                .fetchPersonWorkPositionConverted()
        }
    }

    override fun fetchPersonCastPager(param: ListPersonCastParam): MemoryPagingController<ComposeMonoInfo, Long> {
        return createMemoryOffsetLimitPagingController(
            pagingConfig = pagingConfig,
            idSelector = { it.mono.id },
            onLoadData = {
                client.nextPersonApi.getPersonCasts(
                    personID = param.personId,
                    subjectType = param.subjectType.takeIf { type -> type != SubjectType.UNKNOWN },
                    type = param.voiceType.takeIf { type -> type != MonoCastType.UNKNOWN },
                    offset = it,
                    limit = pagingConfig.pageSize
                ).result
            }
        )
    }

    override suspend fun fetchPersonWorks(
        monoId: Long,
        limit: Int,
    ): Result<List<ComposeSubjectRelation>> = client.requestNextPersonApi {
        getPersonWorks(monoId, limit = limit).result
    }

    override suspend fun fetchCharacterCasts(monoId: Long): Result<List<ComposeMonoInfo>> =
        singleFlight.execute("character_casts:$monoId") {
            runResult {
                loadAllData(100) { offset, limit ->
                    fetchCharacterCastsPage(
                        characterId = monoId,
                        offset = offset,
                        limit = limit,
                    )
                }
            }.onFailure { debugLog { it } }
        }

    private suspend fun fetchCharacterCastsPage(
        characterId: Long,
        offset: Int,
        limit: Int,
    ): ComposePage<ComposeMonoInfo> {
        characterCastsPageFetcher?.let { fetcher ->
            return fetcher(characterId, offset, limit)
        }
        return client.nextCharacterApi.getCharacterCasts(
            characterID = characterId,
            offset = offset,
            limit = limit,
        )
    }

    override suspend fun fetchPersonCast(
        monoId: Long,
        limit: Int,
    ): Result<List<ComposeMonoInfo>> = client.requestNextPersonApi {
        getPersonCasts(personID = monoId, limit = limit).result
    }


    override suspend fun fetchMonoListByType(
        param: ListMonoParam,
        offset: Int,
        limit: Int,
    ): Result<List<ComposeMonoDisplay>> {
        return when (param.type) {
            ListMonoType.SUBJECT_CHARACTER -> client.requestNextSubjectApi {
                getSubjectCharacters(
                    subjectID = param.subject.subjectId,
                    type = param.subject.monoVoiceType,
                    limit = limit,
                    offset = offset
                ).result
                    .asSequence()
                    .sortedByDescending { it.mono.comment }
                    .sortedByDescending { it.order }
                    .map { ComposeMonoDisplay(type = MonoType.CHARACTER, info = it) }
                    .toList()
            }

            ListMonoType.SUBJECT_PERSON -> client.requestNextSubjectApi {
                getSubjectStaffPersons(
                    subjectID = param.subject.subjectId,
                    position = param.subject.personPosition,
                    limit = limit,
                    offset = offset
                ).result
                    .asSequence()
                    .sortedByDescending { it.mono.comment }
                    .sortedByDescending { it.order }
                    .map { ComposeMonoDisplay(type = MonoType.PERSON, info = it) }
                    .toList()
            }

            // 人物浏览
            ListMonoType.BROWSER -> client.requestNextHomeApi {
                if (param.browser.monoType == MonoType.CHARACTER) {
                    getMonoCharacters(
                        page = offset.toApiPage(limit),
                        type = param.browser.mutexParam.type,
                        bloodtype = param.browser.mutexParam.bloodType,
                        gender = param.browser.mutexParam.gender,
                        month = param.browser.mutexParam.month,
                        day = param.browser.mutexParam.day,
                        sort = param.browser.orderBy
                    )
                } else {
                    getMonoPersons(
                        page = offset.toApiPage(limit),
                        type = param.browser.mutexParam.type,
                        bloodtype = param.browser.mutexParam.bloodType,
                        gender = param.browser.mutexParam.gender,
                        month = param.browser.mutexParam.month,
                        day = param.browser.mutexParam.day,
                        sort = param.browser.orderBy
                    )
                }
            }
            // 用户人物收藏
            ListMonoType.USER_COLLECTION -> client.requestNextUserApi {
                if (param.collection.monoType == MonoType.CHARACTER) {
                    getUserCharacterCollections(
                        username = param.collection.username,
                        offset = offset,
                        limit = limit
                    ).result.map {
                        ComposeMonoDisplay(
                            type = MonoType.CHARACTER,
                            info = ComposeMonoInfo(mono = it)
                        )
                    }
                } else {
                    getUserPersonCollections(
                        username = param.collection.username,
                        offset = offset,
                        limit = limit
                    ).result.map {
                        ComposeMonoDisplay(
                            type = MonoType.PERSON,
                            info = ComposeMonoInfo(mono = it)
                        )
                    }
                }
            }

            ListMonoType.SEARCH_CHARACTER -> client.requestNextSearchApi {
                searchCharacters(
                    searchCharacter = SearchCharacterParam(
                        keyword = param.search.keyword,
                        filter = SearchCharacterFilter(nsfw = param.search.filter.nsfw),
                    ),
                    offset = offset,
                    limit = limit
                ).result.map { ComposeMonoDisplay(type = MonoType.CHARACTER, info = ComposeMonoInfo(mono = it)) }
                    .toList()
            }

            ListMonoType.SEARCH_PERSON -> client.requestNextSearchApi {
                searchPersons(
                    searchPerson = SearchPersonParam(
                        keyword = param.search.keyword,
                        filter = SearchPersonFilter(career = param.search.filter.career),
                    ),
                    offset = offset,
                    limit = limit
                ).result.map { ComposeMonoDisplay(type = MonoType.PERSON, info = ComposeMonoInfo(mono = it)) }
                    .toList()
            }

            else -> error("不支持的类型: ${param.type}")
        }
    }

    override suspend fun fetchMonoDetail(monoId: Long, type: Int): Result<ComposeMono> =
        singleFlight.execute("mono_detail:$type:$monoId") {
            if (type == MonoType.CHARACTER) {
                client.requestNextCharacterApi { getCharacter(monoId).normalized() }
            } else {
                client.requestNextPersonApi { getPerson(monoId).normalized() }
            }
        }

    override suspend fun fetchMonoDetailByWeb(monoId: Long, type: Int): Result<ComposeMonoWebInfo> =
        singleFlight.execute("mono_web:$type:$monoId") {
            client.requestWebApi {
                with(monoParser) {
                    if (type == MonoType.CHARACTER) {
                        fetchCharacterDetail(monoId)
                            .fetchMonoDetailConverted()
                    } else {
                        fetchPersonDetail(monoId)
                            .fetchMonoDetailConverted()
                    }
                }
            }
        }

    override suspend fun fetchMonoComments(monoId: Long, @MonoType type: Int): Result<List<ComposeReply>> =
        if (type == MonoType.CHARACTER) {
            client.requestNextCharacterApi { getCharacterComments(monoId).normalizedRepliesAsync() }
        } else {
            client.requestNextPersonApi { getPersonComments(monoId).normalizedRepliesAsync() }
        }

    override suspend fun fetchMonoHomepage(): Result<List<ComposeSection<ComposeMonoDisplay>>> = client.requestNextHomeApi {
        getMonoHome()
    }

    override suspend fun submitMonoComment(
        type: Int,
        monoId: Long,
        content: String,
        turnstile: String,
        replyTo: Long?,
    ): Result<ComposeId> = if (type == MonoType.CHARACTER) {
        client.requestNextCharacterApi {
            createCharacterComment(
                characterID = monoId,
                param = CreateCommentParam(
                    content = content,
                    turnstileToken = turnstile,
                    replyTo = replyTo ?: 0
                )
            )
        }
    } else {
        client.requestNextPersonApi {
            createPersonComment(
                personID = monoId,
                param = CreateCommentParam(
                    content = content,
                    turnstileToken = turnstile,
                    replyTo = replyTo ?: 0
                )
            )
        }
    }


    /*
        override suspend fun fetchMonoListByType(
            param: ListMonoParam,
            page: Int,
            pageSize: Int,
        ): Result<List<ComposeMonoDisplay>> = client.requestWebApi {
            when (param.type) {

                else -> error("不支持的类型: ${param.type}")
            }
        }*/
}
