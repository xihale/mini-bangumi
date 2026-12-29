package top.xihale.bangumi.mini.features.subject.browser

import kotlinx.collections.immutable.persistentListOf
import top.xihale.bangumi.mini.shared.core.types.SubjectSortBrowserType
import top.xihale.bangumi.mini.shared.core.types.SubjectTagsCategory
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectBrowserBody
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 条目浏览器筛选重置逻辑测试，验证查询条件清空与默认排序恢复。
 */
class SubjectBrowserFilterResetTest {

    @Test
    fun resetBrowserSubjectBodyClearsQueryFiltersAndRestoresDefaultSort() {
        val body = SubjectBrowserBody(
            subjectType = SubjectType.GAME,
            sort = SubjectSortBrowserType.RANK,
            cat = 4,
            series = true,
            year = 2020,
            yearEnd = 2024,
            month = 7,
            tags = persistentListOf("RPG", "科幻"),
            metaTags = persistentListOf("日本"),
            rankFilter = persistentListOf("<=500"),
            ratingFilter = persistentListOf(">=8"),
            includeNsfw = false,
            tagsCat = SubjectTagsCategory.META,
        )

        val reset = resetBrowserSubjectBody(body)

        assertEquals(SubjectType.GAME, reset.subjectType)
        assertEquals(SubjectSortBrowserType.COLLECTS, reset.sort)
        assertEquals(0, reset.cat)
        assertFalse(reset.series)
        assertEquals(0, reset.year)
        assertEquals(0, reset.yearEnd)
        assertEquals(0, reset.month)
        assertTrue(reset.tags.isEmpty())
        assertTrue(reset.metaTags.isEmpty())
        assertTrue(reset.rankFilter.isEmpty())
        assertTrue(reset.ratingFilter.isEmpty())
        assertTrue(reset.includeNsfw)
        assertNull(reset.tagsCat)
        assertFalse(reset.requiresSearchApi())
    }

    @Test
    fun resetBrowserSubjectBodyPreservesSortWhenHideSortFilterIsTrue() {
        val body = SubjectBrowserBody(
            subjectType = SubjectType.ANIME,
            sort = SubjectSortBrowserType.DATE,
            year = 2024,
            tags = persistentListOf("原创"),
            includeNsfw = false,
            hideSortFilter = true,
        )

        val reset = resetBrowserSubjectBody(body)

        assertEquals(SubjectSortBrowserType.DATE, reset.sort)
        assertEquals(0, reset.year)
        assertTrue(reset.tags.isEmpty())
        assertTrue(reset.includeNsfw)
        assertTrue(reset.hideSortFilter)
    }
}
