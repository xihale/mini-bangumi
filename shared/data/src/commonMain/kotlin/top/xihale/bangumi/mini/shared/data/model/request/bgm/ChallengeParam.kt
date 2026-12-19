package top.xihale.bangumi.mini.shared.data.model.request.bgm

import androidx.compose.runtime.Immutable

@Immutable
data class ChallengeParam(
    val codeVerifier: String,
    val codeChallenge: String,
)
