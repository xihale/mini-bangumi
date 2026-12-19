package top.xihale.bangumi.mini.shared.data.manager.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import top.xihale.bangumi.mini.shared.core.types.PublishPostType
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeMap
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMono
import top.xihale.bangumi.mini.shared.data.model.response.bgm.index.ComposeIndex
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.timeline.ComposeTimeline
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.collections.immutable.toPersistentSet
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.update

val LocalPersonalState = staticCompositionLocalOf { PersonalState() }

@ReadOnlyComposable
@Composable
fun currentPersonalState() = LocalPersonalState.current

/**
 * [AppEvent]
 *
 * 全局应用事件
 */
sealed interface AppEvent {
    /**
     * 发布成功事件
     *
     * @param type 发布类型 [PublishPostType]
     * @param publishAttachId 目标 ID（如小组 ID、条目 ID 等）
     * @param publishSuccessId 发布成功后的内容 ID（如帖子 ID、评论 ID 等）
     */
    data class PublishSuccess(
        @PublishPostType val type: Int,
        val publishAttachId: String,
        val publishSuccessId: String
    ) : AppEvent

    /**
     * 条目进度更新事件
     *
     * @param id 条目 ID
     * @param source 触发来源标识，用于避免发起方自我重复刷新
     */
    data class UpdateTrackingSuccess(
        val id: Long,
        val source: String = "",
    ) : AppEvent

    /**
     * 条目数据更新事件
     *
     * @param id 条目 ID
     * @param data 更新后的条目数据
     * @param isMutation 是否由用户主动修改（收藏状态/评分/进度变更或删除）触发
     */
    data class SubjectUpdated(
        val id: Long,
        val data: ComposeSubject,
        val isMutation: Boolean = false,
    ) : AppEvent

    /**
     * 角色/人物数据更新事件
     */
    data class MonoUpdated(val id: Long, val data: ComposeMono) : AppEvent

    /**
     * 动态/时间线数据更新事件
     */
    data class TimelineUpdated(val id: Long, val data: ComposeTimeline) : AppEvent

    /**
     * 动态/时间线数据删除事件
     */
    data class TimelineDeleted(val id: Long) : AppEvent

    /**
     * 角色/人物收藏状态变更事件
     *
     * @param id 角色/人物 ID
     * @param bookmarked 是否已收藏
     */
    data class MonoBookmarkChanged(
        val id: Long,
        val bookmarked: Boolean,
    ) : AppEvent

    /**
     * 目录数据更新事件
     *
     * @param id 目录 ID
     * @param data 更新后的目录数据
     */
    data class IndexUpdated(val id: Long, val data: ComposeIndex) : AppEvent

    /**
     * 目录数据删除事件
     *
     * @param id 目录 ID
     */
    data class IndexDeleted(val id: Long) : AppEvent
}

/**
 * [PersonalState]
 *
 * 个人数据状态，用于应用内多页面间状态同步
 *
 * @property subjects 修改或更新过的条目数据 Map (ID -> ComposeSubject)
 * @property monos 修改或更新过的角色/人物数据 Map (ID -> ComposeMono)
 * @property timelines 修改或更新过的动态/时间线数据 Map (ID -> ComposeTimeline)
 * @property deletedTimelineIds 已删除的动态/时间线 ID 集合
 * @property indexes 修改或更新过的目录数据 Map (ID -> ComposeIndex)
 * @property deletedIndexIds 已删除的目录 ID 集合
 */
@Stable
data class PersonalState(
    val subjects: SerializeMap<Long, ComposeSubject> = persistentMapOf(),
    val monos: SerializeMap<Long, ComposeMono> = persistentMapOf(),
    val timelines: SerializeMap<Long, ComposeTimeline> = persistentMapOf(),
    val deletedTimelineIds: Set<Long> = persistentSetOf(),
    val indexes: SerializeMap<Long, ComposeIndex> = persistentMapOf(),
    val deletedIndexIds: Set<Long> = persistentSetOf(),
)

/**
 * [PersonalStateStore]
 *
 * 个人数据状态存储管理器，用于全局广播与同步各种数据的修改与删除
 */
@Stable
class PersonalStateStore {
    private val _state = MutableStateFlow(PersonalState())
    private val _events = MutableSharedFlow<AppEvent>(extraBufferCapacity = 64)

    /**
     * 全局个人状态 Flow
     */
    val state: StateFlow<PersonalState> = _state.asStateFlow()

    /**
     * 全局事件 Flow
     */
    val events = _events.asSharedFlow()

    /**
     * 发布成功事件 Flow
     */
    val publishSuccess = events.filterIsInstance<AppEvent.PublishSuccess>()
    val updateTrackingSuccess = events.filterIsInstance<AppEvent.UpdateTrackingSuccess>()

    /**
     * 数据更新事件 Flow
     */
    val onSubjectUpdated = events.filterIsInstance<AppEvent.SubjectUpdated>()
    val onMonoUpdated = events.filterIsInstance<AppEvent.MonoUpdated>()
    val onMonoBookmarkChanged = events.filterIsInstance<AppEvent.MonoBookmarkChanged>()
    val onTimelineUpdated = events.filterIsInstance<AppEvent.TimelineUpdated>()
    val onTimelineDeleted = events.filterIsInstance<AppEvent.TimelineDeleted>()
    val onIndexUpdated = events.filterIsInstance<AppEvent.IndexUpdated>()
    val onIndexDeleted = events.filterIsInstance<AppEvent.IndexDeleted>()

    /**
     * 发送发布成功事件
     */
    fun emitPublishSuccess(
        @PublishPostType type: Int,
        publishAttachId: String,
        publishSuccessId: String
    ) {
        _events.tryEmit(AppEvent.PublishSuccess(type, publishAttachId, publishSuccessId))
    }

    /**
     * 发送更新条目进度事件
     *
     * @param id 条目 ID
     * @param source 触发来源标识，用于避免发起方自我重复刷新
     */
    fun emitUpdateTrackingSuccess(id: Long, source: String = "") {
        _events.tryEmit(AppEvent.UpdateTrackingSuccess(id, source))
    }


    /**
     * 更新条目数据状态
     *
     * @param id 条目 ID
     * @param data 新的条目数据对象
     * @param isMutation 是否由用户主动修改收藏/进度触发
     */
    fun emitSubjectUpdated(
        id: Long,
        data: ComposeSubject,
        isMutation: Boolean = false,
    ) {
        _state.update { current ->
            if (current.subjects[id] == data) {
                current
            } else {
                current.copy(subjects = current.subjects.putBounded(id, data, MAX_PERSONAL_ENTRIES).toPersistentMap())
            }
        }
        _events.tryEmit(AppEvent.SubjectUpdated(id, data, isMutation))
    }

    /**
     * 更新角色/人物数据状态
     *
     * @param id 角色/人物 ID
     * @param data 新的角色/人物数据对象
     */
    fun emitMonoUpdated(id: Long, data: ComposeMono) {
        _state.update { current ->
            if (current.monos[id] == data) {
                current
            } else {
                current.copy(monos = current.monos.putBounded(id, data, MAX_PERSONAL_ENTRIES).toPersistentMap())
            }
        }
        _events.tryEmit(AppEvent.MonoUpdated(id, data))
    }

    /**
     * 发送角色/人物收藏状态变更事件，供我的收藏列表精确移除或刷新。
     *
     * @param id 角色/人物 ID
     * @param bookmarked 是否已收藏
     */
    fun emitMonoBookmarkChanged(id: Long, bookmarked: Boolean) {
        _events.tryEmit(AppEvent.MonoBookmarkChanged(id, bookmarked))
    }

    /**
     * 更新动态/时间线数据状态（如贴贴回应变动）
     *
     * @param id 动态 ID
     * @param data 新的动态数据对象
     */
    fun emitTimelineUpdated(id: Long, data: ComposeTimeline) {
        _state.update { current ->
            if (current.timelines[id] == data) {
                current
            } else {
                current.copy(timelines = current.timelines.putBounded(id, data, MAX_PERSONAL_ENTRIES).toPersistentMap())
            }
        }
        _events.tryEmit(AppEvent.TimelineUpdated(id, data))
    }

    /**
     * 标记指定的动态/时间线数据为已删除
     *
     * @param id 动态 ID
     */
    fun emitTimelineDeleted(id: Long) {
        _state.update {
            it.copy(
                timelines = it.timelines.minus(id).toPersistentMap(),
                deletedTimelineIds = it.deletedTimelineIds.addBounded(id, MAX_PERSONAL_ENTRIES).toPersistentSet()
            )
        }
        _events.tryEmit(AppEvent.TimelineDeleted(id))
    }

    /**
     * 更新目录数据状态（如编辑信息、收藏/留言/收录数变化）。
     *
     * @param id 目录 ID
     * @param data 新的目录数据对象
     */
    fun emitIndexUpdated(id: Long, data: ComposeIndex) {
        _state.update { current ->
            if (current.indexes[id] == data) {
                current
            } else {
                current.copy(indexes = current.indexes.putBounded(id, data, MAX_PERSONAL_ENTRIES).toPersistentMap())
            }
        }
        _events.tryEmit(AppEvent.IndexUpdated(id, data))
    }

    /**
     * 标记指定目录已删除并广播给所有目录列表页面。
     *
     * @param id 目录 ID
     */
    fun emitIndexDeleted(id: Long) {
        _state.update {
            it.copy(
                indexes = it.indexes.minus(id).toPersistentMap(),
                deletedIndexIds = it.deletedIndexIds.addBounded(id, MAX_PERSONAL_ENTRIES).toPersistentSet(),
            )
        }
        _events.tryEmit(AppEvent.IndexDeleted(id))
    }

    /**
     * 清空内存中的个人变更状态快照（如退出登录或会话失效时调用）
     */
    fun clear() {
        _state.value = PersonalState()
    }

    private companion object {
        const val MAX_PERSONAL_ENTRIES = 128
    }
}

private fun <K, V> Map<K, V>.putBounded(
    key: K,
    value: V,
    maxEntries: Int = 500,
): Map<K, V> {
    val result = LinkedHashMap<K, V>(this.size + 1)
    result.putAll(this)
    result.remove(key)
    result[key] = value
    val iterator = result.entries.iterator()
    while (result.size > maxEntries && iterator.hasNext()) {
        iterator.next()
        iterator.remove()
    }
    return result
}

private fun <T> Set<T>.addBounded(
    element: T,
    maxEntries: Int = 500,
): Set<T> {
    val result = LinkedHashSet<T>(this.size + 1)
    result.addAll(this)
    result.remove(element)
    result.add(element)
    val iterator = result.iterator()
    while (result.size > maxEntries && iterator.hasNext()) {
        iterator.next()
        iterator.remove()
    }
    return result
}
