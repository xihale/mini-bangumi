package top.xihale.bangumi.mini.shared.data.manager.app

import androidx.compose.runtime.Stable
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.data.cache.SingleFlight
import top.xihale.bangumi.mini.shared.data.repository.SubjectRepository

/**
 * 全局共享的响应式个人收藏状态索引，面向搜索结果、条目浏览等发现页提供实时收藏状态查询。
 *
 * 按需通过 [SubjectRepository.fetchMyCollectionSnapshot] 懒加载当前登录用户的收藏快照，
 * 订阅 [PersonalStateStore.onSubjectUpdated] 即时合入新增、变更与取消收藏操作，
 * 并监听 [UserManager.notification] 在登出或切换账号时立刻清空缓存避免跨账号状态泄漏。
 *
 * @param subjectRepository 条目数据仓储，用于复用收藏快照缓存、单飞去重与增量同步
 * @param personalStateStore 全局个人状态存储，用于订阅实时条目收藏变更
 * @param userManager 用户会话管理器，用于判断登录态并响应会话切换
 * @param scope 驱动后台监听与异步拉取的协程作用域
 */
@Stable
class UserCollectionStatusStore(
    private val subjectRepository: SubjectRepository,
    private val personalStateStore: PersonalStateStore,
    private val userManager: UserManager,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {
    private val stateMutex = Mutex()
    private val singleFlight = SingleFlight(scope = scope)

    private var activeUserKey: String? = currentUserKey()
    private var sessionGeneration: Long = 0L
    private val snapshotStatusesByType = LinkedHashMap<Int, Map<Long, Int>>()
    private val personalOverrides = LinkedHashMap<Long, Int>()

    private val _statusMap = MutableStateFlow<PersistentMap<Long, Int>>(persistentMapOf())

    /**
     * 当前登录用户的条目收藏状态映射表（`subjectId -> @CollectionType`）。
     *
     * 未登录或未收藏的条目不会出现在该映射中。
     */
    val statusMap: StateFlow<PersistentMap<Long, Int>> = _statusMap.asStateFlow()

    init {
        if (activeUserKey != null) {
            seedPersonalOverridesLocked()
            rebuildStatusMapLocked()
        }
        observePersonalSubjectUpdates()
        observeUserSessionChanges()
    }

    /**
     * 在后台异步触发指定条目类型的收藏状态懒加载，不阻塞调用方首帧渲染。
     *
     * 访客模式或未登录会话直接跳过，不产生任何网络请求。
     *
     * @param subjectType 条目类型，取值见 [SubjectType]；传 [SubjectType.UNKNOWN] 表示全类型快照
     * @param forceRefresh 是否跳过增量缓存强制全量刷新
     */
    fun ensureHydrated(
        @SubjectType subjectType: Int = SubjectType.UNKNOWN,
        forceRefresh: Boolean = false,
    ) {
        if (currentUserKey() == null) return
        scope.launch {
            hydrate(subjectType = subjectType, forceRefresh = forceRefresh)
        }
    }

    /**
     * 挂起执行指定条目类型的个人收藏快照拉取并合入 [statusMap]。
     *
     * 同一用户与会话代次下对同一 [subjectType] 的并发调用会通过单飞去重合并为一次仓储请求。
     *
     * @param subjectType 条目类型，取值见 [SubjectType]；传 [SubjectType.UNKNOWN] 表示全类型快照
     * @param forceRefresh 是否跳过增量缓存强制全量刷新
     */
    suspend fun hydrate(
        @SubjectType subjectType: Int = SubjectType.UNKNOWN,
        forceRefresh: Boolean = false,
    ) {
        val expectedUserKey = currentUserKey() ?: return
        val expectedGeneration = stateMutex.withLock {
            if (activeUserKey != expectedUserKey) {
                resetForSessionLocked(expectedUserKey)
            }
            sessionGeneration
        }

        val flightKey = "$expectedUserKey:$expectedGeneration:$subjectType:$forceRefresh"
        val snapshotResult = singleFlight.execute(flightKey) {
            subjectRepository.fetchMyCollectionSnapshot(
                subjectType = subjectType,
                collectionType = CollectionType.UNKNOWN,
                forceRefresh = forceRefresh,
            )
        }

        val snapshot = snapshotResult.getOrNull() ?: return
        val nextSnapshotStatuses = buildMap<Long, Int>(snapshot.items.size) {
            snapshot.items.forEach { subject ->
                if (subject.id > 0L && subject.interest.type != CollectionType.UNKNOWN) {
                    put(subject.id, subject.interest.type)
                }
            }
        }

        stateMutex.withLock {
            if (currentUserKey() != expectedUserKey || sessionGeneration != expectedGeneration) {
                return@withLock
            }
            snapshotStatusesByType[subjectType] = nextSnapshotStatuses
            rebuildStatusMapLocked()
        }
    }

    private fun observePersonalSubjectUpdates() {
        scope.launch {
            personalStateStore.onSubjectUpdated.collect { event ->
                if (event.id <= 0L) return@collect
                stateMutex.withLock {
                    val currentUser = currentUserKey()
                    if (currentUser == null) {
                        if (activeUserKey != null) {
                            resetForSessionLocked(null)
                        }
                        return@withLock
                    }
                    if (activeUserKey != currentUser) {
                        resetForSessionLocked(currentUser)
                    }
                    personalOverrides[event.id] = event.data.interest.type
                    rebuildStatusMapLocked()
                }
            }
        }
    }

    private fun observeUserSessionChanges() {
        scope.launch {
            userManager.notification.collect {
                val nextUserKey = currentUserKey()
                stateMutex.withLock {
                    if (nextUserKey == activeUserKey) return@withLock
                    resetForSessionLocked(nextUserKey)
                }
            }
        }
    }

    private fun resetForSessionLocked(nextUserKey: String?) {
        activeUserKey = nextUserKey
        sessionGeneration += 1L
        snapshotStatusesByType.clear()
        personalOverrides.clear()
        if (nextUserKey != null) {
            seedPersonalOverridesLocked()
        }
        rebuildStatusMapLocked()
    }

    private fun seedPersonalOverridesLocked() {
        personalStateStore.state.value.subjects.forEach { (subjectId, subject) ->
            if (subjectId > 0L) {
                personalOverrides[subjectId] = subject.interest.type
            }
        }
    }

    private fun rebuildStatusMapLocked() {
        if (activeUserKey == null) {
            if (_statusMap.value.isNotEmpty()) {
                _statusMap.value = persistentMapOf()
            }
            return
        }

        val merged = LinkedHashMap<Long, Int>()
        snapshotStatusesByType[SubjectType.UNKNOWN]?.let { merged.putAll(it) }
        snapshotStatusesByType.forEach { (type, statuses) ->
            if (type != SubjectType.UNKNOWN) {
                merged.putAll(statuses)
            }
        }
        personalOverrides.forEach { (subjectId, collectionType) ->
            if (subjectId <= 0L) return@forEach
            if (collectionType != CollectionType.UNKNOWN) {
                merged[subjectId] = collectionType
            } else {
                merged.remove(subjectId)
            }
        }

        val next = merged.toPersistentMap()
        if (_statusMap.value != next) {
            _statusMap.value = next
        }
    }

    private fun currentUserKey(): String? {
        if (!userManager.isLogin) return null
        return userManager.userInfo.username.takeIf { it.isNotBlank() }
    }
}
