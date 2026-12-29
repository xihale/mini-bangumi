package top.xihale.bangumi.mini.features.community.common

import kotlinx.collections.immutable.persistentListOf
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.ComposeReaction
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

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
}
