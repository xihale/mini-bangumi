package top.xihale.bangumi.mini.features.community

import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.ComposeReaction
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.TimeSource

class CommunityReplyHelpersTest {

    private val selfUser = ComposeUser(id = 1L, username = "alice", nickname = "Alice")
    private val otherUser = ComposeUser(id = 2L, username = "bob", nickname = "Bob")

    @Test
    fun countAllReplies_emptyList_returnsZero() {
        assertEquals(0, emptyList<ComposeReply>().countAllReplies())
    }

    @Test
    fun countAllReplies_flatList_returnsItemCount() {
        val replies = listOf(
            ComposeReply(id = 1L),
            ComposeReply(id = 2L),
            ComposeReply(id = 3L),
        )
        assertEquals(3, replies.countAllReplies())
    }

    @Test
    fun countAllReplies_nestedReplyTree_countsAllLevels() {
        val replies = listOf(
            ComposeReply(
                id = 1L,
                replies = persistentListOf(
                    ComposeReply(
                        id = 11L,
                        replies = persistentListOf(
                            ComposeReply(id = 111L),
                            ComposeReply(id = 112L),
                        ),
                    ),
                    ComposeReply(id = 12L),
                ),
            ),
            ComposeReply(
                id = 2L,
                replies = persistentListOf(
                    ComposeReply(id = 21L),
                ),
            ),
        )
        assertEquals(7, replies.countAllReplies())
    }

    @Test
    fun applyReactionToggle_missingCommentId_returnsNull() {
        val comments = persistentListOf(
            ComposeReply(
                id = 1L,
                replies = persistentListOf(ComposeReply(id = 2L)),
            ),
        )

        val result = comments.applyReactionToggle(
            commentId = 999L,
            reaction = ComposeReaction(value = "140"),
            selfUser = selfUser,
        )

        assertNull(result)
    }

    @Test
    fun applyReactionToggle_emptyList_returnsNull() {
        val result = persistentListOf<ComposeReply>().applyReactionToggle(
            commentId = 1L,
            reaction = ComposeReaction(value = "140"),
            selfUser = selfUser,
        )

        assertNull(result)
    }

    @Test
    fun applyReactionToggle_topLevelAddAndUnselect_updatesReactionsAndApiValue() {
        val existingReaction = ComposeReaction(
            value = "140",
            users = persistentListOf(otherUser),
        )
        val comments = persistentListOf(
            ComposeReply(id = 10L, reactions = persistentListOf(existingReaction)),
            ComposeReply(id = 20L),
        )

        val added = comments.applyReactionToggle(
            commentId = 10L,
            reaction = ComposeReaction(value = "140"),
            selfUser = selfUser,
        )
        assertNotNull(added)
        val (afterAdd, addApiValue) = added
        assertEquals("140", addApiValue)
        assertEquals(
            listOf("bob", "alice"),
            afterAdd[0].reactions.single().users.map { it.username },
        )
        assertSame(comments[1], afterAdd[1])

        val unselected = afterAdd.applyReactionToggle(
            commentId = 10L,
            reaction = ComposeReaction(value = "140"),
            selfUser = selfUser,
        )
        assertNotNull(unselected)
        val (afterUnselect, unselectApiValue) = unselected
        assertNull(unselectApiValue)
        assertEquals(
            listOf("bob"),
            afterUnselect[0].reactions.single().users.map { it.username },
        )
    }

    @Test
    fun applyReactionToggle_nestedReplyToggleSwitchAndUnselect_preservesSiblings() {
        val untouchedSibling = ComposeReply(id = 2L)
        val nestedTarget = ComposeReply(
            id = 111L,
            reactions = persistentListOf(
                ComposeReaction(value = "100", users = persistentListOf(selfUser)),
            ),
        )
        val nestedSibling = ComposeReply(id = 112L)
        val comments = persistentListOf(
            ComposeReply(
                id = 1L,
                replies = persistentListOf(
                    ComposeReply(
                        id = 11L,
                        replies = persistentListOf(nestedTarget, nestedSibling),
                    ),
                ),
            ),
            untouchedSibling,
        )

        // Switch reaction from "100" to "140" on deeply nested reply 111L.
        val switched = comments.applyReactionToggle(
            commentId = 111L,
            reaction = ComposeReaction(value = "140"),
            selfUser = selfUser,
        )
        assertNotNull(switched)
        val (afterSwitch, switchApiValue) = switched
        assertEquals("140", switchApiValue)
        val updatedNested = afterSwitch[0].replies[0].replies[0]
        assertEquals(1, updatedNested.reactions.size)
        assertEquals("140", updatedNested.reactions.single().value)
        assertEquals(listOf("alice"), updatedNested.reactions.single().users.map { it.username })
        assertSame(untouchedSibling, afterSwitch[1])
        assertSame(nestedSibling, afterSwitch[0].replies[0].replies[1])

        // Unselect reaction "140" on deeply nested reply 111L; empty reaction entry is removed.
        val unselected = afterSwitch.applyReactionToggle(
            commentId = 111L,
            reaction = ComposeReaction(value = "140"),
            selfUser = selfUser,
        )
        assertNotNull(unselected)
        val (afterUnselect, unselectApiValue) = unselected
        assertNull(unselectApiValue)
        assertEquals(0, afterUnselect[0].replies[0].replies[0].reactions.size)
        assertSame(untouchedSibling, afterUnselect[1])
    }

    @Test
    fun restoreCommentReactions_restoresOnlyTargetCommentWhilePreservingConcurrentSiblingUpdate() {
        val commentAInitial = persistentListOf(
            ComposeReaction(value = "100", users = persistentListOf(otherUser)),
        )
        val commentBUpdated = persistentListOf(
            ComposeReaction(value = "140", users = persistentListOf(selfUser)),
        )
        val comments = persistentListOf(
            ComposeReply(
                id = 1L,
                reactions = persistentListOf(
                    ComposeReaction(value = "100", users = persistentListOf(otherUser, selfUser)),
                ),
                replies = persistentListOf(
                    ComposeReply(id = 11L, reactions = commentBUpdated),
                ),
            ),
            ComposeReply(id = 2L, reactions = commentBUpdated),
        )

        assertEquals(commentBUpdated, comments.findCommentReactions(11L))
        assertNull(comments.findCommentReactions(999L))

        val restored = comments.restoreCommentReactions(
            commentId = 1L,
            reactions = commentAInitial,
        )

        assertEquals(commentAInitial, restored[0].reactions)
        assertEquals(commentBUpdated, restored[0].replies[0].reactions)
        assertSame(comments[1], restored[1])
    }

    @Test
    fun applyReactionToggle_returnsPreviousReactionsSnapshot() {
        val initialReactions = persistentListOf(
            ComposeReaction(value = "100", users = persistentListOf(otherUser)),
        )
        val comments = persistentListOf(
            ComposeReply(
                id = 1L,
                replies = persistentListOf(
                    ComposeReply(id = 11L, reactions = initialReactions),
                ),
            ),
        )

        val result = comments.applyReactionToggle(
            commentId = 11L,
            reaction = ComposeReaction(value = "140"),
            selfUser = selfUser,
        )

        assertNotNull(result)
        assertSame(initialReactions, result.previousReactions)
        assertEquals("140", result.apiValue)
        assertEquals(2, result.comments[0].replies[0].reactions.size)
    }

    @Test
    fun applyReactionToggle_andRestore_shortCircuitAfterTargetAndPreserveUntouchedSubtrees() {
        val comments = buildLargeNestedComments(floorCount = 100, childrenPerFloor = 9)
        // Target is the 2nd child of floor 2 (0-based floor 1, child 1).
        // Floor 0 has 10 nodes (1 parent + 9 children).
        // Floor 1 visits parent (1) + child 0 (1) + child 1 (1) = 3 nodes.
        // Expected exact visit count = 13 out of 1,000 nodes.
        val targetId = comments[1].replies[1].id
        var toggleVisits = 0

        val toggleStart = TimeSource.Monotonic.markNow()
        val toggled = comments.applyReactionToggle(
            commentId = targetId,
            reaction = ComposeReaction(value = "140"),
            selfUser = selfUser,
            onVisitNode = { toggleVisits++ },
        )
        val toggleDuration = toggleStart.elapsedNow()

        assertNotNull(toggled)
        assertEquals(13, toggleVisits)
        assertTrue(toggleDuration.inWholeNanoseconds >= 0L)

        // Floor 0 (before target) and floors 2..99 (after target) keep exact object identity.
        assertSame(comments[0], toggled.comments[0])
        assertSame(comments[0].replies, toggled.comments[0].replies)
        for (i in 2 until comments.size) {
            assertSame(comments[i], toggled.comments[i])
        }
        // Sibling replies inside floor 1 keep exact object identity.
        assertSame(comments[1].replies[0], toggled.comments[1].replies[0])
        for (i in 2 until comments[1].replies.size) {
            assertSame(comments[1].replies[i], toggled.comments[1].replies[i])
        }

        var restoreVisits = 0
        val restored = toggled.comments.restoreCommentReactions(
            commentId = targetId,
            reactions = toggled.previousReactions,
            onVisitNode = { restoreVisits++ },
        )
        assertEquals(13, restoreVisits)
        assertEquals(toggled.previousReactions, restored[1].replies[1].reactions)
        assertSame(toggled.comments[0], restored[0])
        for (i in 2 until restored.size) {
            assertSame(toggled.comments[i], restored[i])
        }

        // Restoring with already-identical reactions short-circuits and returns original list by reference.
        var noopVisits = 0
        val noopRestored = restored.restoreCommentReactions(
            commentId = targetId,
            reactions = toggled.previousReactions,
            onVisitNode = { noopVisits++ },
        )
        assertEquals(13, noopVisits)
        assertSame(restored, noopRestored)

        // Missing target returns original list by reference without copying.
        val missingRestored = restored.restoreCommentReactions(
            commentId = -1L,
            reactions = toggled.previousReactions,
        )
        assertSame(restored, missingRestored)
    }

    private fun buildLargeNestedComments(
        floorCount: Int,
        childrenPerFloor: Int,
    ) = run {
        var nextId = 1L
        List(floorCount) {
            val floorId = nextId++
            val children = List(childrenPerFloor) {
                ComposeReply(id = nextId++, user = otherUser)
            }.toImmutableList()
            ComposeReply(id = floorId, user = otherUser, replies = children)
        }.toImmutableList()
    }
}
