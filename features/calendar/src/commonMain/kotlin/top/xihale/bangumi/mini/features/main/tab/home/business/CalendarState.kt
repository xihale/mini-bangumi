package top.xihale.bangumi.mini.features.main.tab.home.business

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeMap
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeHomeSection
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject

/**
 * 每日放送页面状态。
 *
 * `onlyCollected` 与 `collectionStatusMap` 标记为 [Transient]，仅保留在内存中，
 * 避免个人收藏数据写入 [top.xihale.bangumi.mini.shared.core.types.cache.CacheScope.GLOBAL] 广播缓存。
 *
 * @param isToday 是否默认定位至今日放送标签页。
 * @param isGrid 当前是否为网格视图模式。
 * @param calendarMap 按星期键值分组的每日放送条目映射。
 * @param onlyCollected 是否开启“仅看收藏”筛选。
 * @param collectionStatusMap 当前登录用户的条目收藏状态映射（条目 ID -> [CollectionType]）。
 */
@Immutable
@Serializable
data class CalendarState(
    @SerialName("isToday") val isToday: Boolean = true,
    @SerialName("isGrid") val isGrid: Boolean = false,
    @SerialName("calendarMap") val calendarMap: SerializeMap<String, List<ComposeHomeSection>> = persistentMapOf(),
    @Transient val onlyCollected: Boolean = false,
    @Transient val collectionStatusMap: PersistentMap<Long, Int> = persistentMapOf(),
) {
    /**
     * 获取指定条目的收藏状态；未收藏时返回 [CollectionType.UNKNOWN]。
     *
     * @param subjectId 条目 ID。
     * @return 对应的 [CollectionType] 常量。
     */
    @CollectionType
    fun collectionTypeOf(subjectId: Long): Int =
        collectionStatusMap[subjectId] ?: CollectionType.UNKNOWN

    /**
     * 根据当前筛选开关过滤指定星期的放送条目列表（同时按条目 ID 去重）。
     *
     * @param sections 原始单日放送条目列表。
     * @return 去重并应用“仅看收藏”条件后的条目列表。
     */
    fun visibleSections(sections: List<ComposeHomeSection>): List<ComposeHomeSection> {
        val distinct = sections.distinctBy { it.subject.id }
        if (!onlyCollected) return distinct
        return distinct.filter { collectionTypeOf(it.subject.id) != CollectionType.UNKNOWN }
    }
}

/**
 * 将收藏快照中的条目状态与 [top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore] 实时变更合并。
 *
 * 个人状态库中的条目优先级高于快照：非 [CollectionType.UNKNOWN] 会覆盖/新增状态，
 * [CollectionType.UNKNOWN] 表示已取消收藏并会从结果映射中移除。
 *
 * @param snapshotStatuses 来自收藏快照的条目状态映射。
 * @param personalSubjects 来自全局个人状态库的最新条目映射。
 * @return 合并后的不可变收藏状态映射。
 */
internal fun mergeCalendarCollectionStatuses(
    snapshotStatuses: Map<Long, Int>,
    personalSubjects: Map<Long, ComposeSubject>,
): PersistentMap<Long, Int> {
    if (snapshotStatuses.isEmpty() && personalSubjects.isEmpty()) return persistentMapOf()
    val merged = LinkedHashMap<Long, Int>(snapshotStatuses.size + personalSubjects.size)
    snapshotStatuses.forEach { (id, type) ->
        if (id > 0L && type != CollectionType.UNKNOWN) {
            merged[id] = type
        }
    }
    personalSubjects.forEach { (id, subject) ->
        if (id <= 0L) return@forEach
        val type = subject.interest.type
        if (type != CollectionType.UNKNOWN) {
            merged[id] = type
        } else {
            merged.remove(id)
        }
    }
    return merged.toPersistentMap()
}
