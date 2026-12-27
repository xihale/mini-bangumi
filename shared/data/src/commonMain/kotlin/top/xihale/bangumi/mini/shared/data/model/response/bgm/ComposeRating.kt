package top.xihale.bangumi.mini.shared.data.model.response.bgm

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.toImmutableMap
import top.xihale.bangumi.mini.shared.core.utils.serialization.JsonElementSerializer
import top.xihale.bangumi.mini.shared.core.utils.toFixed
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.pow
import kotlin.math.sqrt

@Immutable
@Serializable
data class ComposeRating(
    @SerialName("rank") val rank: Int = 0,
    @SerialName("score") val score: Double = 0.0,
    @SerialName("total") val total: Int = 0,

    /**
     * private api 结构为 list
     * public  api 结构为 map
     */
    @SerialName("count") @Serializable(JsonElementSerializer::class) val element: JsonElement = JsonNull,
) {

    val count: List<Int>
        get() = when (element) {
            is JsonArray -> element.map { it.jsonPrimitive.intOrNull ?: 0 }
            is JsonObject -> element.values.map { it.jsonPrimitive.intOrNull ?: 0 }
            else -> emptyList()
        }

    /**
     * 各分段（1..10）评分人数不可变映射。
     */
    val displayRateCountMap: ImmutableMap<Int, Int>
        get() = count.mapIndexed { index, value -> (index + 1) to value }.toMap().toImmutableMap()

    /**
     * 记忆化各分段评分人数映射，避免在未变更时重复分配新 Map。
     *
     * @return 与当前评分数据对应的不可变评分人数映射。
     */
    @Composable
    fun rememberDisplayRateCountMap(): ImmutableMap<Int, Int> = remember(this) {
        displayRateCountMap
    }

    /**
     * 计算评分标准差。
     *
     * @return 保留两位小数的评分标准差；无评分人数时返回 `0.0`。
     */
    fun calculateStandardDeviation(): Double {
        val rateCountMap = displayRateCountMap
        val scoreMap = (1..10).associateWith { rateCountMap[it] ?: 0 }
        val totalPeople = scoreMap.values.sum().toDouble()
        return if (totalPeople == 0.0) 0.0 else {
            val mean = scoreMap.entries
                .sumOf { (score, people) -> score * people } / totalPeople

            val variance = scoreMap.entries
                .sumOf { (score, people) -> people * (score - mean).pow(2) } / totalPeople

            sqrt(variance).toFixed(2)
        }
    }

    /**
     * 评分标准差的记忆化结果。
     *
     * @return 保留两位小数的评分标准差。
     */
    @Composable
    fun rememberDisplayStandardDeviation(): Double = remember(this) {
        calculateStandardDeviation()
    }

    companion object {
        val Empty = ComposeRating()
    }
}
