package top.xihale.bangumi.mini.shared.test.fixtures

import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.data.model.request.list.topic.ListTopicParam
import top.xihale.bangumi.mini.shared.data.model.response.base.ComposeId
import top.xihale.bangumi.mini.shared.data.model.response.bgm.topic.ComposeTopicDetail
import top.xihale.bangumi.mini.shared.data.repository.TopicRepository
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController

/**
 * [TopicRepository] 开放桩基类，所有未覆写方法均抛出 `error("Unused")`。
 */
open class StubTopicRepository : TopicRepository {
    override fun fetchTopicPager(param: ListTopicParam): MemoryPagingController<ComposeTopicDetail, Long> =
        error("Unused")

    override suspend fun fetchTopicDetail(topicId: Long, @TopicType type: String): Result<ComposeTopicDetail> =
        error("Unused")

    override suspend fun deleteComment(@TopicType type: String, commentId: Long): Result<Unit> = error("Unused")

    override suspend fun submitGroupReaction(commentId: Long, value: String?): Result<Unit> = error("Unused")

    override suspend fun submitSubjectReaction(commentId: Long, value: String?): Result<Unit> = error("Unused")

    override suspend fun submitSubjectCommentReaction(commentId: Long, value: String?): Result<Unit> = error("Unused")

    override suspend fun submitGroupComment(
        topicId: Long,
        content: String,
        turnstile: String,
        replyTo: Long?,
    ): Result<ComposeId> = error("Unused")

    override suspend fun submitSubjectComment(
        topicId: Long,
        content: String,
        turnstile: String,
        replyTo: Long?,
    ): Result<ComposeId> = error("Unused")

    override suspend fun submitSubjectEpisodeComment(
        episodeId: Long,
        content: String,
        turnstile: String,
        replyTo: Long?,
    ): Result<ComposeId> = error("Unused")

    override suspend fun submitCreateSubjectTopic(
        subjectId: Int,
        title: String,
        content: String,
        turnstile: String,
    ): Result<ComposeId> = error("Unused")
}
