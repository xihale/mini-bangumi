package top.xihale.bangumi.mini.features.community.blog.business

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.persistentListOf
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.constant.WebConstant
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeBlogEntry
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject

/**
 * 日志详情页不可变 UI 状态。
 *
 * @param blogId 日志 ID。
 * @param blog 当前日志主体信息，正文已完成 BBCode 到 HTML 的标准化转换。
 * @param replies 日志评论树列表，已过滤删除节点。
 * @param relatedSubjects 日志关联条目列表。
 * @param currentUsername 当前登录用户的用户名，用于判断是否显示删除回复入口。
 */
@Immutable
data class BlogDetailState(
    val blogId: Long = 0L,
    val blog: ComposeBlogEntry = ComposeBlogEntry.Empty,
    val replies: SerializeList<ComposeReply> = persistentListOf(),
    val relatedSubjects: SerializeList<ComposeSubject> = persistentListOf(),
    val currentUsername: String = "",
) {
    /**
     * 当前生效的日志 ID，优先使用已加载日志的 [ComposeBlogEntry.id]，否则回退至路由参数 [blogId]。
     */
    internal val activeBlogId: Long
        get() = when {
            blog.id > 0L -> blog.id
            blogId > 0L -> blogId
            else -> 0L
        }

    /**
     * 日志详情页在 Bangumi 网页端的分享与浏览地址；若暂无有效日志 ID 则回退至网页根地址。
     */
    val shareUrl: String
        get() = if (activeBlogId > 0L) {
            "${WebConstant.URL_BASE_WEB}blog/$activeBlogId"
        } else {
            WebConstant.URL_BASE_WEB
        }
}
