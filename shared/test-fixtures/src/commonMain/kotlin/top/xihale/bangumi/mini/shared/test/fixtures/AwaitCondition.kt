package top.xihale.bangumi.mini.shared.test.fixtures

import kotlinx.coroutines.delay
import kotlin.time.TimeSource

/**
 * 以单调时钟轮询等待条件满足，超时后抛出 [AssertionError]。
 *
 * @param timeoutMs 最大等待时长（毫秒），默认 2000 毫秒。
 * @param pollMs 轮询间隔（毫秒），默认 10 毫秒。
 * @param predicate 待满足的断言条件。
 */
suspend fun awaitCondition(
    timeoutMs: Long = 2_000L,
    pollMs: Long = 10L,
    predicate: () -> Boolean,
) {
    val mark = TimeSource.Monotonic.markNow()
    while (!predicate()) {
        if (mark.elapsedNow().inWholeMilliseconds >= timeoutMs) {
            throw AssertionError("Condition not satisfied within ${timeoutMs}ms")
        }
        delay(pollMs)
    }
}
