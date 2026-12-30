package top.xihale.bangumi.mini.shared.ui.component.dialog.comment

import androidx.compose.ui.text.input.TextFieldValue
import io.github.vinceglb.filekit.PlatformFile
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.data.model.request.list.mono.ListMonoParam
import top.xihale.bangumi.mini.shared.data.model.request.list.mono.ListPersonCastParam
import top.xihale.bangumi.mini.shared.data.model.response.base.ComposeId
import top.xihale.bangumi.mini.shared.data.model.response.base.ComposeSection
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMono
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoDisplay
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoInfo
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoWebInfo
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposePersonPosition
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeUploadImage
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.timeline.ComposeTimeline
import top.xihale.bangumi.mini.shared.data.repository.MonoRepository
import top.xihale.bangumi.mini.shared.data.repository.TimelineRepository
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController
import top.xihale.bangumi.mini.shared.test.fixtures.StubBlogRepository
import top.xihale.bangumi.mini.shared.test.fixtures.StubChoreRepository
import top.xihale.bangumi.mini.shared.test.fixtures.StubIndexRepository
import top.xihale.bangumi.mini.shared.test.fixtures.StubTopicRepository
import top.xihale.bangumi.mini.shared.test.fixtures.awaitCondition
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * [CommentViewModel] 评论发送与图片上传防重入单元测试。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CommentViewModelTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Default)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun onSendCommentIgnoresDuplicateInvocationsWhileInFlight() = runBlocking {
        val gate = CompletableDeferred<Result<ComposeId>>()
        val started = CompletableDeferred<Unit>()
        var submitCalls = 0

        val topicRepo = object : StubTopicRepository() {
            override suspend fun submitSubjectComment(
                topicId: Long,
                content: String,
                turnstile: String,
                replyTo: Long?,
            ): Result<ComposeId> {
                submitCalls += 1
                started.complete(Unit)
                return gate.await()
            }
        }

        val viewModel = CommentViewModel(
            dialogAnchor = CommentDialogAnchor(CommentTarget.Topic(TopicType.TYPE_SUBJECT, 88L)),
            choreRepository = StubChoreRepository(),
            topicRepository = topicRepo,
            monoRepository = UnusedMonoRepository(),
            blogRepository = StubBlogRepository(),
            indexRepository = StubIndexRepository(),
            timelineRepository = UnusedTimelineRepository(),
        )

        viewModel.onEvent(CommentEvent.OnTextChange(TextFieldValue("第一条评论")))
        awaitCondition { viewModel.container.stateFlow.value.comment.text == "第一条评论" }

        viewModel.onEvent(CommentEvent.SendComment("第一条评论"))
        started.await()
        assertTrue(viewModel.container.stateFlow.value.sending)

        // 在途期间重复触发发送应被忽略
        viewModel.onEvent(CommentEvent.SendComment("第一条评论"))
        viewModel.onEvent(CommentEvent.SendComment("第一条评论"))
        delay(50)
        assertEquals(1, submitCalls)

        gate.complete(Result.success(ComposeId(id = 777L)))
        awaitCondition { !viewModel.container.stateFlow.value.sending }

        assertEquals(1, submitCalls)
        assertFalse(viewModel.container.stateFlow.value.sending)
        assertEquals("", viewModel.container.stateFlow.value.comment.text)
    }

    @Test
    fun onImagePickResultIgnoresDuplicateUploadsWhileInFlight() = runBlocking {
        val gate = CompletableDeferred<Result<ComposeUploadImage>>()
        val started = CompletableDeferred<Unit>()
        var uploadCalls = 0

        val choreRepo = object : StubChoreRepository() {
            override suspend fun compressImageAndUpload(file: PlatformFile): Result<ComposeUploadImage> {
                uploadCalls += 1
                started.complete(Unit)
                return gate.await()
            }
        }

        val viewModel = CommentViewModel(
            dialogAnchor = CommentDialogAnchor(CommentTarget.Topic(TopicType.TYPE_SUBJECT, 88L)),
            choreRepository = choreRepo,
            topicRepository = StubTopicRepository(),
            monoRepository = UnusedMonoRepository(),
            blogRepository = StubBlogRepository(),
            indexRepository = StubIndexRepository(),
            timelineRepository = UnusedTimelineRepository(),
        )

        val file = PlatformFile("/tmp/test-image.png")
        viewModel.onEvent(CommentEvent.OnImagePickResult(file))
        started.await()
        assertTrue(viewModel.container.stateFlow.value.sending)

        viewModel.onEvent(CommentEvent.OnImagePickResult(file))
        viewModel.onEvent(CommentEvent.SendComment("尝试发送"))
        delay(50)
        assertEquals(1, uploadCalls)

        gate.complete(Result.success(ComposeUploadImage(thumbUrl = "https://example.com/img.png")))
        awaitCondition { !viewModel.container.stateFlow.value.sending }

        assertEquals(1, uploadCalls)
        assertFalse(viewModel.container.stateFlow.value.sending)
        assertTrue(viewModel.container.stateFlow.value.comment.text.contains("https://example.com/img.png"))
    }

    private class UnusedMonoRepository : MonoRepository {
        override fun fetchMonoListPager(param: ListMonoParam): MemoryPagingController<ComposeMonoDisplay, String> = error("Unused")
        override fun fetchPersonCastPager(param: ListPersonCastParam): MemoryPagingController<ComposeMonoInfo, Long> = error("Unused")
        override suspend fun fetchMonoListByType(param: ListMonoParam, offset: Int, limit: Int): Result<List<ComposeMonoDisplay>> = error("Unused")
        override suspend fun fetchMonoDetail(monoId: Long, @MonoType type: Int): Result<ComposeMono> = error("Unused")
        override suspend fun fetchMonoDetailByWeb(monoId: Long, @MonoType type: Int): Result<ComposeMonoWebInfo> = error("Unused")
        override suspend fun fetchMonoComments(monoId: Long, @MonoType type: Int): Result<List<ComposeReply>> = error("Unused")
        override suspend fun fetchMonoHomepage(): Result<List<ComposeSection<ComposeMonoDisplay>>> = error("Unused")
        override suspend fun fetchCharacterCasts(monoId: Long): Result<List<ComposeMonoInfo>> = error("Unused")
        override suspend fun fetchPersonCast(monoId: Long, limit: Int): Result<List<ComposeMonoInfo>> = error("Unused")
        override suspend fun fetchPersonWorks(monoId: Long, limit: Int): Result<List<ComposeSubjectRelation>> = error("Unused")
        override suspend fun fetchPersonWorkPosition(monoId: Long): Result<List<ComposePersonPosition>> = error("Unused")
        override suspend fun submitMonoComment(@MonoType type: Int, monoId: Long, content: String, turnstile: String, replyTo: Long?): Result<ComposeId> = error("Unused")
    }

    private class UnusedTimelineRepository : TimelineRepository {
        override fun fetchTimelineDisplayPager(target: String, type: Int, username: String): MemoryPagingController<ComposeTimeline, Long> = error("Unused")
        override suspend fun fetchTimelineReplies(timelineId: Long): Result<List<ComposeReply>> = error("Unused")
        override suspend fun submitCreateTimeline(content: String, turnstileToken: String): Result<ComposeId> = error("Unused")
        override suspend fun submitTimelineReply(timelineId: Long, content: String, turnstile: String, replyTo: Long?): Result<ComposeId> = error("Unused")
        override suspend fun submitTimelineReaction(timelineId: Long, value: String?): Result<Unit> = error("Unused")
        override suspend fun submitDeleteTimeline(timelineId: Long): Result<Unit> = error("Unused")
    }
}
