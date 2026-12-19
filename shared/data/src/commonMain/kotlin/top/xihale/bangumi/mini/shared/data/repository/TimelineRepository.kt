package top.xihale.bangumi.mini.shared.data.repository

import top.xihale.bangumi.mini.shared.core.types.TimelineCat
import top.xihale.bangumi.mini.shared.core.types.TimelineTarget
import top.xihale.bangumi.mini.shared.data.model.response.base.ComposeId
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.timeline.ComposeTimeline
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController

interface TimelineRepository {
    fun fetchTimelineDisplayPager(
        @TimelineTarget target: String,
        @TimelineCat type: Int,
        username: String
    ): MemoryPagingController<ComposeTimeline, Long>

    suspend fun fetchTimelineReplies(timelineId: Long): Result<List<ComposeReply>>

    suspend fun submitCreateTimeline(content: String, turnstileToken: String): Result<ComposeId>

    suspend fun submitTimelineReply(
        timelineId: Long,
        content: String,
        turnstile: String,
        replyTo: Long?,
    ): Result<ComposeId>

    suspend fun submitTimelineReaction(timelineId: Long, value: String?): Result<Unit>

    suspend fun submitDeleteTimeline(timelineId: Long): Result<Unit>
}
