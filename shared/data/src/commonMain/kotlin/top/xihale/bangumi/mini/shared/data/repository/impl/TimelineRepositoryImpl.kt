package top.xihale.bangumi.mini.shared.data.repository.impl

import androidx.paging.PagingConfig
import top.xihale.bangumi.mini.shared.core.types.TimelineCat
import top.xihale.bangumi.mini.shared.core.types.TimelineTarget
import top.xihale.bangumi.mini.shared.data.api.client.ApiClient
import top.xihale.bangumi.mini.shared.data.manager.app.PreferenceStore
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CreateCommentParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CreateTimelineSayRequest
import top.xihale.bangumi.mini.shared.data.model.request.bgm.LikeCommentParam
import top.xihale.bangumi.mini.shared.data.model.response.base.ComposeId
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.normalizedRepliesAsync
import top.xihale.bangumi.mini.shared.data.model.response.bgm.timeline.ComposeTimeline
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.repository.TimelineRepository
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController
import top.xihale.bangumi.mini.shared.data.repository.datasource.createMemoryPageLimitPagingController
import top.xihale.bangumi.mini.shared.data.repository.datasource.createMemoryStepUniquePagingController
import top.xihale.bangumi.mini.shared.data.repository.datasource.createPagingConfig
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class TimelineRepositoryImpl(
    private val client: ApiClient,
    private val pagingConfig: PagingConfig,
    private val preferenceStore: PreferenceStore,
) : TimelineRepository {

    private val userCacheMutex = Mutex()
    private val userCache = LinkedHashMap<String, ComposeUser>()

    override fun fetchTimelineDisplayPager(
        @TimelineTarget target: String,
        @TimelineCat type: Int,
        username: String
    ): MemoryPagingController<ComposeTimeline, Long> {
        // 官方 API 暂不支持分类，这里用 Web 代替
        val timelineCat = type.takeIf { cat -> cat != TimelineCat.UNKNOWN }
        if (timelineCat != null) {
            return createMemoryPageLimitPagingController(
                pagingConfig = createPagingConfig(20),
                idSelector = { it.id },
                onLoadData = {
                    client.requestNextTimelineApi {
                        getTimelineWebApi(
                            mode = target,
                            username = username.takeIf { text -> text.isNotBlank() },
                            type = when (timelineCat) {
                                TimelineCat.DAILY -> "say"
                                TimelineCat.WIKI -> "wiki"
                                TimelineCat.SUBJECT -> "subject"
                                TimelineCat.PROGRESS -> "progress"
                                TimelineCat.STATUS -> "say"
                                TimelineCat.BLOG -> "blog"
                                TimelineCat.INDEX -> "index"
                                TimelineCat.MONO -> "mono"
                                TimelineCat.WINDOW -> "doujin"
                                else -> null
                            },
                            page = it
                        ).map { timeline -> timeline.normalized() }
                    }.getOrThrow()
                }
            )
        }
        return createMemoryStepUniquePagingController(
            pagingConfig = pagingConfig,
            idSelector = { it.id },
            onLoadData = {
                val displays = if (target == TimelineTarget.USER) {
                    client.requestNextUserApi {
                        val cachedUser = userCacheMutex.withLock { userCache[username] }
                        val user = cachedUser ?: getUser(username).also { loaded ->
                            userCacheMutex.withLock {
                                if (userCache.size >= MAX_USER_CACHE_ENTRIES && username !in userCache) {
                                    val oldestKey = userCache.keys.firstOrNull()
                                    if (oldestKey != null) userCache.remove(oldestKey)
                                }
                                userCache[username] = loaded
                            }
                        }

                        getUserTimeline(
                            username = username,
                            limit = pagingConfig.pageSize,
                            until = it?.toLong()
                        ).map { timeline -> timeline.copy(user = user).normalized() }
                    }.getOrThrow()
                } else {
                    client.requestNextTimelineApi {
                        getTimeline(
                            mode = target,
                            limit = pagingConfig.pageSize,
                            until = it?.toLong()
                        ).map { timeline -> timeline.normalized() }
                    }.getOrThrow()
                }
                displays to displays.lastOrNull()?.id?.toInt()
            }
        )
    }

    override suspend fun fetchTimelineReplies(timelineId: Long): Result<List<ComposeReply>> = client.requestNextTimelineApi {
        getTimelineReplies(timelineId).normalizedRepliesAsync()
    }

    override suspend fun submitCreateTimeline(
        content: String,
        turnstileToken: String
    ): Result<ComposeId> = client.requestNextTimelineApi {
        createTimelineSay(
            CreateTimelineSayRequest(
                content = content,
                turnstileToken = turnstileToken
            )
        )
    }

    override suspend fun submitTimelineReply(
        timelineId: Long,
        content: String,
        turnstile: String,
        replyTo: Long?,
    ): Result<ComposeId> = client.requestNextTimelineApi {
        createTimelineReply(
            timelineID = timelineId,
            param = CreateCommentParam(
                content = content,
                turnstileToken = turnstile,
                replyTo = replyTo ?: 0,
            ),
        )
    }

    override suspend fun submitTimelineReaction(timelineId: Long, value: String?): Result<Unit> = client.requestNextTimelineApi {
        if (value.isNullOrBlank()) {
            unlikeTimeline(timelineID = timelineId)
        } else {
            likeTimeline(timelineId, LikeCommentParam(value.toInt()))
        }
    }

    override suspend fun submitDeleteTimeline(timelineId: Long): Result<Unit> {
        return client.requestWebApi {
            submitDeleteTimeline(timelineId, gh = preferenceStore.userInfo.formHash).let { }
        }

//        Json Api 会报错500，暂时用 WebApi 代替
//        return client.requestNextTimelineApi {
//            deleteTimeline(timelineId)
//        }
    }

    private companion object {
        const val MAX_USER_CACHE_ENTRIES = 200
    }
}
