package top.xihale.bangumi.mini.features.subject.page.business

import androidx.paging.PagingConfig
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.list.ListSubjectType
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserCollectionStatusStore
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.ListSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectCollectionBody
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeTag
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController
import top.xihale.bangumi.mini.shared.data.repository.datasource.createMemoryOffsetLimitPagingController
import top.xihale.bangumi.mini.shared.test.fixtures.StubCollectionRepository
import top.xihale.bangumi.mini.shared.test.fixtures.StubSubjectRepository
import top.xihale.bangumi.mini.shared.test.fixtures.TestUserManagerFactory
import top.xihale.bangumi.mini.shared.test.fixtures.awaitCondition
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * 验证 [SubjectPageViewModel] 打开收藏编辑弹窗时不阻塞且不预抓取个人标签，仅在按需请求时调用 `fetchMySubjectTags`。
 */
class SubjectPageViewModelCollectionEditTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun onPrepareEditCollectionOpensDialogWithoutCallingFetchMySubjectTagsAndLoadsLazily() = runBlocking {
        val currentUser = ComposeUser(id = 1L, username = "alice")
        val subjectRepository = RecordingSubjectRepository(
            detail = ComposeSubject(
                id = 42L,
                name = "Frieren",
                tags = persistentListOf(ComposeTag(name = "fantasy", count = 100)),
            ),
            myTags = listOf(ComposeTag(name = "my-fav")),
        )
        val personalStateStore = PersonalStateStore()
        val userManager = TestUserManagerFactory.create(
            user = currentUser,
            personalStateStore = personalStateStore,
        )
        val statusStore = UserCollectionStatusStore(
            subjectRepository = subjectRepository,
            personalStateStore = personalStateStore,
            userManager = userManager,
        )
        val viewModel = SubjectPageViewModel(
            subjectRepository = subjectRepository,
            collectionRepository = StubCollectionRepository(),
            personalStateStore = personalStateStore,
            userManager = userManager,
            userCollectionStatusStore = statusStore,
            param = ListSubjectParam(
                type = ListSubjectType.USER_COLLECTION,
                collection = SubjectCollectionBody(
                    username = "other-user",
                    subjectType = SubjectType.ANIME,
                    collectionType = CollectionType.DOING,
                ),
            ),
        )

        try {
            val sideEffectDeferred = async {
                viewModel.container.sideEffectFlow.first {
                    it is UiSideEffect.Wrapped && it.effect == SubjectPageSideEffect.ShowCollectionDialog
                }
            }

            viewModel.onEvent(SubjectPageEvent.Action.OnPrepareEditCollection(ComposeSubject(id = 42L, name = "Frieren")))
            sideEffectDeferred.await()

            assertEquals(listOf(42L), subjectRepository.fetchDetailCalls)
            assertTrue(
                subjectRepository.fetchMyTagsCalls.isEmpty(),
                "onPrepareEditCollection must not eagerly call fetchMySubjectTags",
            )
            assertEquals(42L, viewModel.container.stateFlow.value.data.editingSubject.id)
            assertTrue(viewModel.container.stateFlow.value.data.myTags.isEmpty())

            // Lazily load personal tags when user requests them.
            viewModel.onEvent(SubjectPageEvent.Action.OnLoadMySubjectTags(42L))
            awaitCondition(pollMs = 20L) {
                viewModel.container.stateFlow.value.data.myTags.map { it.name } == listOf("my-fav")
            }
            assertEquals(listOf(42L), subjectRepository.fetchMyTagsCalls)
        } finally {
            viewModel.container.cancel()
            userManager.cancel()
        }
    }

    private class RecordingSubjectRepository(
        private val detail: ComposeSubject,
        private val myTags: List<ComposeTag>,
    ) : StubSubjectRepository() {
        val fetchDetailCalls = mutableListOf<Long>()
        val fetchMyTagsCalls = mutableListOf<Long>()

        override fun fetchSubjectPager(param: ListSubjectParam): MemoryPagingController<ComposeSubjectRelation, Long> =
            createMemoryOffsetLimitPagingController(
                pagingConfig = PagingConfig(pageSize = 20),
                idSelector = { it.subject.id },
                onLoadData = { emptyList() },
            )

        override suspend fun fetchSubjectDetail(subjectId: Long): Result<ComposeSubject> {
            fetchDetailCalls += subjectId
            return Result.success(detail)
        }

        override suspend fun fetchMySubjectTags(subjectId: Long): Result<List<ComposeTag>> {
            fetchMyTagsCalls += subjectId
            return Result.success(myTags)
        }
    }
}
