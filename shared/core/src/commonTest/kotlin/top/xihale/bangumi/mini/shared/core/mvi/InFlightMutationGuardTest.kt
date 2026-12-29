package top.xihale.bangumi.mini.shared.core.mvi

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * [SingleFlightMutationGuard] 与 [KeyedMutationGuard] 并发防重入单元测试。
 */
class InFlightMutationGuardTest {

    @Test
    fun singleFlightGuardIgnoresOverlappingInvocationAndReleasesAfterCompletion() = runBlocking {
        val guard = SingleFlightMutationGuard()
        val gate = CompletableDeferred<Unit>()
        val started = CompletableDeferred<Unit>()
        var executionCount = 0

        val firstJob = async {
            guard.runIfIdle {
                executionCount += 1
                started.complete(Unit)
                gate.await()
                "first"
            }
        }

        started.await()
        assertTrue(guard.isRunning)

        val secondResult = guard.runIfIdle {
            executionCount += 1
            "second"
        }
        assertNull(secondResult)
        assertEquals(1, executionCount)

        gate.complete(Unit)
        assertEquals("first", firstJob.await())
        assertFalse(guard.isRunning)

        val thirdResult = guard.runIfIdle {
            executionCount += 1
            "third"
        }
        assertEquals("third", thirdResult)
        assertEquals(2, executionCount)
    }

    @Test
    fun singleFlightGuardReleasesOnFailureAndCancellation() = runBlocking {
        val guard = SingleFlightMutationGuard()

        assertFailsWith<IllegalStateException> {
            guard.runIfIdle {
                throw IllegalStateException("boom")
            }
        }
        assertFalse(guard.isRunning)

        val started = CompletableDeferred<Unit>()
        val neverComplete = CompletableDeferred<Unit>()
        val job = launch {
            guard.runIfIdle {
                started.complete(Unit)
                neverComplete.await()
            }
        }
        started.await()
        assertTrue(guard.isRunning)

        job.cancelAndJoin()
        assertFalse(guard.isRunning)
    }

    @Test
    fun keyedGuardBlocksSameKeyWhileAllowingDifferentKeysConcurrently() = runBlocking {
        val guard = KeyedMutationGuard<Long>()
        val gateA = CompletableDeferred<Unit>()
        val gateB = CompletableDeferred<Unit>()
        val startedA = CompletableDeferred<Unit>()
        val startedB = CompletableDeferred<Unit>()
        var countA = 0
        var countB = 0

        val jobA = async {
            guard.runIfIdle(100L) {
                countA += 1
                startedA.complete(Unit)
                gateA.await()
                "A"
            }
        }
        startedA.await()
        assertTrue(guard.isRunning(100L))

        val duplicateA = guard.runIfIdle(100L) {
            countA += 1
            "duplicateA"
        }
        assertNull(duplicateA)
        assertEquals(1, countA)

        val jobB = async {
            guard.runIfIdle(200L) {
                countB += 1
                startedB.complete(Unit)
                gateB.await()
                "B"
            }
        }
        startedB.await()
        assertTrue(guard.isRunning(200L))
        assertEquals(1, countB)

        gateA.complete(Unit)
        gateB.complete(Unit)
        assertEquals("A", jobA.await())
        assertEquals("B", jobB.await())
        assertFalse(guard.isRunning(100L))
        assertFalse(guard.isRunning(200L))
    }

    @Test
    fun keyedGuardReleasesKeyOnCancellation() = runBlocking {
        val guard = KeyedMutationGuard<Long>()
        val started = CompletableDeferred<Unit>()
        val neverComplete = CompletableDeferred<Unit>()

        val job = launch {
            guard.runIfIdle(42L) {
                started.complete(Unit)
                neverComplete.await()
            }
        }
        started.await()
        assertTrue(guard.isRunning(42L))

        job.cancelAndJoin()
        assertFalse(guard.isRunning(42L))
    }
}
