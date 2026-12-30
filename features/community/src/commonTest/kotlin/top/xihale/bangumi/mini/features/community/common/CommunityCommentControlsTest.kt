package top.xihale.bangumi.mini.features.community.common

import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.ComposeReaction
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.TimeSource

class CommunityCommentControlsTest {

    private val opUser = ComposeUser(id = 1L, username = "op_author", nickname = "OP")
    private val meUser = ComposeUser(id = 2L, username = "current_me", nickname = "Me")
    private val guestUser = ComposeUser(id = 3L, username = "guest", nickname = "Guest")

    private fun sampleReplies(): List<ComposeReply> = listOf(
        // Floor 1: Guest top-level with nested OP child (2 items total)
        ComposeReply(
            id = 100L,
            user = guestUser,
            replies = persistentListOf(
                ComposeReply(id = 101L, user = opUser),
            ),
        ),
        // Floor 2: Me top-level with reaction and 2 nested children (3 items total)
        ComposeReply(
            id = 200L,
            user = meUser,
            reactions = persistentListOf(ComposeReaction(value = "140")),
            replies = persistentListOf(
                ComposeReply(id = 201L, user = guestUser),
                ComposeReply(id = 202L, user = opUser),
            ),
        ),
        // Floor 3: Guest top-level with deeply nested liked & Me reply (3 items total)
        ComposeReply(
            id = 300L,
            user = guestUser,
            replies = persistentListOf(
                ComposeReply(
                    id = 301L,
                    user = guestUser,
                    replies = persistentListOf(
                        ComposeReply(
                            id = 302L,
                            user = meUser,
                            reactions = persistentListOf(ComposeReaction(value = "100")),
                        ),
                    ),
                ),
            ),
        ),
        // Floor 4: Plain guest reply with no children or reactions (1 item total)
        ComposeReply(
            id = 400L,
            user = guestUser,
        ),
    )

    @Test
    fun reverseSort_reversesTopLevelOnly_andPreservesChildOrder() {
        val replies = sampleReplies()

        val newest = buildCommunityCommentProjection(
            comments = replies,
            state = CommunityCommentControlState(sortOrder = CommunityCommentSortOrder.NewestFirst),
            authorUsername = opUser.username,
            currentUsername = meUser.username,
            supportsReactions = true,
            headerItemCount = 2,
        )

        assertEquals(listOf(400L, 300L, 200L, 100L), newest.visibleComments.map { it.id })
        // Floor 2 (id=200L) keeps nested children in original chronological order [201L, 202L]
        val floor2 = newest.visibleComments.first { it.id == 200L }
        assertEquals(listOf(201L, 202L), floor2.replies.map { it.id })
    }

    @Test
    fun filters_matchTopLevelAndNestedReplies_andReportAccurateCounts() {
        val replies = sampleReplies()

        val allProjection = buildCommunityCommentProjection(
            comments = replies,
            state = CommunityCommentControlState(),
            authorUsername = opUser.username,
            currentUsername = meUser.username,
            supportsReactions = true,
        )

        assertEquals(
            listOf(
                CommunityCommentFilter.All,
                CommunityCommentFilter.Op,
                CommunityCommentFilter.Me,
                CommunityCommentFilter.Liked,
            ),
            allProjection.availableFilters,
        )
        assertEquals(4, allProjection.filterCounts[CommunityCommentFilter.All])
        assertEquals(2, allProjection.filterCounts[CommunityCommentFilter.Op])
        assertEquals(2, allProjection.filterCounts[CommunityCommentFilter.Me])
        assertEquals(2, allProjection.filterCounts[CommunityCommentFilter.Liked])

        val opProjection = buildCommunityCommentProjection(
            comments = replies,
            state = CommunityCommentControlState(filter = CommunityCommentFilter.Op),
            authorUsername = opUser.username,
            currentUsername = meUser.username,
            supportsReactions = true,
        )
        assertEquals(listOf(100L, 200L), opProjection.visibleComments.map { it.id })

        val meProjection = buildCommunityCommentProjection(
            comments = replies,
            state = CommunityCommentControlState(filter = CommunityCommentFilter.Me),
            authorUsername = opUser.username,
            currentUsername = meUser.username,
            supportsReactions = true,
        )
        assertEquals(listOf(200L, 300L), meProjection.visibleComments.map { it.id })

        val likedProjection = buildCommunityCommentProjection(
            comments = replies,
            state = CommunityCommentControlState(filter = CommunityCommentFilter.Liked),
            authorUsername = opUser.username,
            currentUsername = meUser.username,
            supportsReactions = true,
        )
        assertEquals(listOf(200L, 300L), likedProjection.visibleComments.map { it.id })
    }

    @Test
    fun availableFilters_hideUnavailableChips_andFallbackEffectiveFilterToAll() {
        val replies = sampleReplies()

        // Episode screen: no OP author, logged-out user, reactions supported
        val episodeLoggedOut = buildCommunityCommentProjection(
            comments = replies,
            state = CommunityCommentControlState(filter = CommunityCommentFilter.Op),
            authorUsername = null,
            currentUsername = "",
            supportsReactions = true,
        )
        assertEquals(
            listOf(CommunityCommentFilter.All, CommunityCommentFilter.Liked),
            episodeLoggedOut.availableFilters,
        )
        assertEquals(CommunityCommentFilter.All, episodeLoggedOut.effectiveFilter)
        assertEquals(4, episodeLoggedOut.visibleComments.size)

        // Blog screen: OP author present, logged-in user, reactions disabled
        val blogProjection = buildCommunityCommentProjection(
            comments = replies,
            state = CommunityCommentControlState(filter = CommunityCommentFilter.Liked),
            authorUsername = opUser.username,
            currentUsername = meUser.username,
            supportsReactions = false,
        )
        assertEquals(
            listOf(
                CommunityCommentFilter.All,
                CommunityCommentFilter.Op,
                CommunityCommentFilter.Me,
            ),
            blogProjection.availableFilters,
        )
        assertEquals(CommunityCommentFilter.All, blogProjection.effectiveFilter)
    }

    @Test
    fun floorToItemIndex_accountsForHeadersNestedRepliesAndReverseSort() {
        val replies = sampleReplies()
        // Sizes per floor:
        // Floor 1 (100L): 2 items
        // Floor 2 (200L): 3 items
        // Floor 3 (300L): 3 items
        // Floor 4 (400L): 1 item

        val oldest = buildCommunityCommentProjection(
            comments = replies,
            state = CommunityCommentControlState(sortOrder = CommunityCommentSortOrder.OldestFirst),
            headerItemCount = 2,
        )
        assertEquals(
            mapOf(
                1 to 2, // 2
                2 to 4, // 2 + 2
                3 to 7, // 4 + 3
                4 to 10, // 7 + 3
            ),
            oldest.floorToItemIndex,
        )

        val newest = buildCommunityCommentProjection(
            comments = replies,
            state = CommunityCommentControlState(sortOrder = CommunityCommentSortOrder.NewestFirst),
            headerItemCount = 5, // e.g. Blog with 1 related subject (header+body+relHeader+1+stickyHeader)
        )
        // Order in LazyColumn: Floor 4 (1 item), Floor 3 (3 items), Floor 2 (3 items), Floor 1 (2 items)
        assertEquals(
            mapOf(
                4 to 5, // 5
                3 to 6, // 5 + 1
                2 to 9, // 6 + 3
                1 to 12, // 9 + 3
            ),
            newest.floorToItemIndex,
        )
    }

    @Test
    fun floorToItemIndex_withActiveFilter_mapsOnlyMatchingFloors() {
        val replies = sampleReplies()

        val filtered = buildCommunityCommentProjection(
            comments = replies,
            state = CommunityCommentControlState(
                sortOrder = CommunityCommentSortOrder.OldestFirst,
                filter = CommunityCommentFilter.Me,
            ),
            currentUsername = meUser.username,
            headerItemCount = 2,
        )
        // Only Floor 2 (3 items) and Floor 3 (3 items) are visible
        assertEquals(
            mapOf(
                2 to 2,
                3 to 5,
            ),
            filtered.floorToItemIndex,
        )
        assertNull(filtered.floorToItemIndex[1])
        assertNull(filtered.floorToItemIndex[4])
    }

    @Test
    fun parseValidFloorNumber_validatesRangeAndFormat() {
        assertNull(parseValidFloorNumber("", 10))
        assertNull(parseValidFloorNumber("abc", 10))
        assertNull(parseValidFloorNumber("0", 10))
        assertNull(parseValidFloorNumber("-1", 10))
        assertNull(parseValidFloorNumber("11", 10))
        assertNull(parseValidFloorNumber("1", 0))
        assertEquals(1, parseValidFloorNumber("1", 10))
        assertEquals(10, parseValidFloorNumber(" 10 ", 10))
        assertEquals(5, parseValidFloorNumber("5", 10))
    }

    @Test
    fun controlState_toggleAndReset_behaveAsExpected() {
        val initial = CommunityCommentControlState()
        val reversed = initial.toggleSortOrder()
        assertEquals(CommunityCommentSortOrder.NewestFirst, reversed.sortOrder)
        assertEquals(CommunityCommentSortOrder.OldestFirst, reversed.toggleSortOrder().sortOrder)

        val filtered = initial.selectFilter(CommunityCommentFilter.Liked)
        assertEquals(CommunityCommentFilter.Liked, filtered.filter)
        assertEquals(CommunityCommentFilter.All, filtered.resetFilter().filter)
    }

    @Test
    fun floorJumpScrollOffset_negatesMeasuredStickyHeaderHeightAndClampsNegativeInput() {
        assertEquals(0, communityFloorJumpScrollOffset(0))
        assertEquals(0, communityFloorJumpScrollOffset(-48))
        assertEquals(-168, communityFloorJumpScrollOffset(168))
        assertEquals(-312, communityFloorJumpScrollOffset(312))
    }

    @Test
    fun buildCommunityCommentIndex_computesTotalReplyCountFloorSummariesAndCountsInSinglePass() {
        val replies = sampleReplies()
        var visitedNodes = 0

        val index = buildCommunityCommentIndexInternal(
            comments = replies,
            authorUsername = opUser.username,
            currentUsername = meUser.username,
            supportsReactions = true,
            onVisitNode = { visitedNodes++ },
        )

        // 4 floors with 2 + 3 + 3 + 1 = 9 total nodes; single pass visits each node exactly once.
        assertEquals(9, visitedNodes)
        assertEquals(9, index.totalReplyCount)
        assertEquals(4, index.floors.size)
        assertEquals(
            listOf(
                CommunityCommentFloorSummary(1, replies[0], itemCount = 2, hasOp = true, hasMe = false, hasReaction = false),
                CommunityCommentFloorSummary(2, replies[1], itemCount = 3, hasOp = true, hasMe = true, hasReaction = true),
                CommunityCommentFloorSummary(3, replies[2], itemCount = 3, hasOp = false, hasMe = true, hasReaction = true),
                CommunityCommentFloorSummary(4, replies[3], itemCount = 1, hasOp = false, hasMe = false, hasReaction = false),
            ),
            index.floors,
        )
        assertEquals(4, index.filterCounts[CommunityCommentFilter.All])
        assertEquals(2, index.filterCounts[CommunityCommentFilter.Op])
        assertEquals(2, index.filterCounts[CommunityCommentFilter.Me])
        assertEquals(2, index.filterCounts[CommunityCommentFilter.Liked])
    }

    @Test
    fun projectCommunityComments_matchesBuildCommunityCommentProjectionAcrossAllCombinations() {
        val replies = sampleReplies()
        val configs = listOf(
            Triple<String?, String, Boolean>(opUser.username, meUser.username, true),
            Triple<String?, String, Boolean>(opUser.username, opUser.username, true),
            Triple<String?, String, Boolean>(null, "", true),
            Triple<String?, String, Boolean>(opUser.username, meUser.username, false),
            Triple<String?, String, Boolean>("  ", "  ", false),
        )
        val headerCounts = listOf(-1, 0, 2, 5)

        for ((author, current, supportsReactions) in configs) {
            val index = buildCommunityCommentIndex(
                comments = replies,
                authorUsername = author,
                currentUsername = current,
                supportsReactions = supportsReactions,
            )
            for (sortOrder in CommunityCommentSortOrder.entries) {
                for (filter in CommunityCommentFilter.entries) {
                    for (headerCount in headerCounts) {
                        val state = CommunityCommentControlState(sortOrder = sortOrder, filter = filter)
                        val expected = buildCommunityCommentProjection(
                            comments = replies,
                            state = state,
                            authorUsername = author,
                            currentUsername = current,
                            supportsReactions = supportsReactions,
                            headerItemCount = headerCount,
                        )
                        val actual = projectCommunityComments(
                            index = index,
                            state = state,
                            headerItemCount = headerCount,
                        )
                        assertEquals(expected, actual)
                    }
                }
            }
        }
    }

    @Test
    fun buildCommunityCommentIndex_1000ReplyNestedTree_singlePassAndFilterSortBenchmark() {
        val largeTree = buildNestedCommentTree(floorCount = 100, childrenPerFloor = 9)
        var visitedNodes = 0

        val indexStart = TimeSource.Monotonic.markNow()
        val index = buildCommunityCommentIndexInternal(
            comments = largeTree,
            authorUsername = opUser.username,
            currentUsername = meUser.username,
            supportsReactions = true,
            onVisitNode = { visitedNodes++ },
        )
        val indexDuration = indexStart.elapsedNow()

        assertEquals(1_000, visitedNodes)
        assertEquals(1_000, index.totalReplyCount)
        assertEquals(100, index.floors.size)

        val projectStart = TimeSource.Monotonic.markNow()
        val states = listOf(
            CommunityCommentControlState(CommunityCommentSortOrder.OldestFirst, CommunityCommentFilter.All),
            CommunityCommentControlState(CommunityCommentSortOrder.NewestFirst, CommunityCommentFilter.Op),
            CommunityCommentControlState(CommunityCommentSortOrder.OldestFirst, CommunityCommentFilter.Me),
            CommunityCommentControlState(CommunityCommentSortOrder.NewestFirst, CommunityCommentFilter.Liked),
        )
        var checksum = 0
        repeat(50) {
            for (state in states) {
                val projection = projectCommunityComments(index = index, state = state, headerItemCount = 2)
                checksum += projection.visibleComments.size + projection.floorToItemIndex.size
            }
        }
        val projectDuration = projectStart.elapsedNow()

        assertTrue(checksum > 0)
        assertTrue(indexDuration.inWholeNanoseconds >= 0L)
        assertTrue(projectDuration.inWholeNanoseconds >= 0L)
        // Verify projection never re-invoked the index visitor.
        assertEquals(1_000, visitedNodes)
    }

    private fun buildNestedCommentTree(
        floorCount: Int,
        childrenPerFloor: Int,
    ): List<ComposeReply> {
        var nextId = 1L
        return List(floorCount) { floorIndex ->
            val floorId = nextId++
            val children = List(childrenPerFloor) { childIndex ->
                val childId = nextId++
                val user = when {
                    floorIndex % 5 == 0 && childIndex == childrenPerFloor - 1 -> opUser
                    floorIndex % 3 == 0 && childIndex == childrenPerFloor / 2 -> meUser
                    else -> guestUser
                }
                val reactions = if (floorIndex % 4 == 0 && childIndex == 0) {
                    persistentListOf(ComposeReaction(value = "140"))
                } else {
                    persistentListOf()
                }
                ComposeReply(id = childId, user = user, reactions = reactions)
            }.toImmutableList()
            ComposeReply(
                id = floorId,
                user = if (floorIndex % 7 == 0) opUser else guestUser,
                replies = children,
            )
        }
    }
}
