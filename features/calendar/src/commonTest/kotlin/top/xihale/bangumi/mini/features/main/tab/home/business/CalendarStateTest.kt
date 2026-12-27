package top.xihale.bangumi.mini.features.main.tab.home.business

import kotlinx.collections.immutable.persistentMapOf
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.decodeFromByteArray
import kotlinx.serialization.encodeToByteArray
import kotlinx.serialization.protobuf.ProtoBuf
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeHomeSection
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectInterest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CalendarStateTest {

    private fun section(
        id: Long,
        name: String = "Subject $id",
        @CollectionType interestType: Int = CollectionType.UNKNOWN,
    ): ComposeHomeSection = ComposeHomeSection(
        subject = ComposeSubject(
            id = id,
            type = SubjectType.ANIME,
            name = name,
            interest = ComposeSubjectInterest(type = interestType),
        ),
    )

    @Test
    fun visibleSectionsFiltersCollectedAndDeduplicatesAcrossWeekdays() {
        val monday = listOf(section(1L), section(2L), section(1L), section(3L))
        val tuesday = listOf(section(4L), section(5L))

        val state = CalendarState(
            isToday = true,
            isGrid = true,
            calendarMap = persistentMapOf(
                "1" to monday,
                "2" to tuesday,
            ),
            onlyCollected = true,
            collectionStatusMap = persistentMapOf(
                1L to CollectionType.DOING,
                3L to CollectionType.WISH,
            ),
        )

        val mondayVisible = state.visibleSections(state.calendarMap["1"].orEmpty())
        assertEquals(listOf(1L, 3L), mondayVisible.map { it.subject.id })
        assertEquals(CollectionType.DOING, state.collectionTypeOf(1L))
        assertEquals(CollectionType.UNKNOWN, state.collectionTypeOf(2L))
        assertEquals(CollectionType.WISH, state.collectionTypeOf(3L))

        val tuesdayVisible = state.visibleSections(state.calendarMap["2"].orEmpty())
        assertTrue(tuesdayVisible.isEmpty())

        val unfiltered = state.copy(onlyCollected = false)
        assertEquals(listOf(1L, 2L, 3L), unfiltered.visibleSections(monday).map { it.subject.id })
        assertEquals(listOf(4L, 5L), unfiltered.visibleSections(tuesday).map { it.subject.id })
    }

    @Test
    fun mergeCalendarCollectionStatusesAppliesPersonalOverridesAndRemovals() {
        val snapshot = mapOf(
            10L to CollectionType.WISH,
            20L to CollectionType.DOING,
            30L to CollectionType.DONE,
            -1L to CollectionType.DOING,
            40L to CollectionType.UNKNOWN,
        )
        val personalSubjects = mapOf(
            // Status updated via quick-collect (WISH -> DOING)
            10L to ComposeSubject(
                id = 10L,
                type = SubjectType.ANIME,
                interest = ComposeSubjectInterest(type = CollectionType.DOING),
            ),
            // Uncollected via detail/quick-collect (DOING -> UNKNOWN)
            20L to ComposeSubject(
                id = 20L,
                type = SubjectType.ANIME,
                interest = ComposeSubjectInterest(type = CollectionType.UNKNOWN),
            ),
            // Newly collected subject not yet in snapshot
            50L to ComposeSubject(
                id = 50L,
                type = SubjectType.ANIME,
                interest = ComposeSubjectInterest(type = CollectionType.ASIDE),
            ),
        )

        val merged = mergeCalendarCollectionStatuses(snapshot, personalSubjects)

        assertEquals(CollectionType.DOING, merged[10L])
        assertFalse(merged.containsKey(20L))
        assertEquals(CollectionType.DONE, merged[30L])
        assertFalse(merged.containsKey(40L))
        assertEquals(CollectionType.ASIDE, merged[50L])
        assertFalse(merged.containsKey(-1L))
    }

    @OptIn(ExperimentalSerializationApi::class)
    @Test
    fun globalCacheSerializationExcludesPersonalCollectionAndFilterState() {
        val original = CalendarState(
            isToday = false,
            isGrid = true,
            calendarMap = persistentMapOf("1" to listOf(section(100L, "Anime A"))),
            onlyCollected = true,
            collectionStatusMap = persistentMapOf(
                100L to CollectionType.DOING,
                200L to CollectionType.WISH,
            ),
        )

        val encoded = ProtoBuf.encodeToByteArray(original)
        val decoded = ProtoBuf.decodeFromByteArray<CalendarState>(encoded)

        assertEquals(false, decoded.isToday)
        assertEquals(true, decoded.isGrid)
        assertEquals(listOf(100L), decoded.calendarMap["1"]?.map { it.subject.id })
        assertFalse(decoded.onlyCollected)
        assertTrue(decoded.collectionStatusMap.isEmpty())
    }
}
