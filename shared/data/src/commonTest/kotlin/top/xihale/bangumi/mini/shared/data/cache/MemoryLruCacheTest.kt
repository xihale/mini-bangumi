package top.xihale.bangumi.mini.shared.data.cache

import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/**
 * [MemoryLruCache] 单元测试。
 */
class MemoryLruCacheTest {

    @Test
    fun evictsLeastRecentlyUsedByMaxEntries() {
        var now = 1_000L
        val cache = MemoryLruCache(maxEntries = 2, maxBytes = 1_024L, nowMillis = { now })

        cache.put("a", "1", CacheEntryMeta(key = "a", expiresAt = 10_000L), byteSize = 10L)
        now += 10L
        cache.put("b", "2", CacheEntryMeta(key = "b", expiresAt = 10_000L), byteSize = 10L)
        now += 10L

        // 访问 a，使其变为最近使用，b 变为待淘汰项
        assertEquals("1", cache.get("a")?.value)
        now += 10L

        cache.put("c", "3", CacheEntryMeta(key = "c", expiresAt = 10_000L), byteSize = 10L)

        assertEquals(2, cache.entryCount)
        assertEquals(20L, cache.sizeBytes)
        assertEquals(1L, cache.evictionCount)
        assertNotNull(cache.get("a"))
        assertNull(cache.get("b"))
        assertNotNull(cache.get("c"))
    }

    @Test
    fun evictsByMaxBytesAndTracksOverwriteSize() {
        val cache = MemoryLruCache(maxEntries = 10, maxBytes = 100L, nowMillis = { 1_000L })

        cache.put("a", "v1", CacheEntryMeta(key = "a"), byteSize = 60L)
        cache.put("b", "v2", CacheEntryMeta(key = "b"), byteSize = 40L)
        assertEquals(100L, cache.sizeBytes)

        // 覆盖 a 为更小体积，不会触发淘汰
        cache.put("a", "v1-small", CacheEntryMeta(key = "a"), byteSize = 30L)
        assertEquals(70L, cache.sizeBytes)
        assertEquals(2, cache.entryCount)

        // 写入 c(50) 需淘汰最久未使用的 b(40)
        cache.put("c", "v3", CacheEntryMeta(key = "c"), byteSize = 50L)
        assertEquals(80L, cache.sizeBytes)
        assertEquals(2, cache.entryCount)
        assertNotNull(cache.get("a"))
        assertNull(cache.get("b"))
        assertNotNull(cache.get("c"))

        // 超过 maxBytes 的单条记录应直接跳过
        cache.put("huge", "x", CacheEntryMeta(key = "huge"), byteSize = 101L)
        assertNull(cache.get("huge"))
        assertEquals(80L, cache.sizeBytes)
    }

    @Test
    fun expiresOnReadAndPruneExpired() {
        var now = 1_000L
        val cache = MemoryLruCache(maxEntries = 10, maxBytes = 1_024L, nowMillis = { now })

        cache.put("short", "1", CacheEntryMeta(key = "short", expiresAt = 2_000L), byteSize = 10L)
        cache.put("medium", "2", CacheEntryMeta(key = "medium", expiresAt = 3_000L), byteSize = 10L)
        cache.put("long", "3", CacheEntryMeta(key = "long", expiresAt = 5_000L), byteSize = 10L)

        now = 2_000L
        assertNull(cache.get("short"))
        assertEquals(2, cache.entryCount)

        now = 3_500L
        val pruned = cache.pruneExpired()
        assertEquals(1, pruned)
        assertEquals(1, cache.entryCount)
        assertNotNull(cache.get("long"))
    }

    @Test
    fun invalidatesByPrefixNamespaceScopeAndTag() {
        val cache = MemoryLruCache(maxEntries = 20, maxBytes = 1_024L, nowMillis = { 1_000L })

        cache.put(
            key = "subject:1",
            value = "s1",
            meta = CacheEntryMeta(
                key = "subject:1",
                namespace = CacheNamespace.SUBJECT,
                scope = CacheScope.GLOBAL,
                tags = CacheKey.normalizeTags(setOf("anime", "hot")),
            ),
            byteSize = 10L,
        )
        cache.put(
            key = "subject:2",
            value = "s2",
            meta = CacheEntryMeta(
                key = "subject:2",
                namespace = CacheNamespace.SUBJECT,
                scope = CacheScope.USER,
                tags = CacheKey.normalizeTags(setOf("book")),
            ),
            byteSize = 10L,
        )
        cache.put(
            key = "user:1",
            value = "u1",
            meta = CacheEntryMeta(
                key = "user:1",
                namespace = CacheNamespace.USER,
                scope = CacheScope.USER,
                tags = CacheKey.normalizeTags(setOf("profile")),
            ),
            byteSize = 10L,
        )
        cache.put(
            key = "home:feed",
            value = "h1",
            meta = CacheEntryMeta(
                key = "home:feed",
                namespace = CacheNamespace.HOME,
                scope = CacheScope.GLOBAL,
                tags = CacheKey.normalizeTags(setOf("hot")),
            ),
            byteSize = 10L,
        )

        assertEquals(2, cache.invalidateTag("hot"))
        assertNull(cache.get("subject:1"))
        assertNull(cache.get("home:feed"))

        assertEquals(1, cache.invalidateNamespace(CacheNamespace.SUBJECT))
        assertNull(cache.get("subject:2"))

        assertEquals(1, cache.invalidateScope(CacheScope.USER))
        assertEquals(0, cache.entryCount)
        assertEquals(0L, cache.sizeBytes)

        cache.put("api:a", "1", CacheEntryMeta(key = "api:a"), byteSize = 5L)
        cache.put("api:b", "2", CacheEntryMeta(key = "api:b"), byteSize = 5L)
        cache.put("mono:1", "3", CacheEntryMeta(key = "mono:1"), byteSize = 5L)
        assertEquals(2, cache.invalidatePrefix("api:"))
        assertEquals(1, cache.entryCount)
        assertEquals(1, cache.clear())
        assertEquals(0L, cache.sizeBytes)
    }

    @Test
    fun trimToBytesEvictsLeastRecentlyUsedUntilTarget() {
        var now = 1_000L
        val cache = MemoryLruCache(maxEntries = 10, maxBytes = 100L, nowMillis = { now })

        cache.put("a", "1", CacheEntryMeta(key = "a"), byteSize = 30L)
        now += 10L
        cache.put("b", "2", CacheEntryMeta(key = "b"), byteSize = 30L)
        now += 10L
        cache.put("c", "3", CacheEntryMeta(key = "c"), byteSize = 30L)
        now += 10L

        // 访问 a，使其变为最近使用，淘汰顺序应为 b -> c -> a
        assertNotNull(cache.get("a"))

        assertEquals(1, cache.trimToBytes(60L))
        assertEquals(60L, cache.sizeBytes)
        assertNull(cache.get("b"))
        assertNotNull(cache.get("a"))
        assertNotNull(cache.get("c"))

        assertEquals(2, cache.trimToBytes(-10L))
        assertEquals(0L, cache.sizeBytes)
        assertEquals(0, cache.entryCount)
    }
}
