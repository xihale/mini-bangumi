package top.xihale.bangumi.mini.shared.data.manager.app

import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMono
import top.xihale.bangumi.mini.shared.data.model.response.bgm.index.ComposeIndex
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.timeline.ComposeTimeline
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * [PersonalStateStore] 状态更新与事件广播单元测试，确保移除根部无用 Provider 后
 * 所有通过 Koin 注入的消费者仍可正常接收状态与事件变更。
 */
class PersonalStateStoreTest {

    @Test
    fun emitSubjectMonoTimelineAndIndexUpdatesPropagateToStateAndEvents() = runBlocking {
        val store = PersonalStateStore()
        val collectedEvents = mutableListOf<AppEvent>()
        val collector = launch {
            store.events.collect { collectedEvents.add(it) }
        }
        try {
            yield()
            val subject = ComposeSubject(id = 101L)
            val mono = ComposeMono(id = 202L)
            val timeline = ComposeTimeline(id = 303L)
            val index = ComposeIndex(id = 404L)

            store.emitSubjectUpdated(id = 101L, data = subject, isMutation = true)
            store.emitMonoUpdated(id = 202L, data = mono)
            store.emitTimelineUpdated(id = 303L, data = timeline)
            store.emitIndexUpdated(id = 404L, data = index)
            yield()

            val currentState = store.state.value
            assertEquals(subject, currentState.subjects[101L])
            assertEquals(mono, currentState.monos[202L])
            assertEquals(timeline, currentState.timelines[303L])
            assertEquals(index, currentState.indexes[404L])

            assertEquals(
                listOf(
                    AppEvent.SubjectUpdated(id = 101L, data = subject, isMutation = true),
                    AppEvent.MonoUpdated(id = 202L, data = mono),
                    AppEvent.TimelineUpdated(id = 303L, data = timeline),
                    AppEvent.IndexUpdated(id = 404L, data = index),
                ),
                collectedEvents,
            )

            store.emitTimelineDeleted(id = 303L)
            store.emitIndexDeleted(id = 404L)
            yield()

            assertFalse(store.state.value.timelines.containsKey(303L))
            assertTrue(store.state.value.deletedTimelineIds.contains(303L))
            assertFalse(store.state.value.indexes.containsKey(404L))
            assertTrue(store.state.value.deletedIndexIds.contains(404L))

            store.clear()
            assertEquals(PersonalState(), store.state.value)
        } finally {
            collector.cancel()
        }
    }
}
