package top.xihale.bangumi.mini.features.main.tab.tracking.business

import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toPersistentList
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import top.xihale.bangumi.mini.shared.core.types.CollectionEpisodeType
import top.xihale.bangumi.mini.shared.core.types.EpisodeType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.settings.SettingTrackingSortMode
import top.xihale.bangumi.mini.shared.core.utils.formatMills
import top.xihale.bangumi.mini.shared.core.utils.localDayBounds
import top.xihale.bangumi.mini.shared.core.utils.toTrimString
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeRating
import top.xihale.bangumi.mini.shared.data.model.response.bgm.findNextToWatchEpisodeKey
import top.xihale.bangumi.mini.shared.data.model.response.bgm.home.ComposeHomeProgress
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectInterest
import top.xihale.bangumi.mini.shared.ui.view.subject.ComposeTrackingStepOption
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.measureTime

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
    fun `supportsBroadcastFilters enables All Anime Real and disables Book Game`() {
        assertTrue(supportsBroadcastFilters(SubjectType.UNKNOWN))
        assertTrue(supportsBroadcastFilters(SubjectType.ANIME))
        assertTrue(supportsBroadcastFilters(SubjectType.REAL))
        assertFalse(supportsBroadcastFilters(SubjectType.BOOK))
        assertFalse(supportsBroadcastFilters(SubjectType.GAME))
    }

    @Test
    fun `filterTrackingItems on All tab applies broadcast filters by item type and keeps Game tab unaffected`() {
        val mixed = listOf(
            progress(
                id = 1L,
                type = SubjectType.ANIME,
                name = "Frieren",
                nameCn = "葬送的芙莉莲",
                todayOnAir = true,
                eps = listOf(episode(id = 11L, airdate = todayPrefix, status = CollectionEpisodeType.UNKNOWN)),
            ),
            progress(
                id = 2L,
                type = SubjectType.REAL,
                name = "Drama Today",
                nameCn = "今日日剧",
                todayOnAir = true,
                eps = listOf(episode(id = 21L, airdate = todayPrefix, status = CollectionEpisodeType.DONE)),
            ),
            progress(
                id = 3L,
                type = SubjectType.BOOK,
                name = "Dungeon Meshi",
                nameCn = "迷宫饭",
                todayOnAir = true,
            ),
            progress(
                id = 4L,
                type = SubjectType.GAME,
                name = "Elden Ring",
                nameCn = "艾尔登法环",
                todayOnAir = true,
            ),
        )

        // All tab with title query matches games and books too
        val queryOnAll = filterTrackingItems(
            items = mixed,
            subjectType = SubjectType.UNKNOWN,
            query = "elden",
            airingTodayOnly = false,
            hasUnwatchedAiredOnly = false,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
        )
        assertEquals(listOf(4L), queryOnAll.map { it.subject.id })

        // All tab with airingTodayOnly keeps only episodic (Anime/Real) items airing today
        val airingOnAll = filterTrackingItems(
            items = mixed,
            subjectType = SubjectType.UNKNOWN,
            query = "",
            airingTodayOnly = true,
            hasUnwatchedAiredOnly = false,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
        )
        assertEquals(listOf(1L, 2L), airingOnAll.map { it.subject.id })

        // All tab with hasUnwatchedAiredOnly keeps only episodic items with unwatched aired eps
        val unwatchedOnAll = filterTrackingItems(
            items = mixed,
            subjectType = SubjectType.UNKNOWN,
            query = "",
            airingTodayOnly = false,
            hasUnwatchedAiredOnly = true,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
        )
        assertEquals(listOf(1L), unwatchedOnAll.map { it.subject.id })

        // Game tab ignores broadcast filter flags so games are never hidden by air chips
        val gameOnly = listOf(mixed.last())
        val filteredGames = filterTrackingItems(
            items = gameOnly,
            subjectType = SubjectType.GAME,
            query = "",
            airingTodayOnly = true,
            hasUnwatchedAiredOnly = true,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
        )
        assertEquals(listOf(4L), filteredGames.map { it.subject.id })

        // Game tab still applies title search
        val queryOnGame = filterTrackingItems(
            items = gameOnly,
            subjectType = SubjectType.GAME,
            query = "法环",
            airingTodayOnly = true,
            hasUnwatchedAiredOnly = true,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
        )
        assertEquals(listOf(4L), queryOnGame.map { it.subject.id })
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

    @Test
    fun `countUnwatchedAiredMainEpisodes ignores non-main when main exists and falls back otherwise`() {
        val mixed = progress(
            id = 1,
            eps = listOf(
                episode(id = 1, airdate = "2026-12-20", type = EpisodeType.TYPE_MAIN, status = CollectionEpisodeType.UNKNOWN),
                episode(id = 2, airdate = "2026-12-27", type = EpisodeType.TYPE_MAIN, status = CollectionEpisodeType.UNKNOWN),
                episode(id = 3, airdate = "2026-12-20", type = EpisodeType.TYPE_MAIN, status = CollectionEpisodeType.DONE),
                episode(id = 4, airdate = "2027-01-03", type = EpisodeType.TYPE_MAIN, status = CollectionEpisodeType.UNKNOWN),
                episode(id = 5, airdate = "2026-12-10", type = EpisodeType.TYPE_SP, status = CollectionEpisodeType.UNKNOWN),
            ),
        )
        assertEquals(2, countUnwatchedAiredMainEpisodes(mixed, nowMillis = nowMillis, todayPrefix = todayPrefix))

        val spOnly = progress(
            id = 2,
            eps = listOf(
                episode(id = 1, airdate = "2026-12-10", type = EpisodeType.TYPE_SP, status = CollectionEpisodeType.UNKNOWN),
                episode(id = 2, airdate = "2026-12-27", type = EpisodeType.TYPE_SP, status = CollectionEpisodeType.DONE),
                episode(id = 3, airdate = "2027-01-03", type = EpisodeType.TYPE_SP, status = CollectionEpisodeType.UNKNOWN),
            ),
        )
        assertEquals(1, countUnwatchedAiredMainEpisodes(spOnly, nowMillis = nowMillis, todayPrefix = todayPrefix))
        assertEquals(0, countUnwatchedAiredMainEpisodes(progress(id = 3), nowMillis = nowMillis, todayPrefix = todayPrefix))
    }

    @Test
    fun `sortTrackingProgress and resortTrackingItemsForPinChange match across all modes directions and tie-breakers`() {
        val raw = listOf(
            progress(
                id = 10,
                name = "Delta",
                nameCn = "",
                todayOnAir = true,
                weekday = 7,
                updatedAt = 200L,
                percent = 0.5,
                userRate = 8,
                score = 7.2,
                eps = listOf(
                    episode(id = 101, airdate = "2026-12-20", status = CollectionEpisodeType.UNKNOWN),
                    episode(id = 102, airdate = todayPrefix, status = CollectionEpisodeType.DONE),
                ),
            ),
            progress(
                id = 20,
                name = "alpha",
                nameCn = "",
                todayOnAir = true,
                weekday = 7,
                updatedAt = 200L,
                percent = 0.5,
                userRate = 8,
                score = 8.9,
                eps = listOf(
                    episode(id = 201, airdate = "2026-12-20", status = CollectionEpisodeType.UNKNOWN),
                    episode(id = 202, airdate = todayPrefix, status = CollectionEpisodeType.UNKNOWN),
                ),
            ),
            progress(
                id = 30,
                name = "Alpha",
                nameCn = "",
                todayOnAir = false,
                weekday = 2,
                updatedAt = 500L,
                percent = 0.5,
                userRate = 0,
                score = 8.0,
                eps = listOf(
                    episode(id = 301, airdate = "2026-12-13", status = CollectionEpisodeType.UNKNOWN),
                    episode(id = 302, airdate = "2026-12-20", status = CollectionEpisodeType.UNKNOWN),
                    episode(id = 303, airdate = todayPrefix, status = CollectionEpisodeType.UNKNOWN),
                ),
            ),
            progress(
                id = 40,
                name = "bravo",
                nameCn = "",
                todayOnAir = false,
                weekday = 2,
                updatedAt = 100L,
                percent = 0.9,
                userRate = 0,
                score = 8.0,
                eps = emptyList(),
            ),
        )
        val rawOrderIds = raw.map { it.subject.id }
        val pinnedIds = listOf(40L)
        val modes = listOf(
            SettingTrackingSortMode.ON_AIR,
            SettingTrackingSortMode.RECENTLY_UPDATED,
            SettingTrackingSortMode.PROGRESS,
            SettingTrackingSortMode.RATING,
            SettingTrackingSortMode.TITLE,
        )

        val expectedOrders = mapOf(
            (SettingTrackingSortMode.ON_AIR to false) to listOf(40L, 20L, 10L, 30L),
            (SettingTrackingSortMode.ON_AIR to true) to listOf(40L, 30L, 10L, 20L),
            (SettingTrackingSortMode.RECENTLY_UPDATED to false) to listOf(40L, 30L, 10L, 20L),
            (SettingTrackingSortMode.RECENTLY_UPDATED to true) to listOf(40L, 10L, 20L, 30L),
            (SettingTrackingSortMode.PROGRESS to false) to listOf(40L, 30L, 20L, 10L),
            (SettingTrackingSortMode.PROGRESS to true) to listOf(40L, 10L, 20L, 30L),
            (SettingTrackingSortMode.RATING to false) to listOf(40L, 20L, 30L, 10L),
            (SettingTrackingSortMode.RATING to true) to listOf(40L, 10L, 30L, 20L),
            (SettingTrackingSortMode.TITLE to false) to listOf(40L, 20L, 30L, 10L),
            (SettingTrackingSortMode.TITLE to true) to listOf(40L, 10L, 20L, 30L),
        )

        for (mode in modes) {
            for (desc in listOf(false, true)) {
                val expected = expectedOrders.getValue(mode to desc)
                val sorted = sortTrackingProgress(
                    rawProgresses = raw,
                    pinnedIds = pinnedIds,
                    trackingDesc = desc,
                    sortMode = mode,
                    nowMillis = nowMillis,
                    todayPrefix = todayPrefix,
                    todayWeekday = 7,
                )
                assertEquals(expected, sorted.map { it.subject.id }, "sortTrackingProgress mismatch for mode=$mode desc=$desc")

                val (resorted, resortedOrder) = resortTrackingItemsForPinChange(
                    items = raw.reversed(),
                    pinnedIds = pinnedIds,
                    baseOrderIds = rawOrderIds,
                    sortMode = mode,
                    trackingDesc = desc,
                    nowMillis = nowMillis,
                    todayPrefix = todayPrefix,
                    todayWeekday = 7,
                )
                assertEquals(expected, resorted.map { it.subject.id }, "resortTrackingItemsForPinChange mismatch for mode=$mode desc=$desc")
                assertEquals(expected, resortedOrder, "resortTrackingItemsForPinChange order mismatch for mode=$mode desc=$desc")
            }
        }
    }

    @Test
    fun `sortTrackingProgress precomputes episode keys once per item and outperforms comparator-time scanning`() {
        val subjectCount = 200
        val episodeCount = 100
        val raw = List(subjectCount) { idx ->
            val unwatchedCount = (idx * 37) % episodeCount
            val eps = List(episodeCount) { epIdx ->
                val isAiringToday = epIdx == episodeCount - 1 && idx % 3 == 0
                val airdate = when {
                    isAiringToday -> todayPrefix
                    epIdx < unwatchedCount -> "2026-12-${10 + (epIdx % 16)}"
                    else -> "2027-01-${10 + (epIdx % 18)}"
                }
                val status = if (epIdx < unwatchedCount || isAiringToday) {
                    CollectionEpisodeType.UNKNOWN
                } else {
                    CollectionEpisodeType.DONE
                }
                episode(id = idx * 1000L + epIdx, airdate = airdate, status = status)
            }
            progress(
                id = idx.toLong() + 1L,
                name = "Series ${(idx * 53) % subjectCount}",
                nameCn = "",
                todayOnAir = idx % 2 == 0,
                weekday = (idx % 7) + 1,
                percent = 0.5,
                eps = eps,
            )
        }

        // Warm up JIT and date parsing paths before timing.
        sortTrackingProgress(
            rawProgresses = raw,
            pinnedIds = listOf(1L, 2L),
            trackingDesc = false,
            sortMode = SettingTrackingSortMode.PROGRESS,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
            todayWeekday = 7,
        )

        var optimizedResult: List<ComposeHomeProgress> = emptyList()
        val optimizedProgressDuration = measureTime {
            optimizedResult = sortTrackingProgress(
                rawProgresses = raw,
                pinnedIds = emptyList(),
                trackingDesc = false,
                sortMode = SettingTrackingSortMode.PROGRESS,
                nowMillis = nowMillis,
                todayPrefix = todayPrefix,
                todayWeekday = 7,
            )
        }

        val baseIndexMap = raw.withIndex().associate { it.value.subject.id to it.index }
        var naiveResult: List<ComposeHomeProgress> = emptyList()
        val naiveProgressDuration = measureTime {
            naiveResult = raw.sortedWith(
                compareByDescending<ComposeHomeProgress> { it.percent }
                    .thenByDescending { countUnwatchedAiredMainEpisodes(it, nowMillis, todayPrefix) }
                    .thenBy { baseIndexMap[it.subject.id] ?: Int.MAX_VALUE }
                    .thenBy { it.subject.id },
            )
        }

        assertEquals(naiveResult.map { it.subject.id }, optimizedResult.map { it.subject.id })
        assertTrue(
            optimizedProgressDuration * 4 < naiveProgressDuration,
            "Expected precomputed PROGRESS sort ($optimizedProgressDuration) to be >4x faster than comparator-time scanning ($naiveProgressDuration)",
        )

        // Also verify ON_AIR mode produces exact same order as comparator-time scanning and finishes quickly.
        val optimizedOnAir = sortTrackingProgress(
            rawProgresses = raw,
            pinnedIds = listOf(5L),
            trackingDesc = false,
            sortMode = SettingTrackingSortMode.ON_AIR,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
            todayWeekday = 7,
        )
        val pinIndexMap = mapOf(5L to 0)
        val naiveOnAir = raw.sortedWith(
            compareBy<ComposeHomeProgress> { pinIndexMap[it.subject.id] ?: Int.MAX_VALUE }
                .thenBy { airingTodaySortPriority(it, todayPrefix) }
                .thenBy { weekdayProximity(it.subject.weekday, 7) }
                .thenBy { baseIndexMap[it.subject.id] ?: Int.MAX_VALUE }
                .thenBy { it.subject.id },
        )
        assertEquals(naiveOnAir.map { it.subject.id }, optimizedOnAir.map { it.subject.id })

        val (resortedOnAir, _) = resortTrackingItemsForPinChange(
            items = raw.reversed(),
            pinnedIds = listOf(5L),
            baseOrderIds = raw.map { it.subject.id },
            sortMode = SettingTrackingSortMode.ON_AIR,
            trackingDesc = false,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
            todayWeekday = 7,
        )
        assertEquals(naiveOnAir.map { it.subject.id }, resortedOnAir.map { it.subject.id })
    }

    @Test
    fun `composeEpisode caches airdateMillis handles malformed dates and preserves json serialization`() {
        val (dayStart, nextDayStart) = nowMillis.localDayBounds()
        val airedEp = episode(id = 1, airdate = "2026-12-20")
        val todayLaterEp = episode(id = 2, airdate = "2026-12-27 23:00:00")
        val futureEp = episode(id = 3, airdate = "2027-01-03")
        val blankEp = episode(id = 4, airdate = "")
        val malformedEp = episode(id = 5, airdate = "not-a-date")
        val invalidDateEp = episode(id = 6, airdate = "2026-13-45")

        assertEquals("2026-12-20".formatMills(), airedEp.airdateMillis)
        assertTrue(airedEp.isAiredAt(nowMillis))
        assertFalse(airedEp.isAiringOn(dayStart, nextDayStart))

        assertEquals("2026-12-27 23:00:00".formatMills(), todayLaterEp.airdateMillis)
        assertFalse(todayLaterEp.isAiredAt(nowMillis))
        assertTrue(todayLaterEp.isAiringOn(dayStart, nextDayStart))
        assertTrue(isEpisodeAired(todayLaterEp, nowMillis = nowMillis, todayPrefix = todayPrefix))

        assertFalse(futureEp.isAiredAt(nowMillis))
        assertFalse(futureEp.isAiringOn(dayStart, nextDayStart))
        assertFalse(isEpisodeAired(futureEp, nowMillis = nowMillis, todayPrefix = todayPrefix))

        for (invalid in listOf(blankEp, malformedEp, invalidDateEp)) {
            assertEquals(0L, invalid.airdateMillis)
            assertFalse(invalid.isAiredAt(nowMillis))
            assertFalse(invalid.isAiringOn(dayStart, nextDayStart))
            assertFalse(isEpisodeAired(invalid, nowMillis = nowMillis, todayPrefix = todayPrefix))
        }

        val json = Json { ignoreUnknownKeys = true }
        val encoded = json.encodeToString(airedEp)
        assertFalse(encoded.contains("airdateMillis"), "Transient airdateMillis must not be serialized into JSON")
        val decoded = json.decodeFromString<ComposeEpisode>(encoded)
        assertEquals(airedEp.airdateMillis, decoded.airdateMillis)
        assertEquals(airedEp, decoded)
    }

    @Test
    fun `buildTrackingCardProjection handles main fallback malformed dates and nextToWatchKey`() {
        val (dayStart, nextDayStart) = nowMillis.localDayBounds()
        // Mixed main + SP + unsorted sortOrder + malformed date + airing later today
        val mixedItem = progress(
            id = 100L,
            eps = listOf(
                ComposeEpisode(
                    id = 10L,
                    sortOrder = 10.0,
                    episodeType = EpisodeType.TYPE_SP,
                    airdate = "2026-12-01",
                    collection = ComposeEpisode.EpCollection(status = CollectionEpisodeType.UNKNOWN),
                ),
                ComposeEpisode(
                    id = 3L,
                    sortOrder = 3.0,
                    episodeType = EpisodeType.TYPE_MAIN,
                    airdate = "2027-01-03",
                    collection = ComposeEpisode.EpCollection(status = CollectionEpisodeType.UNKNOWN),
                ),
                ComposeEpisode(
                    id = 1L,
                    sortOrder = 1.0,
                    episodeType = EpisodeType.TYPE_MAIN,
                    airdate = "2026-12-20",
                    collection = ComposeEpisode.EpCollection(status = CollectionEpisodeType.DONE),
                ),
                ComposeEpisode(
                    id = 2L,
                    sortOrder = 2.0,
                    episodeType = EpisodeType.TYPE_MAIN,
                    airdate = "2026-12-27 23:00:00",
                    collection = ComposeEpisode.EpCollection(status = CollectionEpisodeType.UNKNOWN),
                ),
                ComposeEpisode(
                    id = 4L,
                    sortOrder = 4.0,
                    episodeType = EpisodeType.TYPE_MAIN,
                    airdate = "invalid-date",
                    collection = ComposeEpisode.EpCollection(status = CollectionEpisodeType.UNKNOWN),
                ),
            ),
        )

        val projection = buildTrackingCardProjection(
            item = mixedItem,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
            dayStartMillis = dayStart,
            nextDayStartMillis = nextDayStart,
        )
        assertEquals(listOf(2L, 3L, 4L), projection.unwatchedEps.map { it.id })
        assertEquals(2, projection.airedMainCount)
        assertTrue(projection.hasUnwatchedAired)
        assertEquals("2", projection.nextToWatchKey)
        assertEquals(
            findNextToWatchEpisodeKey(mixedItem.eps, nowMillis, dayStart, nextDayStart),
            projection.nextToWatchKey,
        )
        assertEquals(
            listOf(
                ComposeTrackingStepOption(value = 3, label = "4"),
                ComposeTrackingStepOption(value = 2, label = "3"),
                ComposeTrackingStepOption(value = 1, label = "2"),
            ),
            projection.slideOptions,
        )

        // Fallback to all episodes when no TYPE_MAIN exists
        val spOnlyItem = progress(
            id = 200L,
            eps = listOf(
                episode(id = 22L, airdate = "2026-12-27", type = EpisodeType.TYPE_SP, status = CollectionEpisodeType.UNKNOWN),
                episode(id = 21L, airdate = "2026-12-20", type = EpisodeType.TYPE_SP, status = CollectionEpisodeType.DONE),
            ),
        )
        val spProjection = buildTrackingCardProjection(
            item = spOnlyItem,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
            dayStartMillis = dayStart,
            nextDayStartMillis = nextDayStart,
        )
        assertEquals(listOf(22L), spProjection.unwatchedEps.map { it.id })
        assertEquals(2, spProjection.airedMainCount)
        assertTrue(spProjection.hasUnwatchedAired)
        assertNull(spProjection.nextToWatchKey)
        assertEquals(1, spProjection.slideOptions.size)
        assertEquals(ComposeTrackingStepOption(value = 1, label = "22"), spProjection.slideOptions.single())
    }

    @Test
    fun `airingTodaySortPriority respects todayPrefix and cached airdateMillis precedence`() {
        val (dayStart, nextDayStart) = nowMillis.localDayBounds()
        val unwatchedTodaySlash = progress(
            id = 1L,
            todayOnAir = true,
            eps = listOf(episode(id = 11L, airdate = "2026/12/27 23:00", status = CollectionEpisodeType.UNKNOWN)),
        )
        val watchedTodayPrefix = progress(
            id = 2L,
            todayOnAir = true,
            eps = listOf(episode(id = 21L, airdate = todayPrefix, status = CollectionEpisodeType.DONE)),
        )
        val todayOnAirNoMatchingEp = progress(
            id = 3L,
            todayOnAir = true,
            eps = listOf(episode(id = 31L, airdate = "2026-12-20", status = CollectionEpisodeType.UNKNOWN)),
        )
        val notTodayOnAir = progress(
            id = 4L,
            todayOnAir = false,
            eps = listOf(episode(id = 41L, airdate = todayPrefix, status = CollectionEpisodeType.UNKNOWN)),
        )

        assertEquals(0, airingTodaySortPriority(unwatchedTodaySlash, todayPrefix, dayStart, nextDayStart))
        assertEquals(1, airingTodaySortPriority(watchedTodayPrefix, todayPrefix, dayStart, nextDayStart))
        assertEquals(2, airingTodaySortPriority(todayOnAirNoMatchingEp, todayPrefix, dayStart, nextDayStart))
        assertEquals(3, airingTodaySortPriority(notTodayOnAir, todayPrefix, dayStart, nextDayStart))
    }

    @Test
    fun `benchmark tab filtering and card preparation on 100 subjects with 100 episodes`() {
        val subjectCount = 100
        val episodeCount = 100
        val (dayStart, nextDayStart) = nowMillis.localDayBounds()
        val items = List(subjectCount) { idx ->
            val watchedUntil = (idx * 17) % episodeCount
            val eps = List(episodeCount) { epIdx ->
                val isAired = epIdx <= (watchedUntil + 5).coerceAtMost(episodeCount - 1)
                val airdate = when {
                    epIdx == watchedUntil + 1 && idx % 3 == 0 -> todayPrefix
                    isAired -> "2026-12-${10 + (epIdx % 16)}"
                    else -> "2027-01-${10 + (epIdx % 18)}"
                }
                val status = if (epIdx <= watchedUntil) {
                    CollectionEpisodeType.DONE
                } else {
                    CollectionEpisodeType.UNKNOWN
                }
                episode(id = idx * 1000L + epIdx, airdate = airdate, status = status)
            }
            progress(
                id = idx.toLong() + 1L,
                name = "Benchmark Series $idx",
                nameCn = "基准测试番剧 $idx",
                todayOnAir = idx % 3 == 0,
                weekday = (idx % 7) + 1,
                percent = watchedUntil.toDouble() / episodeCount,
                eps = eps,
            )
        }

        fun baselineIsAired(ep: ComposeEpisode): Boolean {
            val airdate = ep.airdate.trim()
            if (airdate.isBlank()) return false
            if (airdate.startsWith(todayPrefix)) return true
            val millis = airdate.formatMills()
            return millis > 0L && millis <= nowMillis
        }

        fun runBaseline(): Pair<List<Long>, List<Int>> {
            val filtered = items.filter { item ->
                val hasMain = item.eps.any { it.episodeType == EpisodeType.TYPE_MAIN }
                val mainEps = if (hasMain) item.eps.filter { it.episodeType == EpisodeType.TYPE_MAIN } else item.eps
                mainEps.any { ep -> ep.collection.status != CollectionEpisodeType.DONE && baselineIsAired(ep) }
            }
            val airedCounts = filtered.map { item ->
                val hasMain = item.eps.any { it.episodeType == EpisodeType.TYPE_MAIN }
                val mainEps = if (hasMain) item.eps.filter { it.episodeType == EpisodeType.TYPE_MAIN } else item.eps
                val unwatched = mainEps
                    .filter { it.collection.status != CollectionEpisodeType.DONE }
                    .sortedBy { it.sortOrder }
                unwatched
                    .take(MAX_TRACKING_SLIDE_EPISODES)
                    .mapIndexed { i, ep -> ComposeTrackingStepOption(value = i + 1, label = ep.sortOrder.toTrimString()) }
                    .reversed()
                    .toImmutableList()
                mainEps.count { baselineIsAired(it) }
            }
            return filtered.map { it.subject.id } to airedCounts
        }

        fun runOptimized(): Pair<List<Long>, List<Int>> {
            val projections = buildTrackingCardProjections(
                items = items,
                nowMillis = nowMillis,
                todayPrefix = todayPrefix,
                dayStartMillis = dayStart,
                nextDayStartMillis = nextDayStart,
            )
            val filtered = filterTrackingItems(
                items = items,
                subjectType = SubjectType.ANIME,
                query = "",
                airingTodayOnly = false,
                hasUnwatchedAiredOnly = true,
                nowMillis = nowMillis,
                todayPrefix = todayPrefix,
                cardProjections = projections,
            )
            val airedCounts = filtered.map { projections[it.subject.id]?.airedMainCount ?: 0 }
            return filtered.map { it.subject.id } to airedCounts
        }

        // Warm up JIT
        repeat(3) {
            runBaseline()
            runOptimized()
        }

        val iterations = 10
        lateinit var baselineResult: Pair<List<Long>, List<Int>>
        lateinit var optimizedResult: Pair<List<Long>, List<Int>>

        val baselineDuration = measureTime {
            repeat(iterations) {
                baselineResult = runBaseline()
            }
        }
        val optimizedDuration = measureTime {
            repeat(iterations) {
                optimizedResult = runOptimized()
            }
        }

        println(
            "Tracking 100x100 benchmark ($iterations iterations): baseline=$baselineDuration, optimized=$optimizedDuration",
        )
        assertEquals(baselineResult, optimizedResult)
        assertTrue(
            optimizedDuration < baselineDuration,
            "Expected optimized projection+filter ($optimizedDuration) to be faster than baseline ($baselineDuration)",
        )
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
