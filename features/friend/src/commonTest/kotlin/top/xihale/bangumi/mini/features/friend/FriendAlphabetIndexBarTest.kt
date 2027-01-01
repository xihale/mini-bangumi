package top.xihale.bangumi.mini.features.friend

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * [FriendAlphabetIndexBar] 字母索引解析与拖拽去重单元测试。
 */
class FriendAlphabetIndexBarTest {

    @Test
    fun resolveAlphabetIndexKeyGuardsEmptyKeysAndNonPositiveHeight() {
        assertNull(resolveAlphabetIndexKey(emptyList(), containerHeightPx = 100, offsetY = 50f))
        assertNull(resolveAlphabetIndexKey(listOf("A", "B", "C"), containerHeightPx = 0, offsetY = 10f))
        assertNull(resolveAlphabetIndexKey(listOf("A", "B", "C"), containerHeightPx = -20, offsetY = 10f))
    }

    @Test
    fun resolveAlphabetIndexKeyClampsOutOfBoundsOffsets() {
        val keys = listOf("A", "B", "C", "D")
        assertEquals("A", resolveAlphabetIndexKey(keys, containerHeightPx = 400, offsetY = -50f))
        assertEquals("A", resolveAlphabetIndexKey(keys, containerHeightPx = 400, offsetY = 0f))
        assertEquals("B", resolveAlphabetIndexKey(keys, containerHeightPx = 400, offsetY = 150f))
        assertEquals("D", resolveAlphabetIndexKey(keys, containerHeightPx = 400, offsetY = 400f))
        assertEquals("D", resolveAlphabetIndexKey(keys, containerHeightPx = 400, offsetY = 999f))
    }

    @Test
    fun deduplicatorEmitsOnlyOnKeyChangeAndResetsAfterDragEnds() {
        val keys = listOf("A", "B", "C")
        val deduplicator = AlphabetScrubDeduplicator()

        // 同一字母区间内多次采样仅首次触发
        assertEquals("A", deduplicator.onPosition(keys, containerHeightPx = 300, offsetY = 10f))
        assertNull(deduplicator.onPosition(keys, containerHeightPx = 300, offsetY = 20f))
        assertNull(deduplicator.onPosition(keys, containerHeightPx = 300, offsetY = 99f))

        // 跨入下一字母区间触发新键
        assertEquals("B", deduplicator.onPosition(keys, containerHeightPx = 300, offsetY = 120f))
        assertNull(deduplicator.onPosition(keys, containerHeightPx = 300, offsetY = 180f))

        // 回到之前的字母区间再次触发
        assertEquals("A", deduplicator.onPosition(keys, containerHeightPx = 300, offsetY = 50f))

        // 拖拽结束重置后，从同一字母重新开始应再次触发
        deduplicator.reset()
        assertNull(deduplicator.lastKey)
        assertEquals("A", deduplicator.onPosition(keys, containerHeightPx = 300, offsetY = 50f))
    }
}
