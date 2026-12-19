package top.xihale.bangumi.mini.shared.data.model.response.bgm

import androidx.compose.runtime.Immutable
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_unknown
import top.xihale.bangumi.mini.shared.core.types.CareerType
import top.xihale.bangumi.mini.shared.core.types.CharacterType
import top.xihale.bangumi.mini.shared.core.types.PersonType
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeDateLong
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.constant.WebConstant
import top.xihale.bangumi.mini.shared.data.manager.bbcodeToHtml
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Immutable
@Serializable
data class ComposeMono(
    @SerialName("comment") val comment: Int = 0,
    @SerialName("id") val id: Long = 0,
    @SerialName("images") val images: ComposeImages = ComposeImages.Empty,
    @SerialName("info") val info: String = "",
    @SerialName("lock") val lock: Boolean = false,
    @SerialName("name") val name: String = "",
    @SerialName("nameCN") val nameCN: String = "",
    @SerialName("nsfw") val nsfw: Boolean = false,
    @SerialName("updatedAt") val updatedAt: SerializeDateLong = 0,
    @SerialName("collectedAt") val collectedAt: SerializeDateLong = 0,
    @SerialName("collects") val collects: Int = 0,
    @SerialName("redirect") val redirect: Long = 0,
    @SerialName("summary") val summary: String = "",

    /**
     * Detail info
     */
    @SerialName("infobox") val infobox: List<ComposeInfobox> = listOf(),

    /**
     * Only for person
     */
    @SerialName("type") @PersonType val type: Int = PersonType.UNKNOWN,

    /**
     * Only for person
     *
     * value: "seiyu" or ["seiyu","artist"]
     */
    @SerialName("career")
    val career: SerializeList<String> = persistentListOf(),

    /**
     * Only for character
     */
    @SerialName("role") @CharacterType val role: Int = CharacterType.UNKNOWN,

    /**
     * 本地内容扩展
     */
    @SerialName("webInfo")
    val webInfo: ComposeMonoWebInfo = ComposeMonoWebInfo.Empty,
) {
    val displayName = nameCN.ifBlank { name }

    /**
     * 职业
     */
    val displayCareer = career
        .mapNotNull { CareerType.string(it).takeIf { resource -> resource != Res.string.global_unknown } }
        .toImmutableList()

    fun shareUrl(@MonoType type: Int): String {
        return if (type == MonoType.PERSON) {
            WebConstant.URL_BASE_WEB + "person/$id"
        } else {
            WebConstant.URL_BASE_WEB + "character/$id"
        }
    }

    fun normalized(): ComposeMono {
        return copy(summary = summary.bbcodeToHtml())
    }

    companion object {
        val Empty = ComposeMono()
    }
}
