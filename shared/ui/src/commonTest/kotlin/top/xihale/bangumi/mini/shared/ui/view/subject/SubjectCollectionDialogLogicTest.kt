package top.xihale.bangumi.mini.shared.ui.view.subject

import kotlinx.collections.immutable.persistentListOf
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.ScoreStarType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectProgressParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectInterest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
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

    @Test
    fun clampBookProgressRespectsKnownAndUnknownTotals() {
        assertEquals(0, clampBookProgress(target = -5, total = 120))
        assertEquals(42, clampBookProgress(target = 42, total = 120))
        assertEquals(120, clampBookProgress(target = 999, total = 120))

        // total == 0 表示连载中或未知总数，允许任意非负整数
        assertEquals(0, clampBookProgress(target = -1, total = 0))
        assertEquals(0, clampBookProgress(target = 0, total = 0))
        assertEquals(350, clampBookProgress(target = 350, total = 0))
    }

    @Test
    fun buildBookSlideOptionsHandlesKnownCapCompletedAndUnknownTotal() {
        // 剩余不足 10 时按剩余数量生成逆序列表
        assertEquals(
            listOf(12, 11, 10),
            buildBookSlideOptions(status = 9, total = 12).map { it.value },
        )

        // 剩余超过 10 时最多生成 10 项
        assertEquals(
            (52 downTo 43).toList(),
            buildBookSlideOptions(status = 42, total = 120).map { it.value },
        )

        // 已达总数时返回空列表
        assertEquals(
            emptyList(),
            buildBookSlideOptions(status = 12, total = 12).map { it.value },
        )

        // 总数未知（0）时默认生成 5 个连续步进项
        assertEquals(
            listOf(10, 9, 8, 7, 6),
            buildBookSlideOptions(status = 5, total = 0).map { it.value },
        )
    }

    @Test
    fun parseBookProgressInputFiltersNonDigitsAndClampsSafely() {
        assertEquals(0, parseBookProgressInput(raw = "", total = 120))
        assertEquals(0, parseBookProgressInput(raw = "abc", total = 120))
        assertEquals(42, parseBookProgressInput(raw = "4a2", total = 120))
        assertEquals(120, parseBookProgressInput(raw = "999999999999999", total = 120))
        assertEquals(Int.MAX_VALUE, parseBookProgressInput(raw = "999999999999999", total = 0))
    }

    @Test
    fun buildCollectionBookProgressParamGuardsTypeStatusAndDiffs() {
        // 非书籍条目不生成进度参数
        assertNull(
            buildCollectionBookProgressParam(
                subjectType = SubjectType.ANIME,
                selectedType = CollectionType.DOING,
                initialEpStatus = 0,
                initialVolStatus = 0,
                epStatus = 5,
                volStatus = 1,
                totalEps = 12,
                totalVolumes = 0,
            )
        )

        // WISH 与 UNKNOWN 状态不生成进度参数
        assertNull(
            buildCollectionBookProgressParam(
                subjectType = SubjectType.BOOK,
                selectedType = CollectionType.WISH,
                initialEpStatus = 0,
                initialVolStatus = 0,
                epStatus = 5,
                volStatus = 1,
                totalEps = 120,
                totalVolumes = 12,
            )
        )
        assertNull(
            buildCollectionBookProgressParam(
                subjectType = SubjectType.BOOK,
                selectedType = CollectionType.UNKNOWN,
                initialEpStatus = 0,
                initialVolStatus = 0,
                epStatus = 5,
                volStatus = 1,
                totalEps = 120,
                totalVolumes = 12,
            )
        )

        // 未变化时返回 null
        assertNull(
            buildCollectionBookProgressParam(
                subjectType = SubjectType.BOOK,
                selectedType = CollectionType.DOING,
                initialEpStatus = 42,
                initialVolStatus = 5,
                epStatus = 42,
                volStatus = 5,
                totalEps = 120,
                totalVolumes = 12,
            )
        )

        // 仅修改章节时仅填充 epStatus
        assertEquals(
            CollectionSubjectProgressParam(epStatus = 45, volStatus = null),
            buildCollectionBookProgressParam(
                subjectType = SubjectType.BOOK,
                selectedType = CollectionType.DOING,
                initialEpStatus = 42,
                initialVolStatus = 5,
                epStatus = 45,
                volStatus = 5,
                totalEps = 120,
                totalVolumes = 12,
            )
        )

        // 同时修改且超限时自动裁剪至上限
        assertEquals(
            CollectionSubjectProgressParam(epStatus = 120, volStatus = 12),
            buildCollectionBookProgressParam(
                subjectType = SubjectType.BOOK,
                selectedType = CollectionType.DONE,
                initialEpStatus = 42,
                initialVolStatus = 5,
                epStatus = 999,
                volStatus = 99,
                totalEps = 120,
                totalVolumes = 12,
            )
        )

        // total == 0 时允许超过 0 的任意非负整数
        assertEquals(
            CollectionSubjectProgressParam(epStatus = 200, volStatus = 18),
            buildCollectionBookProgressParam(
                subjectType = SubjectType.BOOK,
                selectedType = CollectionType.DOING,
                initialEpStatus = 0,
                initialVolStatus = 0,
                epStatus = 200,
                volStatus = 18,
                totalEps = 0,
                totalVolumes = 0,
            )
        )
    }

    @Test
    fun hasUnsavedCollectionChanges_returnsFalseWhenMatchingInitialInterest() {
        val initial = ComposeSubjectInterest(
            type = CollectionType.DOING,
            rate = ScoreStarType.TYPE_8,
            comment = "制作精良",
            tags = persistentListOf("科幻", "原创"),
            isPrivate = true,
            epStatus = 12,
            volStatus = 3,
        )

        assertFalse(
            hasUnsavedCollectionChanges(
                subjectType = SubjectType.BOOK,
                initialInterest = initial,
                totalEps = 120,
                totalVolumes = 12,
                type = CollectionType.DOING,
                rate = ScoreStarType.TYPE_8,
                commentInput = "制作精良",
                tagInput = "科幻 原创",
                isPrivate = true,
                epInput = "12",
                volInput = "3",
            )
        )

        // 标签末尾多余空白不应误判为已修改
        assertFalse(
            hasUnsavedCollectionChanges(
                subjectType = SubjectType.BOOK,
                initialInterest = initial,
                totalEps = 120,
                totalVolumes = 12,
                type = CollectionType.DOING,
                rate = ScoreStarType.TYPE_8,
                commentInput = "制作精良",
                tagInput = "  科幻   原创  ",
                isPrivate = true,
                epInput = "12",
                volInput = "3",
            )
        )
    }

    @Test
    fun hasUnsavedCollectionChanges_detectsChangesAcrossAllEditableFields() {
        val initial = ComposeSubjectInterest(
            type = CollectionType.DOING,
            rate = ScoreStarType.TYPE_7,
            comment = "不错",
            tags = persistentListOf("动画"),
            isPrivate = false,
            epStatus = 10,
            volStatus = 2,
        )

        fun check(
            subjectType: Int = SubjectType.BOOK,
            type: Int = initial.type,
            rate: Int = initial.rate,
            commentInput: String = initial.comment,
            tagInput: String = "动画",
            isPrivate: Boolean = initial.isPrivate,
            epInput: String = "10",
            volInput: String = "2",
        ): Boolean = hasUnsavedCollectionChanges(
            subjectType = subjectType,
            initialInterest = initial,
            totalEps = 120,
            totalVolumes = 12,
            type = type,
            rate = rate,
            commentInput = commentInput,
            tagInput = tagInput,
            isPrivate = isPrivate,
            epInput = epInput,
            volInput = volInput,
        )

        assertTrue(check(type = CollectionType.DONE))
        assertTrue(check(rate = ScoreStarType.TYPE_9))
        assertTrue(check(commentInput = "神作"))
        assertTrue(check(tagInput = "动画 科幻"))
        assertTrue(check(isPrivate = true))
        assertTrue(check(epInput = "11"))
        assertTrue(check(volInput = "3"))

        // 非书籍条目忽略书籍进度字段
        assertFalse(check(subjectType = SubjectType.ANIME, epInput = "99", volInput = "9"))
    }

    @Test
    fun hasUnsavedCollectionChanges_handlesWishRateAndClampedBookProgress() {
        val wishInterest = ComposeSubjectInterest(
            type = CollectionType.WISH,
            rate = ScoreStarType.TYPE_6,
            epStatus = 5,
            volStatus = 1,
        )
        assertFalse(
            hasUnsavedCollectionChanges(
                subjectType = SubjectType.BOOK,
                initialInterest = wishInterest,
                totalEps = 100,
                totalVolumes = 10,
                type = CollectionType.WISH,
                rate = ScoreStarType.TYPE_0,
                commentInput = "",
                tagInput = "",
                isPrivate = false,
                epInput = "99",
                volInput = "9",
            )
        )

        // 服务端初始进度超出总章数时，未编辑不应误判为脏状态
        val overflowBookInterest = ComposeSubjectInterest(
            type = CollectionType.DOING,
            epStatus = 150,
            volStatus = 20,
        )
        assertFalse(
            hasUnsavedCollectionChanges(
                subjectType = SubjectType.BOOK,
                initialInterest = overflowBookInterest,
                totalEps = 120,
                totalVolumes = 12,
                type = CollectionType.DOING,
                rate = ScoreStarType.TYPE_0,
                commentInput = "",
                tagInput = "",
                isPrivate = false,
                epInput = "150",
                volInput = "20",
            )
        )
    }

    @Test
    fun hasUnsavedCollectionChanges_respectsInitialCollectionTypeOverrideForCompletionFlow() {
        val doingInterest = ComposeSubjectInterest(
            type = CollectionType.DOING,
            rate = ScoreStarType.TYPE_8,
            comment = "完结撒花",
            tags = persistentListOf("治愈"),
            isPrivate = false,
        )

        // 完结弹窗预选 DONE 时，用户未做额外编辑直接关闭不应触发未保存草稿拦截
        assertFalse(
            hasUnsavedCollectionChanges(
                subjectType = SubjectType.ANIME,
                initialInterest = doingInterest,
                totalEps = 12,
                totalVolumes = 0,
                type = CollectionType.DONE,
                rate = ScoreStarType.TYPE_8,
                commentInput = "完结撒花",
                tagInput = "治愈",
                isPrivate = false,
                epInput = "0",
                volInput = "0",
                initialCollectionTypeOverride = CollectionType.DONE,
            )
        )

        // 用户在完结弹窗中进一步修改评分或切换状态时，应正常检测为未保存改动
        assertTrue(
            hasUnsavedCollectionChanges(
                subjectType = SubjectType.ANIME,
                initialInterest = doingInterest,
                totalEps = 12,
                totalVolumes = 0,
                type = CollectionType.DONE,
                rate = ScoreStarType.TYPE_9,
                commentInput = "完结撒花",
                tagInput = "治愈",
                isPrivate = false,
                epInput = "0",
                volInput = "0",
                initialCollectionTypeOverride = CollectionType.DONE,
            )
        )
    }
}
