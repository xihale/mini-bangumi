package top.xihale.bangumi.mini.shared.data.manager.app

import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionSnapshot
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeAuthToken
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectInterest
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryCacheRepository
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryCookiesStorage
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryDatabaseRepository
import top.xihale.bangumi.mini.shared.test.fixtures.NoOpMultiLevelCache
import top.xihale.bangumi.mini.shared.test.fixtures.StubSubjectRepository
import top.xihale.bangumi.mini.shared.test.fixtures.StubUserRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * [UserCollectionStatusStore] 快照懒加载、个人状态合入、单飞去重与会话切换清理单元测试。
 */
class UserCollectionStatusStoreTest {

    @Test
    fun hydrateLoadsSnapshotsAcrossSubjectTypesAndSkipsInvalidEntries() = runBlocking {
        val harness = createHarness(
            initialUser = userA,
            snapshotHandler = { subjectType, _, _ ->
                when (subjectType) {
                    SubjectType.ANIME -> Result.success(
                        snapshotOf(
                            username = userA.username,
                            subjectType = SubjectType.ANIME,
                            items = listOf(
                                subject(id = 101L, subjectType = SubjectType.ANIME, collectionType = CollectionType.DOING),
                                subject(id = 102L, subjectType = SubjectType.ANIME, collectionType = CollectionType.DONE),
                                subject(id = 103L, subjectType = SubjectType.ANIME, collectionType = CollectionType.UNKNOWN),
                                subject(id = 0L, subjectType = SubjectType.ANIME, collectionType = CollectionType.WISH),
                            ),
                        )
                    )
                    SubjectType.BOOK -> Result.success(
                        snapshotOf(
                            username = userA.username,
                            subjectType = SubjectType.BOOK,
                            items = listOf(
                                subject(id = 201L, subjectType = SubjectType.BOOK, collectionType = CollectionType.WISH),
                            ),
                        )
                    )
                    else -> Result.success(snapshotOf(userA.username, subjectType, emptyList()))
                }
            },
        )
        try {
            harness.store.hydrate(SubjectType.ANIME)
            assertEquals(
                mapOf(101L to CollectionType.DOING, 102L to CollectionType.DONE),
                harness.store.statusMap.value,
            )

            harness.store.hydrate(SubjectType.BOOK)
            assertEquals(
                mapOf(
                    101L to CollectionType.DOING,
                    102L to CollectionType.DONE,
                    201L to CollectionType.WISH,
                ),
                harness.store.statusMap.value,
            )
            assertEquals(listOf(SubjectType.ANIME, SubjectType.BOOK), harness.requestedSubjectTypes)
        } finally {
            harness.close()
        }
    }

    @Test
    fun guestSessionSkipsSnapshotRequestsAndKeepsStatusMapEmpty() = runBlocking {
        val harness = createHarness(
            initialUser = ComposeUser.Empty,
            snapshotHandler = { _, _, _ ->
                error("Guest mode must not call fetchMyCollectionSnapshot")
            },
        )
        try {
            harness.store.ensureHydrated(SubjectType.ANIME)
            harness.store.hydrate(SubjectType.UNKNOWN)
            yield()

            assertTrue(harness.store.statusMap.value.isEmpty())
            assertTrue(harness.requestedSubjectTypes.isEmpty())
        } finally {
            harness.close()
        }
    }

    @Test
    fun personalStateUpdatesOverrideAndRemoveSnapshotStatusesImmediately() = runBlocking {
        val harness = createHarness(
            initialUser = userA,
            snapshotHandler = { subjectType, _, _ ->
                Result.success(
                    snapshotOf(
                        username = userA.username,
                        subjectType = subjectType,
                        items = listOf(
                            subject(id = 10L, collectionType = CollectionType.WISH),
                            subject(id = 20L, collectionType = CollectionType.DOING),
                        ),
                    )
                )
            },
        )
        try {
            harness.store.hydrate(SubjectType.ANIME)
            assertEquals(CollectionType.WISH, harness.store.statusMap.value[10L])
            assertEquals(CollectionType.DOING, harness.store.statusMap.value[20L])

            // 修改已收藏状态 (WISH -> DONE)
            harness.personalStateStore.emitSubjectUpdated(
                id = 10L,
                data = subject(id = 10L, collectionType = CollectionType.DONE),
                isMutation = true,
            )
            // 取消收藏 (DOING -> UNKNOWN)
            harness.personalStateStore.emitSubjectUpdated(
                id = 20L,
                data = subject(id = 20L, collectionType = CollectionType.UNKNOWN),
                isMutation = true,
            )
            // 新增未在快照中的收藏
            harness.personalStateStore.emitSubjectUpdated(
                id = 30L,
                data = subject(id = 30L, collectionType = CollectionType.ASIDE),
                isMutation = true,
            )
            yield()

            val statuses = harness.store.statusMap.value
            assertEquals(CollectionType.DONE, statuses[10L])
            assertFalse(statuses.containsKey(20L))
            assertEquals(CollectionType.ASIDE, statuses[30L])

            // 即使旧快照再次合入，活跃的个人覆盖与删除依然保持优先
            harness.store.hydrate(SubjectType.ANIME)
            val afterRehydrate = harness.store.statusMap.value
            assertEquals(CollectionType.DONE, afterRehydrate[10L])
            assertFalse(afterRehydrate.containsKey(20L))
            assertEquals(CollectionType.ASIDE, afterRehydrate[30L])
        } finally {
            harness.close()
        }
    }

    @Test
    fun concurrentHydrationDeduplicatesSameSubjectTypeAndAllowsDifferentTypesInParallel() = runBlocking {
        val animeGate = CompletableDeferred<Unit>()
        val bookGate = CompletableDeferred<Unit>()
        val animeStarted = CompletableDeferred<Unit>()
        val bookStarted = CompletableDeferred<Unit>()

        val harness = createHarness(
            initialUser = userA,
            snapshotHandler = { subjectType, _, _ ->
                when (subjectType) {
                    SubjectType.ANIME -> {
                        animeStarted.complete(Unit)
                        animeGate.await()
                        Result.success(
                            snapshotOf(
                                username = userA.username,
                                subjectType = SubjectType.ANIME,
                                items = listOf(subject(id = 1L, subjectType = SubjectType.ANIME, collectionType = CollectionType.DOING)),
                            )
                        )
                    }
                    SubjectType.BOOK -> {
                        bookStarted.complete(Unit)
                        bookGate.await()
                        Result.success(
                            snapshotOf(
                                username = userA.username,
                                subjectType = SubjectType.BOOK,
                                items = listOf(subject(id = 2L, subjectType = SubjectType.BOOK, collectionType = CollectionType.DONE)),
                            )
                        )
                    }
                    else -> Result.success(snapshotOf(userA.username, subjectType, emptyList()))
                }
            },
        )
        try {
            val animeJob1 = async { harness.store.hydrate(SubjectType.ANIME) }
            val animeJob2 = async { harness.store.hydrate(SubjectType.ANIME) }
            val bookJob = async { harness.store.hydrate(SubjectType.BOOK) }

            animeStarted.await()
            bookStarted.await()
            animeGate.complete(Unit)
            bookGate.complete(Unit)
            awaitAll(animeJob1, animeJob2, bookJob)

            assertEquals(1, harness.requestedSubjectTypes.count { it == SubjectType.ANIME })
            assertEquals(1, harness.requestedSubjectTypes.count { it == SubjectType.BOOK })
            assertEquals(
                mapOf(1L to CollectionType.DOING, 2L to CollectionType.DONE),
                harness.store.statusMap.value,
            )
        } finally {
            harness.close()
        }
    }

    @Test
    fun logoutAndAccountSwitchClearCachedStatusesAndDiscardStaleInFlightSnapshot() = runBlocking {
        val accountAGate = CompletableDeferred<Unit>()
        val accountAStarted = CompletableDeferred<Unit>()
        var currentFetchUser = userA.username

        val harness = createHarness(
            initialUser = userA,
            snapshotHandler = { subjectType, _, _ ->
                if (currentFetchUser == userA.username && !accountAStarted.isCompleted) {
                    accountAStarted.complete(Unit)
                    accountAGate.await()
                    Result.success(
                        snapshotOf(
                            username = userA.username,
                            subjectType = subjectType,
                            items = listOf(subject(id = 901L, collectionType = CollectionType.DOING)),
                        )
                    )
                } else {
                    Result.success(
                        snapshotOf(
                            username = userB.username,
                            subjectType = subjectType,
                            items = listOf(subject(id = 902L, collectionType = CollectionType.WISH)),
                        )
                    )
                }
            },
        )
        try {
            // 先通过个人状态写入一条账号 A 的记录，并启动一条在途快照请求
            harness.personalStateStore.emitSubjectUpdated(
                id = 900L,
                data = subject(id = 900L, collectionType = CollectionType.DONE),
                isMutation = true,
            )
            yield()
            assertEquals(CollectionType.DONE, harness.store.statusMap.value[900L])

            val staleJob = async { harness.store.hydrate(SubjectType.ANIME) }
            accountAStarted.await()

            // 退出登录应立即清空状态映射
            harness.userManager.logout()
            yield()
            assertTrue(harness.store.statusMap.value.isEmpty())

            // 放行旧账号在途快照，确认不会污染登出后的状态
            accountAGate.complete(Unit)
            staleJob.await()
            yield()
            assertTrue(harness.store.statusMap.value.isEmpty())

            // 切换登录账号 B 并懒加载，仅展示账号 B 的收藏状态
            currentFetchUser = userB.username
            harness.userManager.login(userB, activeToken)
            yield()
            assertTrue(harness.store.statusMap.value.isEmpty())

            harness.store.hydrate(SubjectType.ANIME)
            assertEquals(mapOf(902L to CollectionType.WISH), harness.store.statusMap.value)
        } finally {
            harness.close()
        }
    }

    private fun createHarness(
        initialUser: ComposeUser,
        snapshotHandler: suspend (subjectType: Int, collectionType: Int, forceRefresh: Boolean) -> Result<ComposeCollectionSnapshot>,
    ): Harness {
        val cacheRepository = InMemoryCacheRepository()
        val databaseRepository = InMemoryDatabaseRepository(currentUser = initialUser)
        val preferenceStore = PreferenceStore(cacheRepository, databaseRepository).apply {
            userInfo = initialUser
            userToken = if (initialUser != ComposeUser.Empty) activeToken else ComposeAuthToken.Empty
        }
        val personalStateStore = PersonalStateStore()
        val userManager = UserManager(
            userRepository = StubUserRepository(),
            preferenceStore = preferenceStore,
            cookieStorage = InMemoryCookiesStorage(),
            multiLevelCache = NoOpMultiLevelCache(),
            personalStateStore = personalStateStore,
        )
        val requestedSubjectTypes = mutableListOf<Int>()
        val subjectRepository = object : StubSubjectRepository() {
            override suspend fun fetchMyCollectionSnapshot(
                @SubjectType subjectType: Int,
                @CollectionType collectionType: Int,
                forceRefresh: Boolean,
            ): Result<ComposeCollectionSnapshot> {
                requestedSubjectTypes.add(subjectType)
                return snapshotHandler(subjectType, collectionType, forceRefresh)
            }
        }
        val storeScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val store = UserCollectionStatusStore(
            subjectRepository = subjectRepository,
            personalStateStore = personalStateStore,
            userManager = userManager,
            scope = storeScope,
        )
        return Harness(
            store = store,
            userManager = userManager,
            personalStateStore = personalStateStore,
            requestedSubjectTypes = requestedSubjectTypes,
            storeScope = storeScope,
        )
    }

    private data class Harness(
        val store: UserCollectionStatusStore,
        val userManager: UserManager,
        val personalStateStore: PersonalStateStore,
        val requestedSubjectTypes: MutableList<Int>,
        val storeScope: CoroutineScope,
    ) {
        fun close() {
            storeScope.cancel()
            userManager.cancel()
        }
    }

    private fun subject(
        id: Long,
        @SubjectType subjectType: Int = SubjectType.ANIME,
        @CollectionType collectionType: Int,
    ): ComposeSubject = ComposeSubject(
        id = id,
        type = subjectType,
        interest = ComposeSubjectInterest(type = collectionType),
    )

    private fun snapshotOf(
        username: String,
        @SubjectType subjectType: Int,
        items: List<ComposeSubject>,
    ): ComposeCollectionSnapshot = ComposeCollectionSnapshot(
        username = username,
        subjectType = subjectType,
        collectionType = CollectionType.UNKNOWN,
        items = items.toImmutableList(),
        totalCount = items.size,
        lastSyncedAtMs = 1_000L,
        isPartial = false,
    )

    private companion object {
        val userA = ComposeUser(
            id = 1L,
            username = "alice",
            nickname = "Alice",
            updateAt = 1_000L,
        )
        val userB = ComposeUser(
            id = 2L,
            username = "bob",
            nickname = "Bob",
            updateAt = 2_000L,
        )
        val activeToken = ComposeAuthToken(
            accessToken = "token",
            refreshToken = "refresh",
            expiresIn = 3600L,
            saveAt = 1_000L,
        )
    }
}
