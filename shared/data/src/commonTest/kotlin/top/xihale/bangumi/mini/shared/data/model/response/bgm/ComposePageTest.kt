package top.xihale.bangumi.mini.shared.data.model.response.bgm

import kotlinx.atomicfu.atomic
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.measureTime

/**
 * [loadAllData] 单元测试。
 */
class ComposePageTest {

    @Test
    fun rejectsNonPositiveLimitAndMaxConcurrency() = runBlocking {
        assertFailsWith<IllegalArgumentException> {
            loadAllData(limit = 0) { _, _ -> ComposePage<Int>() }
        }
        assertFailsWith<IllegalArgumentException> {
            loadAllData(limit = -10) { _, _ -> ComposePage<Int>() }
        }
        assertFailsWith<IllegalArgumentException> {
            loadAllData(limit = 10, maxConcurrency = 0) { _, _ -> ComposePage<Int>() }
        }
        assertFailsWith<IllegalArgumentException> {
            loadAllData(limit = 10, maxConcurrency = -1) { _, _ -> ComposePage<Int>() }
        }
        Unit
    }

    @Test
    fun returnsImmediatelyWhenFirstPageIsEmpty() = runBlocking {
        val calls = atomic(0)

        val result = loadAllData(limit = 10) { offset, limit ->
            calls.incrementAndGet()
            ComposePage(result = emptyList<Int>(), limit = limit, offset = offset, total = 50)
        }

        assertEquals(emptyList(), result)
        assertEquals(1, calls.value)
    }

    @Test
    fun returnsImmediatelyWhenFirstPageSatisfiesTotal() = runBlocking {
        val calls = atomic(0)
        val blocklistItems = listOf(1, 2, 3, 4, 5)

        val result = loadAllData(limit = 2) { _, _ ->
            calls.incrementAndGet()
            // 模拟 USER_BLOCKLIST 等忽略 offset、首屏直接返回全量数据的接口
            ComposePage(result = blocklistItems, total = blocklistItems.size)
        }

        assertEquals(blocklistItems, result)
        assertEquals(1, calls.value)
    }

    @Test
    fun preservesExactItemOrderWhenLaterPagesFinishFirst() = runBlocking(Dispatchers.Default) {
        val offsetsMutex = Mutex()
        val requestedOffsets = mutableListOf<Int>()
        val limit = 10
        val total = 45 // 5 pages: offsets 0, 10, 20, 30, 40

        val result = loadAllData(limit = limit) { offset, pageLimit ->
            offsetsMutex.withLock {
                requestedOffsets.add(offset)
            }
            // 让靠后的页更快完成，验证最终顺序仍严格按 offset 拼接
            when (offset) {
                10 -> delay(80L)
                20 -> delay(40L)
                30 -> delay(10L)
                40 -> delay(5L)
            }
            val end = minOf(offset + pageLimit, total)
            ComposePage(
                result = (offset until end).toList(),
                limit = pageLimit,
                offset = offset,
                total = total,
            )
        }

        assertEquals((0 until total).toList(), result)
        assertEquals(setOf(0, 10, 20, 30, 40), requestedOffsets.toSet())
        assertEquals(5, requestedOffsets.size)
    }

    @Test
    fun capsConcurrentRequestsAtDefaultLimitOfThree() = runBlocking(Dispatchers.Default) {
        val active = atomic(0)
        val peakActive = atomic(0)
        val limit = 10
        val total = 80 // 1 initial page + 7 remaining pages

        val result = loadAllData(limit = limit) { offset, pageLimit ->
            val current = active.incrementAndGet()
            while (true) {
                val prevPeak = peakActive.value
                if (current <= prevPeak || peakActive.compareAndSet(prevPeak, current)) {
                    break
                }
            }
            try {
                if (offset > 0) {
                    delay(40L)
                }
                val end = minOf(offset + pageLimit, total)
                ComposePage(
                    result = (offset until end).toList(),
                    limit = pageLimit,
                    offset = offset,
                    total = total,
                )
            } finally {
                active.decrementAndGet()
            }
        }

        assertEquals((0 until total).toList(), result)
        assertEquals(3, peakActive.value)
        assertEquals(0, active.value)
    }

    @Test
    fun cancelsSiblingInFlightRequestsWhenOnePageFails() = runBlocking(Dispatchers.Default) {
        val siblingStarted = CompletableDeferred<Unit>()
        val siblingCancelled = CompletableDeferred<Unit>()
        val limit = 10
        val total = 40 // offsets 0, 10, 20, 30

        val error = assertFailsWith<IllegalStateException> {
            loadAllData(limit = limit) { offset, pageLimit ->
                when (offset) {
                    0 -> ComposePage(result = (0 until 10).toList(), limit = pageLimit, offset = 0, total = total)
                    10 -> {
                        siblingStarted.complete(Unit)
                        try {
                            delay(5_000L)
                            ComposePage(result = (10 until 20).toList(), limit = pageLimit, offset = 10, total = total)
                        } catch (e: CancellationException) {
                            siblingCancelled.complete(Unit)
                            throw e
                        }
                    }
                    20 -> {
                        siblingStarted.await()
                        throw IllegalStateException("page 2 failed")
                    }
                    else -> {
                        delay(5_000L)
                        ComposePage(result = emptyList(), limit = pageLimit, offset = offset, total = total)
                    }
                }
            }
        }

        assertEquals("page 2 failed", error.message)
        siblingCancelled.await()
        assertTrue(siblingCancelled.isCompleted)
    }

    @Test
    fun cancelsInFlightRequestsWhenCallerCancels() = runBlocking(Dispatchers.Default) {
        val pageStarted = CompletableDeferred<Unit>()
        val pageCancelled = CompletableDeferred<Unit>()

        val job = async {
            loadAllData(limit = 10) { offset, pageLimit ->
                if (offset == 0) {
                    ComposePage(result = (0 until 10).toList(), limit = pageLimit, offset = 0, total = 30)
                } else {
                    pageStarted.complete(Unit)
                    try {
                        delay(5_000L)
                        ComposePage(result = emptyList(), limit = pageLimit, offset = offset, total = 30)
                    } catch (e: CancellationException) {
                        pageCancelled.complete(Unit)
                        throw e
                    }
                }
            }
        }

        pageStarted.await()
        job.cancel()
        pageCancelled.await()
        assertTrue(pageCancelled.isCompleted)
    }

    @Test
    fun fivePageFetchCompletesFasterThanSequentialExecution() = runBlocking(Dispatchers.Default) {
        val pageDelayMs = 120L
        val limit = 10
        val total = 50 // 5 pages: 1 initial + 4 remaining -> 1 + ceil(4 / 3) = 3 round trips

        var result: List<Int> = emptyList()
        val elapsed = measureTime {
            result = loadAllData(limit = limit) { offset, pageLimit ->
                delay(pageDelayMs)
                val end = minOf(offset + pageLimit, total)
                ComposePage(
                    result = (offset until end).toList(),
                    limit = pageLimit,
                    offset = offset,
                    total = total,
                )
            }
        }

        assertEquals((0 until total).toList(), result)
        // 顺序拉取 5 页至少需要 5 * 120ms = 600ms；并发上限为 3 时仅需 3 轮（约 360ms）
        assertTrue(
            elapsed < (pageDelayMs * 5 - 80L).milliseconds,
            "Expected bounded concurrent 5-page fetch to complete faster than sequential 5 round trips, but took $elapsed",
        )
    }

    @Test
    fun rejectsNonPositiveMaxItems() = runBlocking {
        assertFailsWith<IllegalArgumentException> {
            loadAllData(limit = 10, maxItems = 0) { _, _ -> ComposePage<Int>() }
        }
        assertFailsWith<IllegalArgumentException> {
            loadAllData(limit = 10, maxItems = -5) { _, _ -> ComposePage<Int>() }
        }
        Unit
    }

    @Test
    fun respectsMaxItemsCapAndFinalPageLimit() = runBlocking(Dispatchers.Default) {
        val mutex = Mutex()
        val requestedPages = mutableListOf<Pair<Int, Int>>()

        val result = loadAllData(limit = 10, maxItems = 25) { offset, pageLimit ->
            mutex.withLock {
                requestedPages += offset to pageLimit
            }
            val end = minOf(offset + pageLimit, 80)
            ComposePage(
                result = (offset until end).toList(),
                limit = pageLimit,
                offset = offset,
                total = 80,
            )
        }

        assertEquals((0 until 25).toList(), result)
        assertEquals(setOf(0 to 10, 10 to 10, 20 to 5), requestedPages.toSet())
        assertEquals(3, requestedPages.size)
    }

    @Test
    fun returnsImmediatelyWhenFirstPageIsShort() = runBlocking {
        val calls = atomic(0)

        val result = loadAllData(limit = 10, maxItems = 50) { offset, pageLimit ->
            calls.incrementAndGet()
            ComposePage(
                result = listOf(1, 2, 3, 4),
                limit = pageLimit,
                offset = offset,
                total = 50,
            )
        }

        assertEquals(listOf(1, 2, 3, 4), result)
        assertEquals(1, calls.value)
    }

    @Test
    fun capsFirstPageRequestAndResultWhenMaxItemsSmallerThanLimit() = runBlocking {
        val requestedPages = mutableListOf<Pair<Int, Int>>()

        val result = loadAllData(limit = 10, maxItems = 4) { offset, pageLimit ->
            requestedPages += offset to pageLimit
            ComposePage(
                result = (0 until 6).toList(),
                limit = pageLimit,
                offset = offset,
                total = 50,
            )
        }

        assertEquals(listOf(0, 1, 2, 3), result)
        assertEquals(listOf(0 to 4), requestedPages)
    }
}
