@file:OptIn(ExperimentalSerializationApi::class)

package top.xihale.bangumi.mini.shared.data.model.response.bgm

import androidx.compose.runtime.Immutable
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Immutable
@Serializable
data class ComposeStatus(
    @SerialName("status") val status: String = "",
    @SerialName("id") val id: Long = 0,
)
