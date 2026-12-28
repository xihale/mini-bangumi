package top.xihale.bangumi.mini.shared.data

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.style.TextDecoration
import kotlinx.collections.immutable.persistentListOf
import top.xihale.bangumi.mini.shared.core.types.TimelineSubjectAction
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.timeline.ComposeTimelineSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.timeline.buildTimelineTitle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull

class ComposeTimelineSubjectTitleTest {

    private val subjectA = ComposeSubject(id = 1L, name = "Original A", nameCn = "条目A")
    private val subjectB = ComposeSubject(id = 2L, name = "Subject B", nameCn = "")
    private val subjectC = ComposeSubject(id = 3L, name = "Original C", nameCn = "条目C")

    @Test
    fun buildTimelineTitle_formatsAllActionLabelsForSingleAndBatch() {
        val cases = listOf(
            Triple(TimelineSubjectAction.WISH_READ, "想读", "本书"),
            Triple(TimelineSubjectAction.WISH_WATCH, "想看", "部番组"),
            Triple(TimelineSubjectAction.WISH_LISTEN, "想听", "张音乐"),
            Triple(TimelineSubjectAction.WISH_PLAY, "想玩", "部游戏"),
            Triple(TimelineSubjectAction.DONE_READ, "读过", "本书"),
            Triple(TimelineSubjectAction.DONE_WATCH, "看过", "部番组"),
            Triple(TimelineSubjectAction.DONE_LISTEN, "听过", "张音乐"),
            Triple(TimelineSubjectAction.DONE_PLAY, "玩过", "部游戏"),
            Triple(TimelineSubjectAction.DOING_READ, "在读", "本书"),
            Triple(TimelineSubjectAction.DOING_WATCH, "在看", "部番组"),
            Triple(TimelineSubjectAction.DOING_LISTEN, "在听", "张音乐"),
            Triple(TimelineSubjectAction.DOING_PLAY, "在玩", "部游戏"),
            Triple(TimelineSubjectAction.ON_HOLD, "搁置了", "个条目"),
            Triple(TimelineSubjectAction.DROPPED, "抛弃了", "个条目"),
            Triple(-1, "收藏了", "个条目"),
        )

        val singleList = persistentListOf(ComposeTimelineSubject(subject = subjectA))
        val batchList = persistentListOf(
            ComposeTimelineSubject(subject = subjectA),
            ComposeTimelineSubject(subject = subjectB),
        )

        cases.forEach { (action, verb, unit) ->
            val singleTitle = singleList.buildTimelineTitle(
                action = action,
                batch = false,
                highlightColor = Color.Blue,
            )
            assertEquals("$verb 条目A", singleTitle.text, "Single mismatch for action=$action")

            val batchTitle = batchList.buildTimelineTitle(
                action = action,
                batch = true,
                highlightColor = Color.Blue,
            )
            assertEquals(
                "$verb 条目A、Subject B 等2$unit",
                batchTitle.text,
                "Batch mismatch for action=$action",
            )
        }
    }

    @Test
    fun buildTimelineTitle_joinsMultipleItemsWithSeparatorAndPreservesClickLinks() {
        val subjects = persistentListOf(
            ComposeTimelineSubject(subject = subjectA),
            ComposeTimelineSubject(subject = subjectB),
            ComposeTimelineSubject(subject = subjectC),
        )
        val clickedSubjects = mutableListOf<ComposeSubject>()
        val highlight = Color.Red

        val singleTitle = subjects.buildTimelineTitle(
            action = TimelineSubjectAction.DONE_WATCH,
            batch = false,
            highlightColor = highlight,
            onSubjectClickListener = { clickedSubjects.add(it) },
        )

        assertEquals("看过 条目A、Subject B、条目C", singleTitle.text)

        val links = singleTitle.getLinkAnnotations(0, singleTitle.length)
        assertEquals(3, links.size)

        val expectedRanges = listOf(
            Triple("条目A", 3, 6),
            Triple("Subject B", 7, 16),
            Triple("条目C", 17, 20),
        )

        links.forEachIndexed { index, range ->
            val (expectedText, expectedStart, expectedEnd) = expectedRanges[index]
            assertEquals(expectedStart, range.start)
            assertEquals(expectedEnd, range.end)
            assertEquals(expectedText, singleTitle.text.substring(range.start, range.end))

            val clickable = assertIs<LinkAnnotation.Clickable>(range.item)
            assertEquals(expectedText, clickable.tag)
            assertEquals(
                SpanStyle(color = highlight, textDecoration = TextDecoration.Underline),
                clickable.styles?.style,
            )

            val listener = assertNotNull(clickable.linkInteractionListener)
            listener.onClick(clickable)
        }

        assertEquals(listOf(subjectA, subjectB, subjectC), clickedSubjects)
    }

    @Test
    fun buildTimelineTitle_preservesEmptyListBehaviorForSingleAndBatch() {
        val emptyList = persistentListOf<ComposeTimelineSubject>()

        val singleEmpty = emptyList.buildTimelineTitle(
            action = TimelineSubjectAction.WISH_READ,
            batch = false,
            highlightColor = Color.Blue,
        )
        assertEquals("想读 ", singleEmpty.text)
        assertEquals(0, singleEmpty.getLinkAnnotations(0, singleEmpty.length).size)

        val batchEmpty = emptyList.buildTimelineTitle(
            action = TimelineSubjectAction.WISH_READ,
            batch = true,
            highlightColor = Color.Blue,
        )
        assertEquals("想读  等0本书", batchEmpty.text)
        assertEquals(0, batchEmpty.getLinkAnnotations(0, batchEmpty.length).size)

        val unknownBatchEmpty = emptyList.buildTimelineTitle(
            action = 999,
            batch = true,
            highlightColor = Color.Blue,
        )
        assertEquals("收藏了  等0个条目", unknownBatchEmpty.text)
    }
}
