package top.xihale.bangumi.mini.shared.data.cache

import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import top.xihale.bangumi.mini.shared.core.network.ResourcePriorityCoordinator
import top.xihale.bangumi.mini.shared.core.types.cache.CacheLayer
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.ComposeReaction
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.toggleReaction
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.repository.datasource.store.MemoryPagingStore
import top.xihale.bangumi.mini.shared.data.repository.datasource.store.PageResult
import top.xihale.bangumi.mini.shared.data.repository.datasource.store.PagingCacheAdapter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 吐槽墙贴贴乐观更新状态机与 P0 抢占礼让单测。
 */
class CommentReactionStateMachineTest {

    private val selfUser = ComposeUser(username = "me", nickname = "Me")
    private val otherUser = ComposeUser(username = "other", nickname = "Other")

    @Test
    fun toggleReactionAddsSwitchesAndRemovesCleanly() {
        val initial = persistentListOf(
            ComposeReaction(value = "140", users = persistentListOf(otherUser))
        )

        // 添加新表情 79
        val (afterAdd, apiAdd) = initial.toggleReaction(ComposeReaction(value = "79"), selfUser)
        assertEquals("79", apiAdd)
        assertEquals(2, afterAdd.size)
        assertEquals(listOf("me"), afterAdd[1].users.map { it.username })

        // 切换到已有表情 140（保留 otherUser，并清理空的 79）
        val (afterSwitch, apiSwitch) = afterAdd.toggleReaction(ComposeReaction(value = "140"), selfUser)
        assertEquals("140", apiSwitch)
        assertEquals(1, afterSwitch.size)
        assertEquals(listOf("other", "me"), afterSwitch[0].users.map { it.username })

        // 再次点击 140 取消点赞（apiValue = null，保留 otherUser）
        val (afterOff, apiOff) = afterSwitch.toggleReaction(ComposeReaction(value = "140"), selfUser)
        assertNull(apiOff)
        assertEquals(1, afterOff.size)
        assertEquals(listOf("other"), afterOff[0].users.map { it.username })
    }

    @Test
    fun backgroundSwrRefreshYieldsDuringActiveCriticalTask() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val refreshCalled = CompletableDeferred<Unit>()
            val releaseCritical = CompletableDeferred<Unit>()
            val criticalEntered = CompletableDeferred<Unit>()
            val debouncer = ListRefreshDebouncer()
            val adapter = object : PagingCacheAdapter<String> {
                override val cacheKey: String = "comments:test:0"
                override val debounceMs: Long = 0L
                override val backgroundScope: CoroutineScope = scope

                override suspend fun read(): CacheResult<PagingCacheSnapshot<String>> = CacheResult(
                    data = PagingCacheSnapshot(items = listOf("stale"), nextCursor = null, endReached = true),
                    layer = CacheLayer.DISK,
                    createdAt = 0L,
                )

                override suspend fun write(snapshot: PagingCacheSnapshot<String>) = Unit
                override suspend fun remove() = Unit
            }

            val store = MemoryPagingStore<String, String>(
                idSelector = { it },
                cacheAdapter = adapter,
                debouncer = debouncer,
                nowMillis = { 10_000L },
                onLoadData = {
                    refreshCalled.complete(Unit)
                    PageResult(data = listOf("fresh"), nextCursor = null)
                },
            )

            val criticalJob = scope.launch {
                ResourcePriorityCoordinator.withCriticalTask {
                    criticalEntered.complete(Unit)
                    releaseCritical.await()
                }
            }
            criticalEntered.await()

            val page = store.loadRefresh(loadSize = 20)
            assertEquals(listOf("stale"), page.data)

            // 关键任务活跃期间，后台 SWR 刷新必须礼让挂起
            delay(100)
            assertFalse(refreshCalled.isCompleted)

            // 关键任务结束后，后台 SWR 刷新立即恢复执行
            releaseCritical.complete(Unit)
            criticalJob.join()
            withTimeout(2_000L) { refreshCalled.await() }
            assertTrue(refreshCalled.isCompleted)
        } finally {
            scope.cancel()
        }
    }
}
