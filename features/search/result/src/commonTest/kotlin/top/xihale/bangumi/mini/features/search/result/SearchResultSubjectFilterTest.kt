package top.xihale.bangumi.mini.features.search.result

import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.encodeToString
import top.xihale.bangumi.mini.features.search.result.business.SearchResultViewModel
import top.xihale.bangumi.mini.features.search.result.page.SEARCH_FILTER_KEY_TYPE
import top.xihale.bangumi.mini.features.search.result.page.buildSearchActiveFilters
import top.xihale.bangumi.mini.features.search.result.page.clearAllSearchFilters
import top.xihale.bangumi.mini.features.search.result.page.mapSubjectTypeToSearchFilter
import top.xihale.bangumi.mini.features.search.result.page.removeSearchFilterByKey
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.utils.defaultJson
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectSearchBody
import top.xihale.bangumi.mini.shared.test.fixtures.StubUserRepository
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 条目搜索默认全类型与工具栏类型筛选逻辑测试。
 */
class SearchResultSubjectFilterTest {

    @Test
    fun initialSubjectSearchStateDefaultsToAllTypesAndOmitsTypeInJson() {
        val viewModel = SearchResultViewModel(
            args = Screen.SearchResult(query = "Steins;Gate"),
            userRepository = StubUserRepository(),
        )
        val initialState = viewModel.createInitialState()
        val filter = initialState.subjectParam.search.filter

        assertNull(filter.type)
        assertTrue(filter.nsfw)
        assertEquals(0, filter.activeFilterCount)

        val serialized = defaultJson.encodeToString(initialState.subjectParam.search)
        assertFalse(serialized.contains("\"type\""), "默认搜索请求体不应包含 filter.type：$serialized")
    }

    @Test
    fun mapSubjectTypeToSearchFilterMapsUnknownToNullAndSpecificTypesToSingleList() {
        assertNull(mapSubjectTypeToSearchFilter(SubjectType.UNKNOWN))
        assertEquals(persistentListOf(SubjectType.ANIME), mapSubjectTypeToSearchFilter(SubjectType.ANIME))
        assertEquals(persistentListOf(SubjectType.BOOK), mapSubjectTypeToSearchFilter(SubjectType.BOOK))
        assertEquals(persistentListOf(SubjectType.MUSIC), mapSubjectTypeToSearchFilter(SubjectType.MUSIC))
        assertEquals(persistentListOf(SubjectType.GAME), mapSubjectTypeToSearchFilter(SubjectType.GAME))
        assertEquals(persistentListOf(SubjectType.REAL), mapSubjectTypeToSearchFilter(SubjectType.REAL))
    }

    @Test
    fun activeFiltersEmitTypeChipAndMatchActiveFilterCount() {
        val defaultFilter = SubjectSearchBody.SubjectSearchFilter(type = null, nsfw = true)
        val defaultChips = buildSearchActiveFilters(
            filter = defaultFilter,
            typeLabel = null,
            datePrefix = "日期",
            rankPrefix = "排名",
            scorePrefix = "评分",
            nsfwLabel = "NSFW",
        )
        assertTrue(defaultChips.isEmpty())
        assertEquals(defaultFilter.activeFilterCount, defaultChips.size)

        val filtered = SubjectSearchBody.SubjectSearchFilter(
            type = persistentListOf(SubjectType.GAME),
            date = persistentListOf(">=2020-01-01"),
            tags = persistentListOf("Galgame"),
            metaTags = persistentListOf("科幻"),
            rank = persistentListOf("<=500"),
            rating = persistentListOf(">=8"),
            nsfw = false,
        )
        val chips = buildSearchActiveFilters(
            filter = filtered,
            typeLabel = "游戏",
            datePrefix = "日期",
            rankPrefix = "排名",
            scorePrefix = "评分",
            nsfwLabel = "NSFW",
        )
        assertEquals(SEARCH_FILTER_KEY_TYPE, chips.first().key)
        assertEquals("游戏", chips.first().label)
        assertEquals(filtered.activeFilterCount, chips.size)
    }

    @Test
    fun removeTypeFilterChipAndClearAllResetTypeToNull() {
        val filter = SubjectSearchBody.SubjectSearchFilter(
            type = persistentListOf(SubjectType.BOOK),
            tags = persistentListOf("推理"),
            nsfw = false,
        )

        val afterRemoveType = removeSearchFilterByKey(filter, SEARCH_FILTER_KEY_TYPE)
        assertNull(afterRemoveType.type)
        assertEquals(persistentListOf("推理"), afterRemoveType.tags)
        assertFalse(afterRemoveType.nsfw)

        val afterClearAll = clearAllSearchFilters()
        assertNull(afterClearAll.type)
        assertTrue(afterClearAll.nsfw)
        assertEquals(0, afterClearAll.activeFilterCount)
    }
}
