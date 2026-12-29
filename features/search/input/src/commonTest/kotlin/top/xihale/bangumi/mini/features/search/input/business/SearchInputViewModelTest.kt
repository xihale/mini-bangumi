package top.xihale.bangumi.mini.features.search.input.business

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.KSerializer
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.EpisodeType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionSnapshot
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.ListSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectSearchBody
import top.xihale.bangumi.mini.shared.data.model.request.list.tag.ListTagParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeHomeSection
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoDisplay
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposePage
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeParade
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeTag
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectStats
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectWebInfo
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.model.response.db.ComposeDoubanPhoto
import top.xihale.bangumi.mini.shared.data.model.response.db.ComposeDoubanSuggest
import top.xihale.bangumi.mini.shared.data.repository.DatabaseRepository
import top.xihale.bangumi.mini.shared.data.repository.SubjectRepository
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock

/**
 * [SearchInputViewModel] 搜索历史仓储委托与空白输入防抖查库单元测试。
 */
class SearchInputViewModelTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Default)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun blankToBlankQueryChangeSkipsRedundantHistoryRead() = runBlocking {
        val db = RecordingDatabaseRepository(initialHistories = listOf("eva", "clannad"))
        val viewModel = SearchInputViewModel(
            args = Screen.SearchInput(query = ""),
            subjectRepository = StubSubjectRepository(),
            databaseRepository = db,
        )

        // 触发容器初始化并等待首次加载完成
        awaitCondition { viewModel.container.stateFlow.value.data.histories == listOf("eva", "clannad") }
        val initialQueryCount = db.queryCount

        // 空白 -> 空白（如光标移动或输入空格）不应重复查询历史
        viewModel.onEvent(SearchInputEvent.Action.OnQueryChange(TextFieldValue("", TextRange(0))))
        viewModel.onEvent(SearchInputEvent.Action.OnQueryChange(TextFieldValue("   ", TextRange(3))))
        delay(50)
        assertEquals(initialQueryCount, db.queryCount)

        // 输入非空内容再清空，应当触发一次历史刷新
        viewModel.onEvent(SearchInputEvent.Action.OnQueryChange(TextFieldValue("k-on", TextRange(4))))
        awaitCondition { viewModel.container.stateFlow.value.data.query.text == "k-on" }
        assertEquals(initialQueryCount, db.queryCount)

        viewModel.onEvent(SearchInputEvent.Action.OnQueryChange(TextFieldValue("", TextRange(0))))
        awaitCondition { db.queryCount == initialQueryCount + 1 }
        assertEquals(initialQueryCount + 1, db.queryCount)
    }

    @Test
    fun searchDeleteAndClearDelegateToDatabaseRepository() = runBlocking {
        val db = RecordingDatabaseRepository(initialHistories = listOf("eva", "clannad"))
        val viewModel = SearchInputViewModel(
            args = Screen.SearchInput(query = "steins;gate"),
            subjectRepository = StubSubjectRepository(),
            databaseRepository = db,
        )

        awaitCondition { viewModel.container.stateFlow.value.data.histories == listOf("eva", "clannad") }

        viewModel.onEvent(SearchInputEvent.Action.OnDeleteHistory("eva"))
        awaitCondition { viewModel.container.stateFlow.value.data.histories == listOf("clannad") }
        assertEquals(listOf("eva"), db.deletedKeywords)

        viewModel.onEvent(SearchInputEvent.Action.OnClearHistory)
        awaitCondition { viewModel.container.stateFlow.value.data.histories.isEmpty() }
        assertEquals(1, db.clearCount)

        viewModel.onEvent(SearchInputEvent.Action.OnSearch)
        awaitCondition { db.savedKeywords == listOf("steins;gate") }
        assertEquals(listOf("steins;gate"), db.savedKeywords)
    }

    private suspend fun awaitCondition(timeoutMs: Long = 2_000L, predicate: () -> Boolean) {
        val start = Clock.System.now().toEpochMilliseconds()
        while (!predicate()) {
            if (Clock.System.now().toEpochMilliseconds() - start > timeoutMs) {
                error("Condition not met within ${timeoutMs}ms")
            }
            delay(10)
        }
    }

    private class RecordingDatabaseRepository(
        initialHistories: List<String>,
    ) : DatabaseRepository {
        private val histories = initialHistories.toMutableList()
        var queryCount: Int = 0
            private set
        var clearCount: Int = 0
            private set
        val savedKeywords = mutableListOf<String>()
        val deletedKeywords = mutableListOf<String>()

        override suspend fun fetchCurrentUser(): ComposeUser = ComposeUser.Empty
        override suspend fun sendSaveUser(composeUser: ComposeUser) = Unit
        override suspend fun getString(key: String, default: String): String = default
        override suspend fun getBoolean(key: String, default: Boolean): Boolean = default
        override suspend fun getLong(key: String, default: Long): Long = default
        override suspend fun getShort(key: String, default: Short): Short = default
        override suspend fun getInt(key: String, default: Int): Int = default
        override suspend fun getFloat(key: String, default: Float): Float = default
        override suspend fun <T> get(key: String, default: T, deserializable: KSerializer<T>): T = default
        override suspend fun put(key: String, value: String) = Unit
        override suspend fun put(key: String, value: Boolean) = Unit
        override suspend fun put(key: String, value: Long) = Unit
        override suspend fun put(key: String, value: Short) = Unit
        override suspend fun put(key: String, value: Int) = Unit
        override suspend fun put(key: String, value: Float) = Unit
        override suspend fun <T> put(key: String, data: T, serializable: KSerializer<T>) = Unit
        override suspend fun clearSubjectPreviewMappings() = Unit
        override suspend fun deleteExpiredSerializable(expireBeforeMs: Long) = Unit

        override suspend fun querySearchHistory(): List<String> {
            queryCount++
            return histories.toList()
        }

        override suspend fun saveSearchHistory(keyword: String, timestamp: Long) {
            savedKeywords += keyword
            histories.remove(keyword)
            histories.add(0, keyword)
        }

        override suspend fun deleteSearchHistory(keyword: String) {
            deletedKeywords += keyword
            histories.remove(keyword)
        }

        override suspend fun clearSearchHistory() {
            clearCount++
            histories.clear()
        }
    }

    private class StubSubjectRepository : SubjectRepository {
        override fun fetchSearchSuggestion(query: String): Flow<Result<ComposeDoubanSuggest>> =
            flowOf(Result.success(ComposeDoubanSuggest.Empty))

        override fun fetchSubjectPager(param: ListSubjectParam): MemoryPagingController<ComposeSubjectRelation, Long> = error("Unused")
        override fun fetchSubjectCommentPager(subjectId: Long, @CollectionType collectionType: Int): MemoryPagingController<ComposeReply, Long> = error("Unused")
        override fun fetchSubjectTagPager(param: ListTagParam): MemoryPagingController<ComposeTag, String> = error("Unused")
        override suspend fun fetchSubjectPreview(subject: ComposeSubject): Result<ComposeDoubanPhoto> = error("Unused")
        override suspend fun fetchCalendar(): Result<Map<String, List<ComposeHomeSection>>> = error("Unused")
        override suspend fun fetchTrends(@SubjectType type: Int, limit: Int): Result<List<ComposeHomeSection>> = error("Unused")
        override suspend fun fetchSubjectDetail(subjectId: Long): Result<ComposeSubject> = error("Unused")
        override suspend fun fetchSubjectDetailByWeb(subjectId: Long): Result<ComposeSubjectWebInfo> = error("Unused")
        override suspend fun fetchSubjectWebInfoAndTags(subjectId: Long): Result<Pair<ComposeSubjectWebInfo, List<ComposeTag>>> = error("Unused")
        override suspend fun fetchSubjectParade(subjectId: Long): Result<ComposeParade> = error("Unused")
        override suspend fun fetchSubjectEpisode(episodeId: Long): Result<ComposeEpisode> = error("Unused")
        override suspend fun fetchSubjectEpisodes(subjectId: Long, @EpisodeType type: Int?, offset: Int, limit: Int): Result<List<ComposeEpisode>> = error("Unused")
        override suspend fun fetchSubjectAllEpisodes(subjectId: Long, @EpisodeType type: Int?): Result<List<ComposeEpisode>> = error("Unused")
        override suspend fun fetchSubjectEpisodeComments(episodeId: Long): Result<List<ComposeReply>> = error("Unused")
        override suspend fun fetchSubjectStats(id: Long): Result<ComposeSubjectStats> = error("Unused")
        override suspend fun fetchSubjectCharacter(subjectId: Long, type: Int?, offset: Int, limit: Int): Result<List<ComposeMonoDisplay>> = error("Unused")
        override suspend fun fetchSubjectPerson(subjectId: Long, position: Int?, offset: Int, limit: Int): Result<List<ComposeMonoDisplay>> = error("Unused")
        override suspend fun fetchSubjectRelated(subjectId: Long): Result<List<ComposeSubjectRelation>> = error("Unused")
        override suspend fun fetchSubjectList(param: ListSubjectParam, offset: Int, pageSize: Int): Result<List<ComposeSubjectRelation>> = error("Unused")
        override suspend fun fetchMyCollectionSnapshot(@SubjectType subjectType: Int, @CollectionType collectionType: Int, forceRefresh: Boolean): Result<ComposeCollectionSnapshot> = error("Unused")
        override suspend fun fetchUserCollectionSnapshot(username: String, @SubjectType subjectType: Int, @CollectionType collectionType: Int, forceRefresh: Boolean): Result<ComposeCollectionSnapshot> = error("Unused")
        override suspend fun invalidateCollectionSnapshot(username: String, @SubjectType subjectType: Int, @CollectionType collectionType: Int) = error("Unused")
        override suspend fun removeItemFromCollectionSnapshots(username: String, subjectId: Long) = error("Unused")
        override suspend fun fetchSearchSubjects(body: SubjectSearchBody, offset: Int, limit: Int): Result<ComposePage<ComposeSubjectRelation>> = error("Unused")
        override suspend fun fetchMySubjectTags(subjectId: Long): Result<List<ComposeTag>> = error("Unused")
        override suspend fun fetchSearchSubjectTags(query: String, @SubjectType type: Int): Result<List<ComposeTag>> = error("Unused")
        override suspend fun fetchBrowserSubjectTags(@SubjectType type: Int, page: Int): Result<List<ComposeTag>> = error("Unused")
        override suspend fun submitEpisodeCommentReaction(commentId: Long, value: String?): Result<Unit> = error("Unused")
    }
}
