package top.xihale.bangumi.mini.shared.data.collection

import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import top.xihale.bangumi.mini.shared.core.types.CollectionSortField
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.SortDirection
import top.xihale.bangumi.mini.shared.core.types.SubjectSortBrowserType
import top.xihale.bangumi.mini.shared.core.types.SubjectSortSearchType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.utils.defaultJson
import top.xihale.bangumi.mini.shared.data.model.collection.CollectionFilterEngine
import top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionQuery
import top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionSnapshot
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectBrowserBody
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeInfobox
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeRating
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeTag
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.Airtime
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectInterest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * [CollectionFilterEngine] 与 [SubjectBrowserBody] 检索能力单元测试。
 */
class CollectionFilterEngineTest {

    private val frieren = ComposeSubject(
        id = 1L,
        name = "Sousou no Frieren",
        nameCn = "葬送的芙莉莲",
        type = SubjectType.ANIME,
        eps = 28,
        airtime = Airtime(date = "2023-09-29", year = 2023, month = 9),
        rating = ComposeRating(rank = 12, score = 8.9, total = 30000),
        tags = persistentListOf(ComposeTag(name = "奇幻", count = 500), ComposeTag(name = "治愈", count = 300)),
        metaTags = persistentListOf("TV", "漫画改"),
        info = "2023年 / 斋藤圭一郎 / MADHOUSE",
        infobox = persistentListOf(
            ComposeInfobox(
                key = "导演",
                value = buildJsonArray {
                    add(buildJsonObject { put("v", "斋藤圭一郎") })
                },
            ),
        ),
        interest = ComposeSubjectInterest(
            type = CollectionType.DONE,
            rate = 9,
            comment = "节奏舒缓但情感后劲极强",
            tags = persistentListOf("神作", "奇幻"),
            epStatus = 28,
            updatedAt = 1_700_000_300_000L,
        ),
    )

    private val cowboyBebop = ComposeSubject(
        id = 2L,
        name = "Cowboy Bebop",
        nameCn = "星际牛仔",
        type = SubjectType.ANIME,
        eps = 26,
        airtime = Airtime(date = "1998-04-03", year = 1998, month = 4),
        rating = ComposeRating(rank = 5, score = 9.1, total = 25000),
        tags = persistentListOf(ComposeTag(name = "科幻", count = 800)),
        metaTags = persistentListOf("TV", "原创"),
        info = "1998年 / 渡边信一郎 / Sunrise",
        interest = ComposeSubjectInterest(
            type = CollectionType.DONE,
            rate = 10,
            comment = "爵士与太空歌剧巅峰",
            tags = persistentListOf("经典", "科幻"),
            epStatus = 26,
            updatedAt = 1_700_000_100_000L,
        ),
    )

    private val unratedOva = ComposeSubject(
        id = 3L,
        name = "Mystery OVA",
        nameCn = "神秘OVA",
        type = SubjectType.ANIME,
        eps = 4,
        nsfw = true,
        airtime = Airtime(date = "", year = 0, month = 0),
        rating = ComposeRating(rank = 0, score = 6.2, total = 100),
        tags = persistentListOf(ComposeTag(name = "悬疑", count = 40)),
        metaTags = persistentListOf("OVA"),
        interest = ComposeSubjectInterest(
            type = CollectionType.DOING,
            rate = 0,
            comment = "",
            isPrivate = true,
            tags = persistentListOf(),
            epStatus = 1,
            updatedAt = 1_700_000_200_000L,
        ),
    )

    private val allItems = listOf(frieren, cowboyBebop, unratedOva)

    @Test
    fun keywordMatchesTitleCommentTagsInfoAndStaff() {
        assertEquals(
            listOf(frieren.id),
            CollectionFilterEngine.query(allItems, ComposeCollectionQuery(keyword = "芙莉莲")).map { it.id },
        )
        assertEquals(
            listOf(cowboyBebop.id),
            CollectionFilterEngine.query(allItems, ComposeCollectionQuery(keyword = "爵士")).map { it.id },
        )
        assertEquals(
            listOf(frieren.id),
            CollectionFilterEngine.query(allItems, ComposeCollectionQuery(keyword = "斋藤圭一郎")).map { it.id },
        )
        assertEquals(
            listOf(cowboyBebop.id),
            CollectionFilterEngine.query(allItems, ComposeCollectionQuery(keyword = "sunrise")).map { it.id },
        )
        assertEquals(
            listOf(unratedOva.id),
            CollectionFilterEngine.query(allItems, ComposeCollectionQuery(keyword = "悬疑")).map { it.id },
        )
    }

    @Test
    fun filtersByTagsRatingUnratedCommentYearDecadeNsfwPrivate() {
        assertEquals(
            listOf(frieren.id),
            CollectionFilterEngine.query(
                allItems,
                ComposeCollectionQuery(selectedTags = persistentListOf("神作", "漫画改")),
            ).map { it.id },
        )
        assertEquals(
            listOf(cowboyBebop.id),
            CollectionFilterEngine.query(
                allItems,
                ComposeCollectionQuery(minRating = 10, maxRating = 10),
            ).map { it.id },
        )
        assertEquals(
            listOf(unratedOva.id),
            CollectionFilterEngine.query(allItems, ComposeCollectionQuery(unratedOnly = true)).map { it.id },
        )
        assertEquals(
            listOf(frieren.id, cowboyBebop.id),
            CollectionFilterEngine.query(allItems, ComposeCollectionQuery(hasComment = true)).map { it.id },
        )
        assertEquals(
            listOf(unratedOva.id),
            CollectionFilterEngine.query(allItems, ComposeCollectionQuery(hasComment = false)).map { it.id },
        )
        assertEquals(
            listOf(cowboyBebop.id),
            CollectionFilterEngine.query(allItems, ComposeCollectionQuery(year = 1998)).map { it.id },
        )
        assertEquals(
            listOf(frieren.id),
            CollectionFilterEngine.query(allItems, ComposeCollectionQuery(decade = 2020)).map { it.id },
        )
        assertEquals(
            listOf(frieren.id, cowboyBebop.id),
            CollectionFilterEngine.query(
                allItems,
                ComposeCollectionQuery(includeNsfw = false, includePrivate = false),
            ).map { it.id },
        )
    }

    @Test
    fun filtersByThreeStateVisibilityAndLegacyIncludePrivate() {
        // 默认不限：公开与私密条目全部保留
        assertEquals(
            listOf(frieren.id, unratedOva.id, cowboyBebop.id),
            CollectionFilterEngine.query(allItems, ComposeCollectionQuery()).map { it.id },
        )

        // isPrivate = true：仅保留私密条目
        assertEquals(
            listOf(unratedOva.id),
            CollectionFilterEngine.query(allItems, ComposeCollectionQuery(isPrivate = true)).map { it.id },
        )

        // isPrivate = false：仅保留公开条目
        assertEquals(
            listOf(frieren.id, cowboyBebop.id),
            CollectionFilterEngine.query(allItems, ComposeCollectionQuery(isPrivate = false)).map { it.id },
        )

        // 历史兼容：isPrivate = null 且 includePrivate = false 等同仅公开
        assertEquals(
            listOf(frieren.id, cowboyBebop.id),
            CollectionFilterEngine.query(allItems, ComposeCollectionQuery(includePrivate = false)).map { it.id },
        )

        // 显式 isPrivate = true 优先于遗留 includePrivate = false
        assertEquals(
            listOf(unratedOva.id),
            CollectionFilterEngine.query(
                allItems,
                ComposeCollectionQuery(includePrivate = false, isPrivate = true),
            ).map { it.id },
        )
    }

    @Test
    fun visibilityQueryActiveFilterCountAndSerializationCompatibility() {
        val defaultQuery = ComposeCollectionQuery()
        assertFalse(defaultQuery.hasActiveFilters)
        assertEquals(0, defaultQuery.activeFilterCount)

        val privateOnly = ComposeCollectionQuery(isPrivate = true)
        assertTrue(privateOnly.hasActiveFilters)
        assertEquals(1, privateOnly.activeFilterCount)

        val publicOnly = ComposeCollectionQuery(isPrivate = false)
        assertTrue(publicOnly.hasActiveFilters)
        assertEquals(1, publicOnly.activeFilterCount)

        val legacyExcludePrivate = ComposeCollectionQuery(includePrivate = false)
        assertTrue(legacyExcludePrivate.hasActiveFilters)
        assertEquals(1, legacyExcludePrivate.activeFilterCount)

        // 同时设置 isPrivate = false 与 includePrivate = false 不应重复计数
        val combinedPublicOnly = ComposeCollectionQuery(includePrivate = false, isPrivate = false)
        assertTrue(combinedPublicOnly.hasActiveFilters)
        assertEquals(1, combinedPublicOnly.activeFilterCount)

        // 旧版缓存 JSON（不含 isPrivate 字段）应能安全反序列化
        val legacyPayload = """{"includePrivate":false}"""
        val decoded = defaultJson.decodeFromString<ComposeCollectionQuery>(legacyPayload)
        assertNull(decoded.isPrivate)
        assertFalse(decoded.includePrivate)
        assertTrue(decoded.hasActiveFilters)
        assertEquals(1, decoded.activeFilterCount)

        // 新版字段往返序列化保持一致
        val roundTripped = defaultJson.decodeFromString<ComposeCollectionQuery>(
            defaultJson.encodeToString(privateOnly),
        )
        assertEquals(true, roundTripped.isPrivate)
    }

    @Test
    fun sortsAllFieldsAscAndDescWithMissingValuesLast() {
        // UPDATED
        assertEquals(
            listOf(1L, 3L, 2L),
            CollectionFilterEngine.query(
                allItems,
                ComposeCollectionQuery(sortField = CollectionSortField.UPDATED, sortDirection = SortDirection.DESC),
            ).map { it.id },
        )
        assertEquals(
            listOf(2L, 3L, 1L),
            CollectionFilterEngine.query(
                allItems,
                ComposeCollectionQuery(sortField = CollectionSortField.UPDATED, sortDirection = SortDirection.ASC),
            ).map { it.id },
        )

        // RATE (unrated id=3 always last)
        assertEquals(
            listOf(2L, 1L, 3L),
            CollectionFilterEngine.query(
                allItems,
                ComposeCollectionQuery(sortField = CollectionSortField.RATE, sortDirection = SortDirection.DESC),
            ).map { it.id },
        )
        assertEquals(
            listOf(1L, 2L, 3L),
            CollectionFilterEngine.query(
                allItems,
                ComposeCollectionQuery(sortField = CollectionSortField.RATE, sortDirection = SortDirection.ASC),
            ).map { it.id },
        )

        // RANK (unranked id=3 always last)
        assertEquals(
            listOf(2L, 1L, 3L),
            CollectionFilterEngine.query(
                allItems,
                ComposeCollectionQuery(sortField = CollectionSortField.RANK, sortDirection = SortDirection.ASC),
            ).map { it.id },
        )
        assertEquals(
            listOf(1L, 2L, 3L),
            CollectionFilterEngine.query(
                allItems,
                ComposeCollectionQuery(sortField = CollectionSortField.RANK, sortDirection = SortDirection.DESC),
            ).map { it.id },
        )

        // DATE (missing air date id=3 always last)
        assertEquals(
            listOf(1L, 2L, 3L),
            CollectionFilterEngine.query(
                allItems,
                ComposeCollectionQuery(sortField = CollectionSortField.DATE, sortDirection = SortDirection.DESC),
            ).map { it.id },
        )
        assertEquals(
            listOf(2L, 1L, 3L),
            CollectionFilterEngine.query(
                allItems,
                ComposeCollectionQuery(sortField = CollectionSortField.DATE, sortDirection = SortDirection.ASC),
            ).map { it.id },
        )

        // TITLE
        assertEquals(
            listOf(2L, 3L, 1L),
            CollectionFilterEngine.query(
                allItems,
                ComposeCollectionQuery(sortField = CollectionSortField.TITLE, sortDirection = SortDirection.ASC),
            ).map { it.id },
        )
        assertEquals(
            listOf(1L, 3L, 2L),
            CollectionFilterEngine.query(
                allItems,
                ComposeCollectionQuery(sortField = CollectionSortField.TITLE, sortDirection = SortDirection.DESC),
            ).map { it.id },
        )

        // PROGRESS (id=1 and id=2 both 1.0 -> tie-break by updatedAt DESC, id=3 is 0.25)
        assertEquals(
            listOf(1L, 2L, 3L),
            CollectionFilterEngine.query(
                allItems,
                ComposeCollectionQuery(sortField = CollectionSortField.PROGRESS, sortDirection = SortDirection.DESC),
            ).map { it.id },
        )
        assertEquals(
            listOf(3L, 1L, 2L),
            CollectionFilterEngine.query(
                allItems,
                ComposeCollectionQuery(sortField = CollectionSortField.PROGRESS, sortDirection = SortDirection.ASC),
            ).map { it.id },
        )
    }

    @Test
    fun extractsFacetsAccurately() {
        val facets = CollectionFilterEngine.extractFacets(allItems)
        assertEquals(3, facets.totalCount)
        assertEquals(listOf(2023, 1998), facets.years)
        assertEquals(1, facets.unratedCount)
        assertEquals(2, facets.withCommentCount)
        assertEquals(10, facets.ratingDistribution.size)
        assertEquals(1, facets.ratingDistribution.first { it.rate == 9 }.count)
        assertEquals(1, facets.ratingDistribution.first { it.rate == 10 }.count)
        assertEquals(0, facets.ratingDistribution.first { it.rate == 5 }.count)
        assertTrue(facets.tags.any { it.name == "神作" && it.isUserTag && it.count == 1 })
        assertTrue(facets.tags.any { it.name == "治愈" && !it.isUserTag && it.count == 1 })
        assertTrue(facets.metaTags.any { it.name == "TV" && it.count == 2 })
    }

    @Test
    fun mergesIncrementalSnapshotAndHandlesStatusMoveAndSerialization() {
        val initial = ComposeCollectionSnapshot(
            username = "xihale",
            subjectType = SubjectType.ANIME,
            collectionType = CollectionType.DONE,
            items = persistentListOf(frieren, cowboyBebop),
            totalCount = 2,
            lastSyncedAtMs = 1_700_000_500_000L,
        )

        assertNull(CollectionFilterEngine.toSinceUnixSeconds(0L))
        assertEquals(1_700_000_440L, CollectionFilterEngine.toSinceUnixSeconds(initial.lastSyncedAtMs))

        val movedOut = cowboyBebop.copy(
            interest = cowboyBebop.interest.copy(type = CollectionType.ASIDE, updatedAt = 1_700_000_600_000L),
        )
        val updatedFrieren = frieren.copy(
            interest = frieren.interest.copy(rate = 10, updatedAt = 1_700_000_700_000L),
        )
        val newlyDone = unratedOva.copy(
            interest = unratedOva.interest.copy(type = CollectionType.DONE, rate = 7, updatedAt = 1_700_000_800_000L),
        )

        val merged = CollectionFilterEngine.mergeSnapshot(
            existing = initial,
            delta = listOf(movedOut, updatedFrieren, newlyDone),
            syncedAtMs = 1_700_000_900_000L,
        )
        assertEquals(listOf(1L, 3L), merged.items.map { it.id })
        assertEquals(10, merged.items.first { it.id == 1L }.interest.rate)
        assertEquals(1_700_000_900_000L, merged.lastSyncedAtMs)

        val removed = CollectionFilterEngine.removeItem(merged, 3L)
        assertEquals(listOf(1L), removed.items.map { it.id })
        assertEquals(1, removed.totalCount)

        // Ensure ComposeCollectionSnapshot round-trips cleanly with JSON (including JsonElement infobox)
        val encoded = defaultJson.encodeToString(merged)
        val decoded = defaultJson.decodeFromString<ComposeCollectionSnapshot>(encoded)
        assertEquals(merged.username, decoded.username)
        assertEquals(merged.items.map { it.id }, decoded.items.map { it.id })
        assertEquals(merged.lastSyncedAtMs, decoded.lastSyncedAtMs)
    }

    @Test
    fun browserBodyRoutesRichFiltersAndExposesSortCapabilityHonestly() {
        val plain = SubjectBrowserBody(
            subjectType = SubjectType.ANIME,
            sort = SubjectSortBrowserType.DATE,
        )
        assertFalse(plain.requiresSearchApi())
        assertTrue(plain.resolveSortCapability().exactSortSupported)

        val rich = SubjectBrowserBody(
            subjectType = SubjectType.ANIME,
            sort = SubjectSortBrowserType.DATE,
            year = 2023,
            tags = persistentListOf("奇幻"),
            metaTags = persistentListOf("TV"),
            rankFilter = persistentListOf(">=1", "<=100"),
            ratingFilter = persistentListOf(">=8.0"),
            includeNsfw = false,
        )
        assertTrue(rich.requiresSearchApi())
        val searchBody = rich.toSearchBody()
        assertEquals(false, searchBody.filter.nsfw)
        assertEquals(persistentListOf("TV"), searchBody.filter.metaTags)
        assertEquals(persistentListOf(">=1", "<=100"), searchBody.filter.rank)
        assertEquals(persistentListOf(">=8.0"), searchBody.filter.rating)
        assertEquals(persistentListOf("奇幻"), searchBody.filter.tags)
        assertEquals(persistentListOf(">=2023-01-01", "<2024-01-01"), searchBody.filter.date)

        val capability = rich.resolveSortCapability()
        assertTrue(capability.usesSearchApi)
        assertFalse(capability.exactSortSupported)
        assertEquals(SubjectSortSearchType.MATCH, capability.effectiveSearchSort)

        val rankRich = rich.copy(sort = SubjectSortBrowserType.RANK)
        assertTrue(rankRich.resolveSortCapability().exactSortSupported)
        assertEquals(SubjectSortSearchType.RANK, rankRich.resolveSortCapability().effectiveSearchSort)
    }

    @Test
    fun indexedQueriesAndFacetsMatchUnindexedAcrossAllSortFieldsDirectionsAndFilters() {
        val extraMixedCase = ComposeSubject(
            id = 4L,
            name = "Frieren Beyond",
            nameCn = "",
            type = SubjectType.BOOK,
            eps = 0,
            volumes = 12,
            airDate = "2020-04-28",
            airtime = Airtime(date = "", year = 0, month = 0),
            rating = ComposeRating(rank = 0, score = 0.0, total = 0),
            tags = persistentListOf(
                ComposeTag(name = "Fantasy", count = 200),
                ComposeTag(name = "fantasy", count = 50),
                ComposeTag(name = "奇幻", count = 100),
            ),
            metaTags = persistentListOf("Manga", "manga", "TV"),
            info = "2020 / Kanehito Yamada",
            interest = ComposeSubjectInterest(
                type = CollectionType.DONE,
                rate = 9,
                comment = "Frieren manga is awesome",
                tags = persistentListOf(" 神作 ", "神作", "Frieren"),
                epStatus = 3,
                volStatus = 9,
                updatedAt = 1_700_000_300_000L, // Same updatedAt as frieren to test ID tie-breaker
            ),
        )
        val dataset = allItems + extraMixedCase
        val index = CollectionFilterEngine.buildIndex(dataset)

        val sortFields = listOf(
            CollectionSortField.UPDATED,
            CollectionSortField.RATE,
            CollectionSortField.SCORE,
            CollectionSortField.RANK,
            CollectionSortField.DATE,
            CollectionSortField.TITLE,
            CollectionSortField.PROGRESS,
            CollectionSortField.MATCH,
        )
        val directions = listOf(SortDirection.ASC, SortDirection.DESC)
        val keywords = listOf("", "frieren", "芙莉莲", "神作", "斋藤圭一郎", "tv")

        for (field in sortFields) {
            for (direction in directions) {
                for (keyword in keywords) {
                    val query = ComposeCollectionQuery(
                        keyword = keyword,
                        sortField = field,
                        sortDirection = direction,
                    )
                    val unindexed = CollectionFilterEngine.query(dataset, query)
                    val indexed = CollectionFilterEngine.query(index, query)
                    assertEquals(
                        unindexed.map { it.id },
                        indexed.map { it.id },
                        "Mismatch for sortField=$field direction=$direction keyword='$keyword'",
                    )
                }
            }
        }

        // Tag & metaTag filters parity
        val tagQuery = ComposeCollectionQuery(
            selectedTags = persistentListOf("神作", "奇幻"),
            selectedMetaTags = persistentListOf("TV"),
            sortField = CollectionSortField.RATE,
            sortDirection = SortDirection.DESC,
        )
        assertEquals(
            CollectionFilterEngine.query(dataset, tagQuery).map { it.id },
            CollectionFilterEngine.query(index, tagQuery).map { it.id },
        )

        // Match score ordering: exact/prefix title > user tag > comment/meta/community/info/infobox
        val matchOrder = CollectionFilterEngine.query(
            index,
            ComposeCollectionQuery(
                keyword = "frieren",
                sortField = CollectionSortField.MATCH,
                sortDirection = SortDirection.DESC,
            ),
        ).map { it.id }
        assertEquals(listOf(extraMixedCase.id, frieren.id), matchOrder)

        // Facets exact parity (including mixed-case tags and maxTags cap)
        assertEquals(
            CollectionFilterEngine.extractFacets(dataset),
            CollectionFilterEngine.extractFacets(index),
        )
        assertEquals(
            CollectionFilterEngine.extractFacets(dataset, maxTags = 2),
            CollectionFilterEngine.extractFacets(index, maxTags = 2),
        )
    }

    @Test
    fun incrementalIndexUpdatesPreserveExactParityWithFullRebuild() {
        val initialIndex = CollectionFilterEngine.buildIndex(allItems)
        assertTrue(frieren.id in initialIndex)
        assertFalse(999L in initialIndex)

        // Unknown ID is a no-op returning the same instance
        val untouched = CollectionFilterEngine.updateIndexItem(
            index = initialIndex,
            updated = frieren.copy(id = 999L),
            subjectType = SubjectType.ANIME,
            collectionType = CollectionType.UNKNOWN,
        )
        assertTrue(untouched === initialIndex)

        // In-place update of rating, comment, and tags
        val updatedFrieren = frieren.copy(
            interest = frieren.interest.copy(
                rate = 10,
                comment = "二刷更神",
                tags = persistentListOf("二刷", "奇幻"),
                updatedAt = 1_700_000_999_000L,
            ),
        )
        val afterUpdate = CollectionFilterEngine.updateIndexItem(
            index = initialIndex,
            updated = updatedFrieren,
            subjectType = SubjectType.ANIME,
            collectionType = CollectionType.UNKNOWN,
        )
        val expectedAfterUpdate = listOf(updatedFrieren, cowboyBebop, unratedOva)
        assertEquals(
            CollectionFilterEngine.extractFacets(expectedAfterUpdate),
            CollectionFilterEngine.extractFacets(afterUpdate),
        )
        val searchQuery = ComposeCollectionQuery(
            keyword = "二刷",
            sortField = CollectionSortField.MATCH,
            sortDirection = SortDirection.DESC,
        )
        assertEquals(
            listOf(updatedFrieren.id),
            CollectionFilterEngine.query(afterUpdate, searchQuery).map { it.id },
        )
        assertEquals(
            CollectionFilterEngine.query(expectedAfterUpdate, ComposeCollectionQuery(sortField = CollectionSortField.RATE)).map { it.id },
            CollectionFilterEngine.query(afterUpdate, ComposeCollectionQuery(sortField = CollectionSortField.RATE)).map { it.id },
        )

        // Status change removes item from filtered snapshot index
        val movedOutFrieren = updatedFrieren.copy(
            interest = updatedFrieren.interest.copy(type = CollectionType.ASIDE),
        )
        val afterMoveOut = CollectionFilterEngine.updateIndexItem(
            index = afterUpdate,
            updated = movedOutFrieren,
            subjectType = SubjectType.ANIME,
            collectionType = CollectionType.DONE,
        )
        assertFalse(frieren.id in afterMoveOut)
        assertEquals(listOf(cowboyBebop.id, unratedOva.id), afterMoveOut.items.map { it.id })
        assertEquals(
            CollectionFilterEngine.extractFacets(listOf(cowboyBebop, unratedOva)),
            CollectionFilterEngine.extractFacets(afterMoveOut),
        )

        // Explicit removal
        val afterRemove = CollectionFilterEngine.removeIndexItem(afterMoveOut, unratedOva.id)
        assertEquals(listOf(cowboyBebop.id), afterRemove.items.map { it.id })
    }

    @Test
    fun benchmarkRepeatedQueriesAndSortingOn1000SyntheticItems() {
        val syntheticItems = (1..1000).map { i ->
            ComposeSubject(
                id = i.toLong(),
                name = "Synthetic Anime Title $i Series",
                nameCn = "合成测试动画 第${i}部",
                type = SubjectType.ANIME,
                eps = 12 + (i % 24),
                airtime = Airtime(
                    date = "${1990 + (i % 36)}-${((i % 12) + 1).toString().padStart(2, '0')}-01",
                    year = 1990 + (i % 36),
                    month = (i % 12) + 1,
                ),
                rating = ComposeRating(
                    rank = if (i % 15 == 0) 0 else i,
                    score = if (i % 15 == 0) 0.0 else 5.0 + (i % 45) / 10.0,
                    total = 1000 + i,
                ),
                tags = persistentListOf(
                    ComposeTag(name = "Tag${i % 25}", count = 100 + i),
                    ComposeTag(name = "Genre${i % 10}", count = 50 + i),
                ),
                metaTags = persistentListOf(if (i % 2 == 0) "TV" else "OVA", "Year${1990 + (i % 36)}"),
                info = "${1990 + (i % 36)}年 / Director ${i % 40} / Studio ${i % 20}",
                infobox = persistentListOf(
                    ComposeInfobox(
                        key = "导演",
                        value = buildJsonArray {
                            add(buildJsonObject { put("v", "StaffMember${i % 50}") })
                        },
                    ),
                ),
                interest = ComposeSubjectInterest(
                    type = CollectionType.DONE,
                    rate = i % 11,
                    comment = if (i % 3 == 0) "Review comment for anime $i with StaffMember${i % 50}" else "",
                    tags = persistentListOf("MyTag${i % 15}", "Tag${i % 25}"),
                    epStatus = i % 12,
                    updatedAt = 1_700_000_000_000L + i * 1000L,
                ),
            )
        }

        val queries = listOf(
            ComposeCollectionQuery(keyword = "staffmember7", sortField = CollectionSortField.MATCH, sortDirection = SortDirection.DESC),
            ComposeCollectionQuery(keyword = "studio 5", sortField = CollectionSortField.TITLE, sortDirection = SortDirection.ASC),
            ComposeCollectionQuery(keyword = "第50", sortField = CollectionSortField.DATE, sortDirection = SortDirection.DESC),
            ComposeCollectionQuery(selectedTags = persistentListOf("MyTag3"), sortField = CollectionSortField.PROGRESS, sortDirection = SortDirection.DESC),
            ComposeCollectionQuery(keyword = "review", sortField = CollectionSortField.RATE, sortDirection = SortDirection.DESC),
        )

        // Warmup
        val prebuiltIndex = CollectionFilterEngine.buildIndex(syntheticItems)
        for (q in queries) {
            assertEquals(
                CollectionFilterEngine.query(syntheticItems, q).map { it.id },
                CollectionFilterEngine.query(prebuiltIndex, q).map { it.id },
            )
        }

        val iterations = 20
        val baselineStart = kotlin.time.TimeSource.Monotonic.markNow()
        var baselineChecksum = 0
        repeat(iterations) {
            for (q in queries) {
                baselineChecksum += CollectionFilterEngine.query(syntheticItems, q).size
            }
        }
        val baselineElapsed = baselineStart.elapsedNow()

        val indexedStart = kotlin.time.TimeSource.Monotonic.markNow()
        val index = CollectionFilterEngine.buildIndex(syntheticItems)
        var indexedChecksum = 0
        repeat(iterations) {
            for (q in queries) {
                indexedChecksum += CollectionFilterEngine.query(index, q).size
            }
        }
        val indexedElapsed = indexedStart.elapsedNow()

        assertEquals(baselineChecksum, indexedChecksum)
        println(
            "CollectionFilterEngine 1000-item benchmark (${iterations * queries.size} queries): " +
                "unindexed=$baselineElapsed, indexed=$indexedElapsed"
        )
        assertTrue(
            indexedElapsed < baselineElapsed,
            "Expected prebuilt index ($indexedElapsed) to be faster than repeated unindexed queries ($baselineElapsed)",
        )
    }
}
