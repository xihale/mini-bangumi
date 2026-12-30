package top.xihale.bangumi.mini.shared.data.repository.impl

import top.xihale.bangumi.mini.shared.core.types.CollectionEpisodeType
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.EpisodeType
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.data.api.client.ApiClient
import top.xihale.bangumi.mini.shared.data.manager.app.PreferenceStore
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectProgressParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.UpdateEpisodeProgress
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposePage
import top.xihale.bangumi.mini.shared.data.model.response.bgm.loadAllData
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.repository.CollectionRepository
import top.xihale.bangumi.mini.shared.data.repository.SubjectRepository
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import top.xihale.bangumi.mini.shared.data.cache.SingleFlight

class CollectionRepositoryImpl(
    private val client: ApiClient,
    private val subjectRepository: SubjectRepository,
    private val preferenceStore: PreferenceStore,
    private val doingGameCollectionPageFetcher: (suspend (
        offset: Int,
        limit: Int,
    ) -> Result<ComposePage<ComposeSubject>>)? = null,
) : CollectionRepository {

    private val episodeSingleFlight = SingleFlight()

    override suspend fun fetchMyDoingGameCollections(
        pageSize: Int,
        maxItems: Int,
    ): Result<List<ComposeSubject>> {
        val safePageSize = pageSize.coerceIn(1, MAX_COLLECTION_PAGE_LIMIT)
        val safeMaxItems = maxItems.coerceAtLeast(1)
        val fetched = try {
            loadAllData(
                limit = safePageSize,
                maxConcurrency = MAX_CONCURRENT_GAME_COLLECTION_PAGE_FETCH,
                maxItems = safeMaxItems,
            ) { offset, limit ->
                val pageResult = doingGameCollectionPageFetcher?.invoke(offset, limit)
                    ?: fetchMyCollectionSubject(
                        subjectType = SubjectType.GAME,
                        type = CollectionType.DOING,
                        offset = offset,
                        limit = limit,
                        fetchEpisode = false,
                    )
                pageResult.getOrThrow()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            return Result.failure(e)
        }

        val collected = ArrayList<ComposeSubject>(minOf(fetched.size, safeMaxItems))
        val seenIds = HashSet<Long>(minOf(fetched.size, safeMaxItems))
        for (subject in fetched) {
            if (subject.id <= 0L || seenIds.add(subject.id)) {
                collected.add(subject)
                if (collected.size >= safeMaxItems) break
            }
        }
        return Result.success(collected)
    }

    override suspend fun submitBookmarkOrCancelMono(
        monoId: Long,
        @MonoType type: Int,
        bookmarked: Boolean,
    ): Result<Boolean> = client.requestNextCollectionApi {
        if (type == MonoType.PERSON) {
            if (bookmarked) addPersonCollection(monoId)
            // TODO 删除人物收藏 API 不可用，WEB 请求代替
            else client.bgmWebApiNoRedirect.submitCollectionPersonRemove(monoId, preferenceStore.userInfo.formHash)
        } else {
            if (bookmarked) addCharacterCollection(monoId)
            // TODO 删除角色收藏 API 不可用，WEB 请求代替
            else client.bgmWebApiNoRedirect.submitCollectionCharacterRemove(monoId, preferenceStore.userInfo.formHash)
        }
        bookmarked
    }

    override suspend fun submitUpdateUserEpisode(
        subjectId: Long,
        episodes: List<ComposeEpisode>,
        @CollectionEpisodeType type: Int,
    ): Result<Unit> {
        return client.requestNextCollectionApi {
            if (episodes.size > 1) {
                updateEpisodeProgress(episodes.last().id, UpdateEpisodeProgress(batch = true))
            } else {
                updateEpisodeProgress(episodes.first().id, UpdateEpisodeProgress(type = type))
            }
        }
    }

    override suspend fun submitUpdateSubjectCollection(
        subjectId: Long,
        update: CollectionSubjectParam,
    ): Result<Unit> = client.requestNextCollectionApi<Unit> {
        updateSubjectCollection(subjectId, param = update)
    }.onSuccess {
        subjectRepository.invalidateMySubjectTags(subjectId)
    }

    override suspend fun submitUpdateSubjectProgress(
        subjectId: Long,
        update: CollectionSubjectProgressParam
    ): Result<Unit> = client.requestNextCollectionApi {
        updateSubjectProgress(subjectId, param = update)
    }

    override suspend fun submitRemoveSubjectCollection(subjectId: Long): Result<Unit> = client.requestWebApi<Unit>(disableRedirect = true) {
        // TODO API有问题，暂时用WEB代替
        submitCollectionSubjectRemove(subjectId, formHash = preferenceStore.userInfo.formHash)
    }.onSuccess {
        val username = preferenceStore.userInfo.username
        if (username.isNotBlank()) {
            subjectRepository.removeItemFromCollectionSnapshots(username = username, subjectId = subjectId)
        }
    }

    suspend fun fetchMyCollectionSubject(
        @SubjectType subjectType: Int,
        @CollectionType type: Int,
        offset: Int,
        limit: Int,
        fetchEpisode: Boolean,
    ): Result<ComposePage<ComposeSubject>> = client.requestNextCollectionApi {
        val page = getMySubjectCollections(
            subjectType = subjectType.takeIf { value -> value != SubjectType.UNKNOWN },
            type = type.takeIf { value -> value != CollectionType.UNKNOWN },
            offset = offset,
            limit = limit,
        )
        if (!fetchEpisode) return@requestNextCollectionApi page
        if (subjectType != SubjectType.ANIME && subjectType != SubjectType.REAL) return@requestNextCollectionApi page

        // 动画和三次元，请求章节数据；使用背景通道 + 信号量限流 + SingleFlight 去重，避免占满关键 API 通道
        val semaphore = Semaphore(MAX_CONCURRENT_EPISODE_PREFETCH)
        val results = coroutineScope {
            val tasks = page.result
                .map { subject ->
                    async {
                        val epOffset = subject.interest.epStatus.let { ep ->
                            // 这里进度列表填充的格子，总共不超过24是直接拿全部，否则以当前进度往前偏移3格
                            if (subject.eps in 1..24) 0 else (ep - 3).coerceAtLeast(0)
                        }
                        semaphore.withPermit {
                            val episodes = episodeSingleFlight.execute("episode_prefetch:${subject.id}:$epOffset") {
                                client.requestNextBackgroundSubjectApi {
                                    getSubjectEpisodes(
                                        subjectID = subject.id,
                                        type = EpisodeType.TYPE_MAIN,
                                        offset = epOffset,
                                        limit = EPISODE_PREFETCH_LIMIT,
                                    ).result
                                }.getOrNull().orEmpty()
                            }
                            subject.id to episodes
                        }
                    }
                }
                .toTypedArray()
            awaitAll(*tasks).associate { it }
        }
        page.copy(
            result = page.result.map { collection ->
                collection.copy(episodes = results[collection.id].orEmpty().toImmutableList())
            }
        )
    }

    private companion object {
        const val MAX_CONCURRENT_EPISODE_PREFETCH = 3
        const val MAX_CONCURRENT_GAME_COLLECTION_PAGE_FETCH = 3
        const val EPISODE_PREFETCH_LIMIT = 40
        const val MAX_COLLECTION_PAGE_LIMIT = 100
    }
}
