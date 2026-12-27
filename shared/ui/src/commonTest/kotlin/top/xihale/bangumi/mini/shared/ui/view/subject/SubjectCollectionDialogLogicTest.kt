package top.xihale.bangumi.mini.shared.ui.view.subject

import kotlinx.collections.immutable.persistentListOf
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.ScoreStarType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SubjectCollectionDialogLogicTest {

    @Test
    fun parseCollectionTagsSplitsWhitespaceAndDeduplicates() {
        assertEquals(emptyList(), parseCollectionTags(""))
        assertEquals(emptyList(), parseCollectionTags("   \t\n  "))
        assertEquals(
            listOf("科幻", "原创", "动画"),
            parseCollectionTags("  科幻   原创\t动画 科幻  "),
        )
    }

    @Test
    fun toggleCollectionTagMatchesExactTokensWithoutSubstringCollision() {
        // 已选 "日本动画" 时点击 "动画"，不应因包含子串而被误判为已选
        val added = toggleCollectionTag(raw = "日本动画", tagName = "动画")
        assertFalse(added.limitReached)
        assertEquals("日本动画 动画", added.text)

        // 再次点击 "动画" 仅移除精确的 "动画"，保留 "日本动画"
        val removed = toggleCollectionTag(raw = added.text, tagName = "动画")
        assertFalse(removed.limitReached)
        assertEquals("日本动画", removed.text)
    }

    @Test
    fun toggleCollectionTagEnforcesLimitWhileAllowingRemoval() {
        val tenTags = (1..SUBJECT_TAG_MAX_COUNT).joinToString(" ") { "tag$it" }

        // 已达 10 个上限时点击新标签应阻止添加并提示达到上限
        val blocked = toggleCollectionTag(raw = tenTags, tagName = "tag11")
        assertTrue(blocked.limitReached)
        assertEquals(tenTags, blocked.text)

        // 已达上限时点击已有标签仍应允许移除
        val removed = toggleCollectionTag(raw = tenTags, tagName = "tag5")
        assertFalse(removed.limitReached)
        assertEquals(SUBJECT_TAG_MAX_COUNT - 1, parseCollectionTags(removed.text).size)
        assertFalse("tag5" in parseCollectionTags(removed.text))
    }

    @Test
    fun buildCollectionSubjectParamEmitsExplicitEmptyValues() {
        val param = buildCollectionSubjectParam(
            type = CollectionType.DONE,
            rate = ScoreStarType.TYPE_0,
            comment = "   ",
            isPrivate = false,
            rawTags = "  ",
        )

        assertEquals(CollectionType.DONE, param.type)
        assertEquals(ScoreStarType.TYPE_0, param.rate)
        assertEquals("", param.comment)
        assertEquals(false, param.isPrivate)
        assertEquals(persistentListOf(), param.tags)
    }

    @Test
    fun buildCollectionSubjectParamResetsRateToZeroForWishStatus() {
        val param = buildCollectionSubjectParam(
            type = CollectionType.WISH,
            rate = ScoreStarType.TYPE_8,
            comment = "期待播出",
            isPrivate = true,
            rawTags = "新作 期待",
        )

        assertEquals(CollectionType.WISH, param.type)
        assertEquals(ScoreStarType.TYPE_0, param.rate)
        assertEquals("期待播出", param.comment)
        assertEquals(true, param.isPrivate)
        assertEquals(persistentListOf("新作", "期待"), param.tags)
    }

    @Test
    fun buildCollectionSubjectParamCapsTagsAtMaxCount() {
        val twelveTags = (1..12).joinToString(" ") { "t$it" }
        val param = buildCollectionSubjectParam(
            type = CollectionType.DOING,
            rate = ScoreStarType.TYPE_7,
            comment = "不错",
            isPrivate = false,
            rawTags = twelveTags,
        )

        assertEquals(SUBJECT_TAG_MAX_COUNT, param.tags?.size)
        assertEquals((1..SUBJECT_TAG_MAX_COUNT).map { "t$it" }, param.tags?.toList())
    }
}
