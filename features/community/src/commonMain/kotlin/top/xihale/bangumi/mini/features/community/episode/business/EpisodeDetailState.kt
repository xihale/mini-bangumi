package top.xihale.bangumi.mini.features.community.episode.business

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.persistentListOf
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.constant.WebConstant
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply

/**
 * 剧集讨论详情页的不可变 UI 状态。
 *
 * @param episodeId 剧集 ID。
 * @param episode 剧集详情数据。
 * @param comments 剧集评论树列表。
 * @param currentUsername 当前登录用户名，用于判断评论删除权限。
 */
@Immutable
data class EpisodeDetailState(
    val episodeId: Long = 0L,
    val episode: ComposeEpisode = ComposeEpisode.Empty,
    val comments: SerializeList<ComposeReply> = persistentListOf(),
    val currentUsername: String = "",
) {
    /**
     * 剧集讨论页在 Bangumi 网页端的分享与浏览地址。
     */
    val shareUrl: String
        get() = "${WebConstant.URL_BASE_WEB}ep/$episodeId"
}
