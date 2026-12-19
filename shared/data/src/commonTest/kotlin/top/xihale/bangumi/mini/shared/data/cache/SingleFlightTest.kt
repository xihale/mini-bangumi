package top.xihale.bangumi.mini.shared.data.cache

import kotlinx.atomicfu.atomic
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * [SingleFlight] 单元测试。
 */
class SingleFlightTest {

    @Test
    fun deduplicatesConcurrentRequestsForSameKey() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val flight = SingleFlight(scope)
            val executions = atomic(0)
            val gate = CompletableDeferred<Unit>()

            val d1 = async {
                flight.execute("same") {
                    executions.incrementAndGet()
                    gate.await()
                    "result"
                }
            }
            val d2 = async {
                flight.execute("same") {
                    executions.incrementAndGet()
                    gate.await()
                    "result"
                }
            }

            delay(40L)
            gate.complete(Unit)

            assertEquals("result", d1.await())
            assertEquals("result", d2.await())
            assertEquals(1, executions.value)
            assertEquals(0, flight.activeCount())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun cancellingOneWaiterDoesNotCancelOtherWaiter() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val flight = SingleFlight(scope)
            val started = CompletableDeferred<Unit>()
            val release = CompletableDeferred<Unit>()
            val executions = atomic(0)

            val waiterA = async {
                flight.execute("shared") {
                    executions.incrementAndGet()
                    started.complete(Unit)
                    release.await()
                    "ok"
                }
            }
            started.await()

            val waiterB = async {
                flight.execute("shared") {
                    executions.incrementAndGet()
                    "unexpected"
                }
            }
            delay(30L)

            // 取消第一个等待者，第二个等待者仍应正常获得结果
            waiterA.cancel()
            delay(20L)
            release.complete(Unit)

            assertEquals("ok", waiterB.await())
            assertEquals(1, executions.value)
            assertEquals(0, flight.activeCount())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun cleansUpImmediatelyAfterFailureSoRetryRunsFresh() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val flight = SingleFlight(scope)
            val attempts = atomic(0)

            assertFailsWith<IllegalStateException> {
                flight.execute("flaky") {
                    attempts.incrementAndGet()
                    throw IllegalStateException("boom")
                }
            }
            assertEquals(0, flight.activeCount())

            val recovered = flight.execute("flaky") {
                attempts.incrementAndGet()
                "recovered"
            }
            assertEquals("recovered", recovered)
            assertEquals(2, attempts.value)
            assertTrue(flight.activeCount() == 0)
        } finally {
            scope.cancel()
        }
    }
}
