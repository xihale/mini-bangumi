package top.xihale.bangumi.mini.features.community.topic.business

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.persistentListOf
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.constant.WebConstant
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.topic.ComposeTopicDetail

/**
 * 小组或条目话题详情页的不可变 UI 状态。
 *
 * @param topicId 话题 ID。
 * @param topicType 话题类型，取值为 [TopicType.TYPE_GROUP] 或 [TopicType.TYPE_SUBJECT]。
 * @param topic 话题详情主体数据。
 * @param originalPost 话题主楼内容（对应服务端 `replies` 首项）。
 * @param comments 话题回复评论树（不含主楼）。
 * @param currentUsername 当前登录用户名，用于判断评论删除权限。
 */
@Immutable
data class TopicDetailState(
    val topicId: Long = 0L,
    @field:TopicType val topicType: String = TopicType.TYPE_UNKNOWN,
    val topic: ComposeTopicDetail = ComposeTopicDetail.Empty,
    val originalPost: ComposeReply? = null,
    val comments: SerializeList<ComposeReply> = persistentListOf(),
    val currentUsername: String = "",
) {
    /**
     * 根据 [topicType] 与 [topicId] 计算 Bangumi 网页端分享与浏览地址，
     * 避免使用 [ComposeTopicDetail.shareUrl] 返回的根域名占位值。
     */
    val shareUrl: String
        get() = when (topicType) {
            TopicType.TYPE_GROUP -> "${WebConstant.URL_BASE_WEB}group/topic/$topicId"
            TopicType.TYPE_SUBJECT -> "${WebConstant.URL_BASE_WEB}subject/topic/$topicId"
            else -> WebConstant.URL_BASE_WEB
        }
}
