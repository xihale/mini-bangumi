package top.xihale.bangumi.mini.features.main.tab.tracking.business

import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import top.xihale.bangumi.mini.shared.core.types.CollectionEpisodeType
import top.xihale.bangumi.mini.shared.core.types.EpisodeType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.utils.formatMills
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.home.ComposeHomeProgress
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TrackingFilterSortTest {

    private val todayPrefix = "2026-12-27"
    private val nowMillis = "2026-12-27 12:00:00".formatMills()

    @Test
    fun `countAiredMainEpisodes counts only aired main episodes including today`() {
        val episodes = listOf(
            episode(id = 1, airdate = "2026-12-13", type = EpisodeType.TYPE_MAIN),
            episode(id = 2, airdate = "2026-12-20", type = EpisodeType.TYPE_MAIN),
            episode(id = 3, airdate = "2026-12-27", type = EpisodeType.TYPE_MAIN),
            episode(id = 4, airdate = "2027-01-03", type = EpisodeType.TYPE_MAIN),
            episode(id = 5, airdate = "", type = EpisodeType.TYPE_MAIN),
            episode(id = 6, airdate = "2026-12-10", type = EpisodeType.TYPE_SP),
        )

        assertEquals(3, countAiredMainEpisodes(episodes, nowMillis = nowMillis, todayPrefix = todayPrefix))
    }

    @Test
    fun `hasUnwatchedAiredEpisode detects unwatched aired main episodes only`() {
        val caughtUp = progress(
            id = 1,
            nameCn = "已追平",
            eps = listOf(
                episode(id = 1, airdate = "2026-12-20", status = CollectionEpisodeType.DONE),
                episode(id = 2, airdate = "2027-01-03", status = CollectionEpisodeType.UNKNOWN),
            ),
        )
        val hasPending = progress(
            id = 2,
            nameCn = "有未看已播",
            eps = listOf(
                episode(id = 1, airdate = "2026-12-20", status = CollectionEpisodeType.DONE),
                episode(id = 2, airdate = "2026-12-27", status = CollectionEpisodeType.UNKNOWN),
            ),
        )

        assertFalse(hasUnwatchedAiredEpisode(caughtUp, nowMillis = nowMillis, todayPrefix = todayPrefix))
        assertTrue(hasUnwatchedAiredEpisode(hasPending, nowMillis = nowMillis, todayPrefix = todayPrefix))
    }

    @Test
    fun `filterTrackingItems matches nameCn and name case-insensitively`() {
        val items = listOf(
            progress(id = 1, name = "Sousou no Frieren", nameCn = "葬送的芙莉莲"),
            progress(id = 2, name = "Bocchi the Rock!", nameCn = "孤独摇滚！"),
        )

        val byOriginal = filterTrackingItems(
            items = items,
            subjectType = SubjectType.ANIME,
            query = "frieren",
            airingTodayOnly = false,
            hasUnwatchedAiredOnly = false,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
        )
        val byChinese = filterTrackingItems(
            items = items,
            subjectType = SubjectType.ANIME,
            query = "摇滚",
            airingTodayOnly = false,
            hasUnwatchedAiredOnly = false,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
        )

        assertEquals(listOf(1L), byOriginal.map { it.subject.id })
        assertEquals(listOf(2L), byChinese.map { it.subject.id })
    }

    @Test
    fun `filterTrackingItems applies air chips to anime and real but not books`() {
        val animeItems = listOf(
            progress(
                id = 1,
                nameCn = "今日未看",
                todayOnAir = true,
                eps = listOf(episode(id = 1, airdate = todayPrefix, status = CollectionEpisodeType.UNKNOWN)),
            ),
            progress(
                id = 2,
                nameCn = "今日已看",
                todayOnAir = true,
                eps = listOf(episode(id = 2, airdate = todayPrefix, status = CollectionEpisodeType.DONE)),
            ),
            progress(
                id = 3,
                nameCn = "非今日未看",
                todayOnAir = false,
                eps = listOf(episode(id = 3, airdate = "2026-12-20", status = CollectionEpisodeType.UNKNOWN)),
            ),
        )
        val bookItems = listOf(
            progress(id = 10, type = SubjectType.BOOK, nameCn = "测试漫画", todayOnAir = false),
        )

        val airingAndUnwatched = filterTrackingItems(
            items = animeItems,
            subjectType = SubjectType.ANIME,
            query = "",
            airingTodayOnly = true,
            hasUnwatchedAiredOnly = true,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
        )
        val filteredBooks = filterTrackingItems(
            items = bookItems,
            subjectType = SubjectType.BOOK,
            query = "",
            airingTodayOnly = true,
            hasUnwatchedAiredOnly = true,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
        )

        assertEquals(listOf(1L), airingAndUnwatched.map { it.subject.id })
        assertEquals(listOf(10L), filteredBooks.map { it.subject.id })
    }

    @Test
    fun `togglePinnedSubjectId appends on pin and removes on unpin`() {
        val afterPin1 = togglePinnedSubjectId(emptyList(), 100L)
        val afterPin2 = togglePinnedSubjectId(afterPin1, 200L)
        val afterUnpin1 = togglePinnedSubjectId(afterPin2, 100L)

        assertEquals(listOf(100L), afterPin1)
        assertEquals(listOf(100L, 200L), afterPin2)
        assertEquals(listOf(200L), afterUnpin1)
    }

    @Test
    fun `sortTrackingProgress orders pinned first in pin order then airing today then trackingDesc`() {
        val raw = listOf(
            progress(id = 1, nameCn = "普通A", todayOnAir = false),
            progress(
                id = 2,
                nameCn = "今日未看",
                todayOnAir = true,
                eps = listOf(episode(id = 20, airdate = todayPrefix, status = CollectionEpisodeType.UNKNOWN)),
            ),
            progress(id = 3, nameCn = "普通B", todayOnAir = false),
            progress(id = 4, nameCn = "普通C", todayOnAir = false),
        )

        val sortedAsc = sortTrackingProgress(
            rawProgresses = raw,
            pinnedIds = listOf(4L, 1L),
            trackingDesc = false,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
        )
        assertEquals(listOf(4L, 1L, 2L, 3L), sortedAsc.map { it.subject.id })

        val sortedDesc = sortTrackingProgress(
            rawProgresses = raw,
            pinnedIds = listOf(3L),
            trackingDesc = true,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
        )
        assertEquals(listOf(3L, 2L, 4L, 1L), sortedDesc.map { it.subject.id })
    }

    @Test
    fun `resortTrackingItemsForPinChange moves pinned to top and restores unpinned to base order`() {
        val items = listOf(
            progress(id = 1, nameCn = "A"),
            progress(id = 2, nameCn = "B"),
            progress(id = 3, nameCn = "C"),
        )
        val baseOrder = listOf(1L, 2L, 3L)

        val (pinnedList, pinnedOrder) = resortTrackingItemsForPinChange(
            items = items,
            pinnedIds = listOf(3L),
            baseOrderIds = baseOrder,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
        )
        assertEquals(listOf(3L, 1L, 2L), pinnedList.map { it.subject.id })
        assertEquals(listOf(3L, 1L, 2L), pinnedOrder)

        val (unpinnedList, unpinnedOrder) = resortTrackingItemsForPinChange(
            items = pinnedList,
            pinnedIds = emptyList(),
            baseOrderIds = baseOrder,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
        )
        assertEquals(listOf(1L, 2L, 3L), unpinnedList.map { it.subject.id })
        assertEquals(listOf(1L, 2L, 3L), unpinnedOrder)
    }

    private fun episode(
        id: Long,
        airdate: String,
        type: Int = EpisodeType.TYPE_MAIN,
        status: Int = CollectionEpisodeType.UNKNOWN,
    ): ComposeEpisode = ComposeEpisode(
        id = id,
        sortOrder = id.toDouble(),
        episodeType = type,
        airdate = airdate,
        collection = ComposeEpisode.EpCollection(status = status),
    )

    private fun progress(
        id: Long,
        type: Int = SubjectType.ANIME,
        name: String = "Subject $id",
        nameCn: String = "条目 $id",
        todayOnAir: Boolean = false,
        eps: List<ComposeEpisode> = persistentListOf(),
    ): ComposeHomeProgress = ComposeHomeProgress(
        subject = ComposeSubject(
            id = id,
            type = type,
            name = name,
            nameCn = nameCn,
        ),
        todayOnAir = todayOnAir,
        eps = eps.toPersistentList(),
    )
}
