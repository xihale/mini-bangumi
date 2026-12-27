package top.xihale.bangumi.mini.shared.data

import kotlinx.collections.immutable.ImmutableMap
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeRating
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import kotlin.test.Test
import kotlin.test.assertEquals

class ComposeRatingTest {

    @Test
    fun displayRateCountMap_mapsJsonArrayCountsToImmutableMap() {
        val rating = ComposeRating(
            score = 8.0,
            total = 30,
            element = JsonArray(listOf(JsonPrimitive(1), JsonPrimitive(2), JsonPrimitive(3))),
        )

        val map: ImmutableMap<Int, Int> = rating.displayRateCountMap
        assertEquals(mapOf(1 to 1, 2 to 2, 3 to 3), map)
        assertEquals(map, ComposeSubject(rating = rating).displayRateCountMap)
    }

    @Test
    fun displayRateCountMap_mapsJsonObjectCountsAndEmptyElement() {
        val objectRating = ComposeRating(
            element = JsonObject(
                mapOf(
                    "1" to JsonPrimitive(4),
                    "2" to JsonPrimitive(6),
                )
            )
        )
        assertEquals(mapOf(1 to 4, 2 to 6), objectRating.displayRateCountMap)
        assertEquals(emptyMap(), ComposeRating.Empty.displayRateCountMap)
    }

    @Test
    fun calculateStandardDeviation_matchesExpectedValues() {
        assertEquals(0.0, ComposeRating.Empty.calculateStandardDeviation())

        val uniformRating = ComposeRating(
            element = JsonArray(
                listOf(
                    JsonPrimitive(0),
                    JsonPrimitive(0),
                    JsonPrimitive(0),
                    JsonPrimitive(0),
                    JsonPrimitive(10),
                    JsonPrimitive(0),
                    JsonPrimitive(0),
                    JsonPrimitive(0),
                    JsonPrimitive(0),
                    JsonPrimitive(0),
                )
            )
        )
        assertEquals(0.0, uniformRating.calculateStandardDeviation())

        val splitRating = ComposeRating(
            element = JsonArray(
                listOf(
                    JsonPrimitive(10),
                    JsonPrimitive(0),
                    JsonPrimitive(0),
                    JsonPrimitive(0),
                    JsonPrimitive(0),
                    JsonPrimitive(0),
                    JsonPrimitive(0),
                    JsonPrimitive(0),
                    JsonPrimitive(0),
                    JsonPrimitive(10),
                )
            )
        )
        assertEquals(4.5, splitRating.calculateStandardDeviation())
    }
}
