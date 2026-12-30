package top.xihale.bangumi.mini

import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.net.URI
import java.net.URISyntaxException

private val DEEP_LINK_SCHEMES = setOf("http", "https")
private val DEEP_LINK_HOSTS = setOf("bgm.tv", "bangumi.tv", "chii.in")

/**
 * 从 Android [Intent] 中提取合法的 Bangumi 深度链接。
 *
 * 仅接受 `ACTION_VIEW` 且 scheme 为 `http`/`https`、host 属于 `bgm.tv`/`bangumi.tv`/`chii.in` 的链接，
 * 并主动忽略带有 [Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY] 的最近任务恢复意图。
 *
 * @param intent 启动或热唤起 Activity 时收到的意图对象。
 * @return 合法的深度链接字符串；不符合条件或格式非法时返回 `null`。
 */
internal fun extractDeepLinkUrl(intent: Intent?): String? {
    if (intent == null) return null
    return extractDeepLinkUrl(
        action = intent.action,
        flags = intent.flags,
        dataString = intent.dataString,
    )
}

/**
 * 根据意图动作、标志位和原始数据字符串校验并提取合法的 Bangumi 深度链接。
 *
 * @param action 意图动作（需为 [Intent.ACTION_VIEW]）。
 * @param flags 意图标志位，用于过滤从最近任务恢复的历史意图。
 * @param dataString 意图携带的原始 URI 字符串。
 * @return 合法且规范去除首尾空白的链接字符串；不符合条件时返回 `null`。
 */
internal fun extractDeepLinkUrl(
    action: String?,
    flags: Int,
    dataString: String?,
): String? {
    if (action != Intent.ACTION_VIEW) return null
    if ((flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0) return null

    val trimmed = dataString?.trim().orEmpty()
    if (trimmed.isEmpty()) return null

    val uri = try {
        URI(trimmed)
    } catch (_: URISyntaxException) {
        return null
    }

    val scheme = uri.scheme?.lowercase() ?: return null
    if (scheme !in DEEP_LINK_SCHEMES) return null
    if (uri.userInfo != null) return null

    val host = uri.host?.lowercase() ?: return null
    if (host !in DEEP_LINK_HOSTS) return null

    return trimmed
}

/**
 * 维护待分发的深度链接状态，并为每次入队分配单调递增的事件编号。
 */
internal class PendingDeepLinkHolder {
    private var nextEventId: Long = 0L

    /**
     * 当前尚未被消费的深度链接事件。
     */
    var pending: PendingDeepLink? by mutableStateOf(null)
        private set

    /**
     * 将外部深度链接写入待处理状态。
     *
     * @param url 经校验的 Bangumi 深度链接；为空或空白时忽略。
     * @return 新生成的 [PendingDeepLink]，若链接无效则返回 `null`。
     */
    fun enqueue(url: String?): PendingDeepLink? {
        val normalized = url?.trim().takeIf { !it.isNullOrEmpty() } ?: return null
        val event = PendingDeepLink(
            id = ++nextEventId,
            url = normalized,
        )
        pending = event
        return event
    }

    /**
     * 消费指定编号的深度链接事件。
     *
     * 仅当当前待处理事件的编号与 [eventId] 一致时清空，避免旧事件回调误清更新后的深度链接。
     *
     * @param eventId 已完成分发的事件编号。
     */
    fun consume(eventId: Long) {
        if (pending?.id == eventId) {
            pending = null
        }
    }
}
