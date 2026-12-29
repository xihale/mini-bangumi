package top.xihale.bangumi.mini.features.main.tab.tracking.business

import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import top.xihale.bangumi.mini.shared.core.types.CollectionEpisodeType
import top.xihale.bangumi.mini.shared.core.types.EpisodeType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.settings.SettingTrackingSortMode
import top.xihale.bangumi.mini.shared.core.utils.formatMills
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeRating
import top.xihale.bangumi.mini.shared.data.model.response.bgm.home.ComposeHomeProgress
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectInterest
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
        assertEquals(listOf(3L, 4L, 1L, 2L), sortedDesc.map { it.subject.id })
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

    @Test
    fun `sortTrackingProgress ON_AIR orders by airing priority then weekday proximity then base order`() {
        // 2026-12-27 是周日 (ISO weekday = 7)，因此周一(1)距离 1 天，周三(3)距离 3 天，周六(6)距离 6 天，未知(0)排最后
        val raw = listOf(
            progress(id = 1, weekday = 0),
            progress(id = 2, weekday = 6),
            progress(id = 3, weekday = 1),
            progress(id = 4, weekday = 3),
            progress(
                id = 5,
                weekday = 7,
                todayOnAir = true,
                eps = listOf(episode(id = 50, airdate = todayPrefix, status = CollectionEpisodeType.UNKNOWN)),
            ),
            progress(id = 6, weekday = 1),
        )

        val asc = sortTrackingProgress(
            rawProgresses = raw,
            pinnedIds = listOf(1L),
            trackingDesc = false,
            sortMode = SettingTrackingSortMode.ON_AIR,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
            todayWeekday = 7,
        )
        assertEquals(listOf(1L, 5L, 3L, 6L, 4L, 2L), asc.map { it.subject.id })

        val desc = sortTrackingProgress(
            rawProgresses = raw,
            pinnedIds = listOf(1L),
            trackingDesc = true,
            sortMode = SettingTrackingSortMode.ON_AIR,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
            todayWeekday = 7,
        )
        // trackingDesc=true 时保持置顶 1 在最前，其余未置顶条目完全倒序（含今日放送优先级、星期距离与同星期基准顺序）
        assertEquals(listOf(1L, 2L, 4L, 6L, 3L, 5L), desc.map { it.subject.id })
    }

    @Test
    fun `sortTrackingProgress RECENTLY_UPDATED orders by interest updatedAt and respects direction and pins`() {
        val raw = listOf(
            progress(id = 1, updatedAt = 100L),
            progress(id = 2, updatedAt = 300L),
            progress(id = 3, updatedAt = 200L),
            progress(id = 4, updatedAt = 200L),
        )

        val defaultOrder = sortTrackingProgress(
            rawProgresses = raw,
            pinnedIds = listOf(1L),
            trackingDesc = false,
            sortMode = SettingTrackingSortMode.RECENTLY_UPDATED,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
        )
        assertEquals(listOf(1L, 2L, 3L, 4L), defaultOrder.map { it.subject.id })

        val reversedOrder = sortTrackingProgress(
            rawProgresses = raw,
            pinnedIds = listOf(1L),
            trackingDesc = true,
            sortMode = SettingTrackingSortMode.RECENTLY_UPDATED,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
        )
        assertEquals(listOf(1L, 3L, 4L, 2L), reversedOrder.map { it.subject.id })
    }

    @Test
    fun `sortTrackingProgress PROGRESS orders by percent then unwatched aired main episodes`() {
        val raw = listOf(
            progress(
                id = 1,
                percent = 0.5,
                eps = listOf(
                    episode(id = 11, airdate = "2026-12-20", status = CollectionEpisodeType.DONE),
                    episode(id = 12, airdate = "2026-12-27", status = CollectionEpisodeType.UNKNOWN),
                ),
            ),
            progress(
                id = 2,
                percent = 0.5,
                eps = listOf(
                    episode(id = 21, airdate = "2026-12-13", status = CollectionEpisodeType.UNKNOWN),
                    episode(id = 22, airdate = "2026-12-20", status = CollectionEpisodeType.UNKNOWN),
                    episode(id = 23, airdate = "2026-12-27", status = CollectionEpisodeType.UNKNOWN),
                    episode(id = 24, airdate = "2027-01-03", status = CollectionEpisodeType.UNKNOWN),
                ),
            ),
            progress(
                id = 3,
                percent = 0.8,
                eps = listOf(episode(id = 31, airdate = "2026-12-20", status = CollectionEpisodeType.DONE)),
            ),
            progress(
                id = 4,
                percent = 0.2,
                eps = emptyList(),
            ),
        )

        val defaultOrder = sortTrackingProgress(
            rawProgresses = raw,
            pinnedIds = listOf(4L),
            trackingDesc = false,
            sortMode = SettingTrackingSortMode.PROGRESS,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
        )
        // 置顶 4 在最前；其余按 percent 降序 (3=0.8)，同 percent 按未看已播正片数降序 (2=3集 > 1=1集)
        assertEquals(listOf(4L, 3L, 2L, 1L), defaultOrder.map { it.subject.id })

        val reversedOrder = sortTrackingProgress(
            rawProgresses = raw,
            pinnedIds = listOf(4L),
            trackingDesc = true,
            sortMode = SettingTrackingSortMode.PROGRESS,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
        )
        assertEquals(listOf(4L, 1L, 2L, 3L), reversedOrder.map { it.subject.id })
    }

    @Test
    fun `sortTrackingProgress RATING prefers positive user rate and falls back to subject score`() {
        val raw = listOf(
            progress(id = 1, userRate = 0, score = 8.4),
            progress(id = 2, userRate = 9, score = 6.5),
            progress(id = 3, userRate = 7, score = 9.1),
            progress(id = 4, userRate = 0, score = 8.4),
        )

        val defaultOrder = sortTrackingProgress(
            rawProgresses = raw,
            pinnedIds = listOf(3L),
            trackingDesc = false,
            sortMode = SettingTrackingSortMode.RATING,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
        )
        // 置顶 3 在最前；其余有效评分：2(9.0) > 1(8.4) == 4(8.4, 按基准顺序)
        assertEquals(listOf(3L, 2L, 1L, 4L), defaultOrder.map { it.subject.id })

        val reversedOrder = sortTrackingProgress(
            rawProgresses = raw,
            pinnedIds = listOf(3L),
            trackingDesc = true,
            sortMode = SettingTrackingSortMode.RATING,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
        )
        assertEquals(listOf(3L, 1L, 4L, 2L), reversedOrder.map { it.subject.id })
    }

    @Test
    fun `sortTrackingProgress TITLE sorts case-insensitively by displayName and respects pins`() {
        val raw = listOf(
            progress(id = 1, name = "zeta", nameCn = ""),
            progress(id = 2, name = "Ignored", nameCn = "Alpha"),
            progress(id = 3, name = "beta", nameCn = ""),
            progress(id = 4, name = "alpha", nameCn = ""),
        )

        val asc = sortTrackingProgress(
            rawProgresses = raw,
            pinnedIds = listOf(1L, 3L),
            trackingDesc = false,
            sortMode = SettingTrackingSortMode.TITLE,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
        )
        assertEquals(listOf(1L, 3L, 2L, 4L), asc.map { it.subject.id })

        val desc = sortTrackingProgress(
            rawProgresses = raw,
            pinnedIds = emptyList(),
            trackingDesc = true,
            sortMode = SettingTrackingSortMode.TITLE,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
        )
        assertEquals(listOf(1L, 3L, 2L, 4L), desc.map { it.subject.id })
    }

    @Test
    fun `resortTrackingItemsForPinChange respects active sortMode and direction`() {
        val items = listOf(
            progress(id = 1, name = "Charlie", nameCn = ""),
            progress(id = 2, name = "Alpha", nameCn = ""),
            progress(id = 3, name = "Bravo", nameCn = ""),
        )

        val (sorted, order) = resortTrackingItemsForPinChange(
            items = items,
            pinnedIds = listOf(1L),
            sortMode = SettingTrackingSortMode.TITLE,
            trackingDesc = false,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
        )
        assertEquals(listOf(1L, 2L, 3L), sorted.map { it.subject.id })
        assertEquals(listOf(1L, 2L, 3L), order)
    }

    @Test
    fun `resortTrackingItemsForPinChange preserves descending ON_AIR order for unpinned items and ties`() {
        val raw = listOf(
            progress(id = 1, weekday = 0),
            progress(id = 2, weekday = 6),
            progress(id = 3, weekday = 1),
            progress(id = 4, weekday = 3),
            progress(
                id = 5,
                weekday = 7,
                todayOnAir = true,
                eps = listOf(episode(id = 50, airdate = todayPrefix, status = CollectionEpisodeType.UNKNOWN)),
            ),
            progress(id = 6, weekday = 1),
        )
        val rawOrderIds = raw.map { it.subject.id }
        val initialDesc = sortTrackingProgress(
            rawProgresses = raw,
            pinnedIds = emptyList(),
            trackingDesc = true,
            sortMode = SettingTrackingSortMode.ON_AIR,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
            todayWeekday = 7,
        )
        assertEquals(listOf(1L, 2L, 4L, 6L, 3L, 5L), initialDesc.map { it.subject.id })

        val (afterPin, afterPinOrder) = resortTrackingItemsForPinChange(
            items = initialDesc,
            pinnedIds = listOf(4L),
            baseOrderIds = rawOrderIds,
            sortMode = SettingTrackingSortMode.ON_AIR,
            trackingDesc = true,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
            todayWeekday = 7,
        )
        assertEquals(listOf(4L, 1L, 2L, 6L, 3L, 5L), afterPin.map { it.subject.id })
        assertEquals(listOf(4L, 1L, 2L, 6L, 3L, 5L), afterPinOrder)

        val (afterUnpin, afterUnpinOrder) = resortTrackingItemsForPinChange(
            items = afterPin,
            pinnedIds = emptyList(),
            baseOrderIds = rawOrderIds,
            sortMode = SettingTrackingSortMode.ON_AIR,
            trackingDesc = true,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
            todayWeekday = 7,
        )
        assertEquals(listOf(1L, 2L, 4L, 6L, 3L, 5L), afterUnpin.map { it.subject.id })
        assertEquals(listOf(1L, 2L, 4L, 6L, 3L, 5L), afterUnpinOrder)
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
        weekday: Int = 0,
        updatedAt: Long = 0L,
        percent: Double = 0.0,
        userRate: Int = 0,
        score: Double = 0.0,
        eps: List<ComposeEpisode> = persistentListOf(),
    ): ComposeHomeProgress = ComposeHomeProgress(
        subject = ComposeSubject(
            id = id,
            type = type,
            name = name,
            nameCn = nameCn,
            weekday = weekday,
            rating = ComposeRating(score = score),
        ),
        interest = ComposeSubjectInterest(
            rate = userRate,
            updatedAt = updatedAt,
        ),
        percent = percent,
        todayOnAir = todayOnAir,
        eps = eps.toPersistentList(),
    )
}
