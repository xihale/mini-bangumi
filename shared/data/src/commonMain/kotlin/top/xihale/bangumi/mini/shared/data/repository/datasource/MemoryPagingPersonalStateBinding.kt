package top.xihale.bangumi.mini.shared.data.repository.datasource

import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoDisplay
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoInfo
import top.xihale.bangumi.mini.shared.data.model.response.bgm.grouped
import top.xihale.bangumi.mini.shared.data.model.response.bgm.index.ComposeIndex
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.timeline.ComposeTimeline
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

fun MemoryPagingController<ComposeTimeline, Long>.bindTimelinePersonalState(
    scope: CoroutineScope,
    personalStateStore: PersonalStateStore,
): Job = scope.launch {
    launch {
        personalStateStore.onTimelineUpdated.collect { event ->
            replaceById(event.id, event.data)
        }
    }
    launch {
        personalStateStore.onTimelineDeleted.collect { event ->
            removeById(event.id)
        }
    }
}

/**
 * 绑定条目分页控制器的全局更新事件。
 *
 * 当指定 [collectionTypeFilter]（我的收藏列表）时：
 * - 若条目的收藏类型不再匹配当前列表，直接将其移除；
 * - 若条目变更为当前列表类型但尚未存在于当前列表，则触发刷新；
 * - 否则原地更新条目数据。
 *
 * @param scope 绑定的协程作用域
 * @param personalStateStore 全局个人状态存储
 * @param collectionTypeFilter 若为当前登录用户的特定收藏分类列表，则传入该收藏类型
 */
fun MemoryPagingController<ComposeSubjectRelation, Long>.bindSubjectDisplayPersonalState(
    scope: CoroutineScope,
    personalStateStore: PersonalStateStore,
    @CollectionType collectionTypeFilter: Int? = null,
): Job = scope.launch {
    personalStateStore.onSubjectUpdated.collect { event ->
        if (collectionTypeFilter != null && collectionTypeFilter != CollectionType.UNKNOWN) {
            if (event.data.interest.type != collectionTypeFilter) {
                removeById(event.id)
            } else {
                val updated = updateById(event.id) { display -> display.copy(subject = event.data) }
                if (!updated && event.isMutation) refresh()
            }
        } else {
            updateById(event.id) { display -> display.copy(subject = event.data) }
        }
    }
}

fun MemoryPagingController<ComposeSubject, Long>.bindCollectionSubjectPersonalState(
    scope: CoroutineScope,
    personalStateStore: PersonalStateStore,
): Job = scope.launch {
    personalStateStore.onSubjectUpdated.collect { event ->
        val subject = event.data
        updateById(event.id) { current ->
            subject.copy(
                episodes = current.episodes.map { episode ->
                    if (episode.splitter.isNotEmpty()) episode
                    else subject.episodes.find { it.id == episode.id } ?: episode
                }.toImmutableList().grouped()
            )
        }
    }
}

/**
 * 绑定角色/人物分页控制器的全局更新与收藏变更事件。
 *
 * @param scope 绑定的协程作用域
 * @param personalStateStore 全局个人状态存储
 * @param isMyCollection 是否为当前登录用户的角色/人物收藏列表
 */
fun MemoryPagingController<ComposeMonoDisplay, String>.bindMonoDisplayPersonalState(
    scope: CoroutineScope,
    personalStateStore: PersonalStateStore,
    isMyCollection: Boolean = false,
): Job = scope.launch {
    launch {
        personalStateStore.onMonoUpdated.collect { event ->
            updateWhere(predicate = { it.mono.id == event.id }) { display ->
                display.copy(info = display.info.copy(mono = event.data))
            }
        }
    }
    if (isMyCollection) {
        launch {
            personalStateStore.onMonoBookmarkChanged.collect { event ->
                if (!event.bookmarked) {
                    filter { it.mono.id != event.id }
                } else {
                    refresh()
                }
            }
        }
    }
}

fun MemoryPagingController<ComposeMonoInfo, Long>.bindMonoInfoPersonalState(
    scope: CoroutineScope,
    personalStateStore: PersonalStateStore,
): Job = scope.launch {
    personalStateStore.onMonoUpdated.collect { event ->
        updateById(event.id) { info -> info.copy(mono = event.data) }
    }
}

/**
 * 绑定目录列表分页控制器的全局更新与删除事件。
 *
 * @param scope 绑定的协程作用域
 * @param personalStateStore 全局个人状态存储
 */
fun MemoryPagingController<ComposeIndex, Long>.bindIndexPersonalState(
    scope: CoroutineScope,
    personalStateStore: PersonalStateStore,
): Job = scope.launch {
    launch {
        personalStateStore.onIndexUpdated.collect { event ->
            replaceById(event.id, event.data)
        }
    }
    launch {
        personalStateStore.onIndexDeleted.collect { event ->
            removeById(event.id)
        }
    }
}
