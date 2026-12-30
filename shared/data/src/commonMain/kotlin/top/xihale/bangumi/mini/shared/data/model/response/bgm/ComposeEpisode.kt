@file:OptIn(ExperimentalSerializationApi::class)

package top.xihale.bangumi.mini.shared.data.model.response.bgm

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.app_widget_first_play
import top.xihale.bangumi.mini.core_resource.resources.global_unknown
import top.xihale.bangumi.mini.shared.core.types.CollectionEpisodeType
import top.xihale.bangumi.mini.shared.core.types.EpisodeType
import top.xihale.bangumi.mini.shared.core.utils.formatMills
import top.xihale.bangumi.mini.shared.core.utils.localDayBounds
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeDateLong
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.core.utils.toTrimString
import top.xihale.bangumi.mini.shared.data.manager.bbcodeToHtml
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import kotlinx.collections.immutable.toPersistentList
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlinx.serialization.json.JsonNames
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

/**
 * [ComposeEpisode]
 *
 * @since 2025/5/8
 */
@Immutable
@Serializable
data class ComposeEpisode(
    @SerialName("comment") val commentCount: Int = 0,
    @SerialName("desc") val description: String = "",
    @SerialName("disc") val discNumber: Int = 0,
    @SerialName("duration") val duration: String = "",
    @SerialName("ep") val episodeNumber: Double = 0.0,
    @SerialName("id") val id: Long = 0,
    @SerialName("name") val name: String = "",
    @SerialName("name_cn") @JsonNames("name_cn", "nameCN", "nameCn") val chineseName: String = "",
    @SerialName("sort") val sortOrder: Double = 0.0,
    @SerialName("subject_id") @JsonNames("subjectID", "subject_id") val subjectId: Long = 0,
    @SerialName("subject") val subject: ComposeSubject = ComposeSubject.Empty,
    @SerialName("type") @field:EpisodeType val episodeType: Int = 0,
    @SerialName("airdate") val airdate: String = "",
    @SerialName("collection") val collection: EpCollection = EpCollection.Empty,


    /**
     * Local fields
     */
    @SerialName("splitter") val splitter: String = "",
) {
    val key = id.toString() + splitter

    /**
     * 预解析后的放送时间戳（毫秒），空白或非法日期为 `0L`。
     * 标记 [Transient] 以保持 JSON 序列化格式与 Compose 不可变稳定性不变。
     */
    @Transient
    val airdateMillis: Long = airdate.formatMills()

    val displayName: String
        get() = chineseName.ifBlank { name }.ifBlank { "？" }

    val displayTitle: String
        get() = buildString {
            append(sortOrder.toTrimString())
            append(". ")
            append(displayName)
        }

    /**
     * 判断剧集在指定参考时间点是否已放送。
     *
     * @param nowMillis 当前参考时间戳（毫秒）。
     */
    fun isAiredAt(nowMillis: Long): Boolean {
        val millis = airdateMillis
        return millis > 0L && nowMillis > millis
    }

    /**
     * 判断剧集是否落入指定本地自然日区间 `[dayStartMillis, nextDayStartMillis)` 内（即当日放送）。
     *
     * @param dayStartMillis 当日零点时间戳（毫秒，包含）。
     * @param nextDayStartMillis 次日零点时间戳（毫秒，不包含）。
     */
    fun isAiringOn(dayStartMillis: Long, nextDayStartMillis: Long): Boolean {
        val millis = airdateMillis
        return millis > 0L && millis in dayStartMillis until nextDayStartMillis
    }

    val isAired: Boolean
        @Composable
        get() = remember(airdateMillis) {
            isAiredAt(Clock.System.now().toEpochMilliseconds())
        }

    val isAiring: Boolean
        @Composable
        get() = remember(airdateMillis) {
            val (dayStartMillis, nextDayStartMillis) = Clock.System.now().toEpochMilliseconds().localDayBounds()
            isAiringOn(dayStartMillis, nextDayStartMillis)
        }

    fun normalized(): ComposeEpisode {
        return copy(description = description.bbcodeToHtml())
    }

    @Composable
    fun rememberDisplaySubtitle(): String {
        val tip = stringResource(Res.string.app_widget_first_play)
        val unknown = stringResource(Res.string.global_unknown)
        return remember(this) {
            buildString {
                append(tip)
                append(airdate.ifBlank { unknown })
                if (duration.isNotBlank()) {
                    append("\u3000")
                    append(duration)
                }
            }
        }
    }

    @Immutable
    @Serializable
    data class EpCollection(
        @SerialName("updated_at") @JsonNames("updated_at", "updatedAt") val updatedAt: SerializeDateLong = 0,

        @SerialName("status")
        @field:CollectionEpisodeType
        val status: Int = CollectionEpisodeType.UNKNOWN,
    ) {
        companion object {
            val Empty = EpCollection()
        }
    }

    companion object Companion {
        val Empty = ComposeEpisode()
    }
}


/**
 * 查找列表中下一话已放送或当日放送、但尚未标记观看状态的正片剧集标识。
 *
 * @param episodes 剧集列表。
 * @param nowMillis 当前参考时间戳（毫秒）。
 * @param dayStartMillis 当日零点时间戳（毫秒，包含）。
 * @param nextDayStartMillis 次日零点时间戳（毫秒，不包含）。
 */
fun findNextToWatchEpisodeKey(
    episodes: List<ComposeEpisode>,
    nowMillis: Long,
    dayStartMillis: Long,
    nextDayStartMillis: Long,
): String? {
    for (i in episodes.indices) {
        val ep = episodes[i]
        if (
            ep.splitter.isEmpty() &&
            ep.episodeType == EpisodeType.TYPE_MAIN &&
            ep.collection.status == CollectionEpisodeType.UNKNOWN &&
            (ep.isAiredAt(nowMillis) || ep.isAiringOn(dayStartMillis, nextDayStartMillis))
        ) {
            return ep.key
        }
    }
    return null
}

/**
 * 添加类型分隔符号
 */
fun List<ComposeEpisode>.grouped(): SerializeList<ComposeEpisode> {
    val items = arrayListOf<ComposeEpisode>()
    var lastType = EpisodeType.TYPE_MAIN
    for (it in this) {
        if (it.episodeType == lastType || it.episodeType == EpisodeType.TYPE_MAIN) {
            items.add(it)
            continue
        }
        items.add(
            ComposeEpisode(
                episodeType = it.episodeType,
                splitter = EpisodeType.toAbbrType(it.episodeType)
            )
        )
        items.add(it)
        lastType = it.episodeType
    }
    return items.toPersistentList()
}