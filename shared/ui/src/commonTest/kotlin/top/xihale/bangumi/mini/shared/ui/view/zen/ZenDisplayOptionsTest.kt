package top.xihale.bangumi.mini.shared.ui.view.zen

import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectInterest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 显示设置默认配置与行内进度 `+1` 可见性规则测试。
 */
class ZenDisplayOptionsTest {

    @Test
    fun defaultDisplayPreferencesMatchExpectedValues() {
        val defaults = ComposeZenDisplayPreferences.Default

        assertEquals(ZenViewMode.MINIMAL, defaults.viewMode)
        assertTrue(defaults.showRank)
        assertTrue(defaults.showScore)
        assertTrue(defaults.showDate)
        assertTrue(defaults.showComment)
        assertFalse(defaults.showTags)
    }

    @Test
    fun canIncrementSubjectProgressEnforcesTypeStatusAndRemainingBounds() {
        val doingAnime = ComposeSubject(
            id = 100L,
            type = SubjectType.ANIME,
            eps = 12,
            interest = ComposeSubjectInterest(type = CollectionType.DOING, epStatus = 5),
        )
        assertTrue(canIncrementSubjectProgress(doingAnime))

        // DONE 或 UNKNOWN 收藏状态不可显示 +1
        assertFalse(
            canIncrementSubjectProgress(
                doingAnime.copy(interest = doingAnime.interest.copy(type = CollectionType.DONE))
            )
        )
        assertFalse(
            canIncrementSubjectProgress(
                doingAnime.copy(interest = doingAnime.interest.copy(type = CollectionType.UNKNOWN))
            )
        )

        // 已达最大话数不可显示 +1
        assertFalse(
            canIncrementSubjectProgress(
                doingAnime.copy(interest = doingAnime.interest.copy(epStatus = 12))
            )
        )

        // GAME / MUSIC 类型不支持行内 +1
        assertFalse(canIncrementSubjectProgress(doingAnime.copy(type = SubjectType.GAME)))
        assertFalse(canIncrementSubjectProgress(doingAnime.copy(type = SubjectType.MUSIC)))

        // REAL 与 BOOK（卷数或章节）支持行内 +1，并在达到上限时隐藏
        val doingReal = doingAnime.copy(type = SubjectType.REAL)
        assertTrue(canIncrementSubjectProgress(doingReal))

        val volumeBook = ComposeSubject(
            id = 200L,
            type = SubjectType.BOOK,
            volumes = 10,
            eps = 0,
            interest = ComposeSubjectInterest(type = CollectionType.WISH, volStatus = 0),
        )
        assertTrue(canIncrementSubjectProgress(volumeBook))
        assertFalse(
            canIncrementSubjectProgress(
                volumeBook.copy(interest = volumeBook.interest.copy(volStatus = 10))
            )
        )

        val chapterBook = ComposeSubject(
            id = 201L,
            type = SubjectType.BOOK,
            volumes = 0,
            eps = 30,
            interest = ComposeSubjectInterest(type = CollectionType.ASIDE, epStatus = 29),
        )
        assertTrue(canIncrementSubjectProgress(chapterBook))
        assertFalse(
            canIncrementSubjectProgress(
                chapterBook.copy(interest = chapterBook.interest.copy(epStatus = 30))
            )
        )
    }
}
