@file:OptIn(ExperimentalSerializationApi::class)

package top.xihale.bangumi.mini.shared.data.model.response.bgm

import androidx.compose.runtime.Immutable
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Clock

@Immutable
@Serializable
data class ComposeStatus(
    @SerialName("status") val status: String = "",
    @SerialName("id") val id: Long = 0,
)


@Immutable
@Serializable
data class ComposeEmptyBody(
    @SerialName("_") val seq: Long = Clock.System.now().toEpochMilliseconds(),
    @SerialName("message") val message: String = "",
) {
    companion object {
        val Empty = ComposeEmptyBody()
    }
}