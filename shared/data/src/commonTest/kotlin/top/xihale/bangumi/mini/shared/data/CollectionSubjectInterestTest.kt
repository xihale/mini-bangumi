package top.xihale.bangumi.mini.shared.data

import kotlinx.collections.immutable.persistentListOf
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.ScoreStarType
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectInterest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CollectionSubjectInterestTest {

    @Test
    fun updateFromAppliesExplicitEmptyValues() {
        val initial = ComposeSubjectInterest(
            type = CollectionType.DONE,
            rate = ScoreStarType.TYPE_9,
            comment = "神作必看",
            isPrivate = true,
            tags = persistentListOf("科幻", "神作"),
        )

        val updated = initial.updateFrom(
            CollectionSubjectParam(
                type = CollectionType.WISH,
                rate = ScoreStarType.TYPE_0,
                comment = "",
                isPrivate = false,
                tags = persistentListOf(),
            )
        )

        assertEquals(CollectionType.WISH, updated.type)
        assertEquals(ScoreStarType.TYPE_0, updated.rate)
        assertEquals("", updated.comment)
        assertFalse(updated.isPrivate)
        assertTrue(updated.tags.isEmpty())
    }

    @Test
    fun updateFromPreservesExistingFieldsWhenPartialParamHasNulls() {
        val initial = ComposeSubjectInterest(
            type = CollectionType.DOING,
            rate = ScoreStarType.TYPE_8,
            comment = "追番中",
            isPrivate = true,
            tags = persistentListOf("2026", "原创"),
        )

        val updated = initial.updateFrom(
            CollectionSubjectParam(type = CollectionType.DONE)
        )

        assertEquals(CollectionType.DONE, updated.type)
        assertEquals(ScoreStarType.TYPE_8, updated.rate)
        assertEquals("追番中", updated.comment)
        assertTrue(updated.isPrivate)
        assertEquals(persistentListOf("2026", "原创"), updated.tags)
    }
}
