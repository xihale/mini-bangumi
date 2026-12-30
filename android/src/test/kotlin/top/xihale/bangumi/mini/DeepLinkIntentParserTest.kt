package top.xihale.bangumi.mini

import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 验证 Android 深度链接意图过滤与待分发状态持有器的核心边界逻辑。
 */
class DeepLinkIntentParserTest {

    @Test
    fun extractDeepLinkUrlAcceptsValidBangumiHostsAcrossHttpAndHttps() {
        val validUrls = listOf(
            "https://bgm.tv/subject/12345",
            "http://bgm.tv/subject/12345",
            "https://bangumi.tv/user/sai?from=share#top",
            "http://bangumi.tv/group/boring",
            "https://chii.in/character/678",
            "http://chii.in/",
            "HTTPS://BGM.TV/ep/300",
            "  https://bgm.tv/blog/400  ",
        )

        validUrls.forEach { raw ->
            assertEquals(
                "应接受合法 Bangumi 链接: $raw",
                raw.trim(),
                extractDeepLinkUrl(
                    action = Intent.ACTION_VIEW,
                    flags = 0,
                    dataString = raw,
                ),
            )
        }
    }

    @Test
    fun extractDeepLinkUrlRejectsNonBangumiHostsAndUnsupportedSchemes() {
        val rejectedUrls = listOf(
            "https://example.com/subject/12345",
            "https://bgm.tv.evil.com/subject/12345",
            "https://sub.bgm.tv/subject/12345",
            "https://evil.com@bgm.tv/subject/12345",
            "ftp://bgm.tv/subject/12345",
            "javascript:alert(1)",
            "bangumi://subject/12345",
            "mailto:test@bgm.tv",
        )

        rejectedUrls.forEach { raw ->
            assertNull(
                "应忽略非 Bangumi 域名或非 http/https 协议链接: $raw",
                extractDeepLinkUrl(
                    action = Intent.ACTION_VIEW,
                    flags = 0,
                    dataString = raw,
                ),
            )
        }
    }

    @Test
    fun extractDeepLinkUrlRejectsNonViewIntents() {
        val actions = listOf(
            null,
            "",
            Intent.ACTION_MAIN,
            Intent.ACTION_SEND,
        )

        actions.forEach { action ->
            assertNull(
                "应忽略非 ACTION_VIEW 的意图动作: $action",
                extractDeepLinkUrl(
                    action = action,
                    flags = 0,
                    dataString = "https://bgm.tv/subject/12345",
                ),
            )
        }
    }

    @Test
    fun extractDeepLinkUrlRejectsMalformedOrEmptyUris() {
        val malformedUris = listOf(
            null,
            "",
            "   ",
            "http://",
            "https://",
            "https:///subject/12345",
            "https://[::1",
            "https://bgm.tv:notaport/subject/12345",
            "https://bgm.tv/subject/12 345",
            "not a uri",
        )

        malformedUris.forEach { raw ->
            assertNull(
                "应忽略空值或畸形 URI: $raw",
                extractDeepLinkUrl(
                    action = Intent.ACTION_VIEW,
                    flags = 0,
                    dataString = raw,
                ),
            )
        }
    }

    @Test
    fun extractDeepLinkUrlIgnoresIntentsLaunchedFromHistory() {
        val historyOnly = Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY
        val combinedFlags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY

        assertNull(
            extractDeepLinkUrl(
                action = Intent.ACTION_VIEW,
                flags = historyOnly,
                dataString = "https://bgm.tv/subject/12345",
            ),
        )
        assertNull(
            extractDeepLinkUrl(
                action = Intent.ACTION_VIEW,
                flags = combinedFlags,
                dataString = "https://bgm.tv/subject/12345",
            ),
        )
    }

    @Test
    fun pendingDeepLinkHolderAssignsMonotonicIdsForRepeatedUrlsAndProtectsNewerEvents() {
        val holder = PendingDeepLinkHolder()
        assertNull(holder.pending)

        assertNull(holder.enqueue(null))
        assertNull(holder.enqueue("   "))
        assertNull(holder.pending)

        val first = holder.enqueue("https://bgm.tv/subject/12345")
        assertNotNull(first)
        assertEquals(first, holder.pending)

        holder.consume(first!!.id)
        assertNull(holder.pending)

        val second = holder.enqueue("https://bgm.tv/subject/12345")
        assertNotNull(second)
        assertEquals(first.url, second!!.url)
        assertTrue(
            "重复打开相同 URL 时应生成严格递增的事件 ID",
            second.id > first.id,
        )

        val third = holder.enqueue("https://chii.in/character/678")
        assertNotNull(third)
        assertTrue(third!!.id > second.id)

        // 消费过期事件 ID 不应清空更新后的待处理链接
        holder.consume(second.id)
        assertEquals(third, holder.pending)

        holder.consume(third.id)
        assertNull(holder.pending)
    }
}
