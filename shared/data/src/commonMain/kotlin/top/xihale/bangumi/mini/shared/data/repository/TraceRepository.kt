package top.xihale.bangumi.mini.shared.data.repository

import top.xihale.bangumi.mini.shared.data.model.response.trace.ComposeTraceCharacter
import top.xihale.bangumi.mini.shared.data.model.response.trace.ComposeTraceMoe
import top.xihale.bangumi.mini.shared.data.model.response.trace.ComposeTraceName

/**
 * [TraceRepository]
 *
 * @since 2025/5/15
 */
interface TraceRepository {
    suspend fun fetchAniTitleMapByEmbed(): Result<List<ComposeTraceName>>

    suspend fun fetchSubjectInfoFromImage(byteArray: ByteArray): Result<ComposeTraceMoe>

    suspend fun fetchCharacterInfoFromImage(
        byteArray: ByteArray,
        model: String,
        aiDetect: Boolean = false,
        showMulti: Boolean = true,
    ): Result<ComposeTraceCharacter>
}