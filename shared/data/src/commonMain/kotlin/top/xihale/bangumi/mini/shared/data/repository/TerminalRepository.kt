package top.xihale.bangumi.mini.shared.data.repository

import androidx.compose.runtime.Stable
import top.xihale.bangumi.mini.shared.data.model.response.bgm.terminal.ComposeTerminalMessage
import top.xihale.bangumi.mini.shared.data.model.response.bgm.terminal.ComposeTerminalPersonality
import top.xihale.bangumi.mini.shared.data.model.response.bgm.terminal.ComposeTerminalSpeech

@Stable
interface TerminalRepository {
    suspend fun fetchPersonalities(creator: String? = null): Result<List<ComposeTerminalPersonality>>

    suspend fun fetchSpeeches(curPsn: Long, all: Boolean? = null): Result<List<ComposeTerminalSpeech>>

    suspend fun submitCreatePersonality(name: String): Result<ComposeTerminalMessage>

    suspend fun submitCreateSpeech(speech: String, curPsn: Long): Result<ComposeTerminalMessage>
}
