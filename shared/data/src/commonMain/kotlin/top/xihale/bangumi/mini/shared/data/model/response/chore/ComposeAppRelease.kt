package top.xihale.bangumi.mini.shared.data.model.response.chore

import androidx.compose.runtime.Immutable
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * GitHub 应用发布信息。
 */
@Immutable
@Serializable
data class ComposeAppRelease(
    @SerialName("tag_name") val tagName: String = "",
    @SerialName("name") val name: String = "",
    @SerialName("body") val body: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    @SerialName("prerelease") val isPreRelease: Boolean = false,
    @SerialName("draft") val isDraft: Boolean = false,
    @SerialName("published_at") val publishedAt: String = "",
) {
    /**
     * 判断发布版本是否高于当前应用版本。
     *
     * 优先比较发布说明中工作流写入的 `versionCode`；若缺失则回退至 SemVer 标签比较
     * （兼容 `v0.0.1-beta.1` 等预发布标签与手动创建的 Release）。
     *
     * @param currentVersionCode 当前应用版本号
     * @param currentVersionName 当前应用版本名
     */
    fun isNewerThan(
        currentVersionCode: Long,
        currentVersionName: String = "",
    ): Boolean {
        val remoteCode = releaseVersionCode()
        if (remoteCode > 0L && currentVersionCode > 0L) {
            return remoteCode > currentVersionCode
        }
        val remoteVersion = parseSemVer(tagName) ?: return false
        val localVersion = parseSemVer(currentVersionName) ?: return false
        return remoteVersion > localVersion
    }

    /**
     * 从发布说明中读取工作流写入的 versionCode。
     */
    fun releaseVersionCode(): Long =
        VERSION_CODE_REGEX.find(body)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L

    /**
     * 轻量 SemVer 表示（仅支持 `MAJOR.MINOR.PATCH[-prerelease]`）。
     */
    data class SemVer(
        val major: Int,
        val minor: Int,
        val patch: Int,
        val preRelease: List<String>,
    ) : Comparable<SemVer> {
        override fun compareTo(other: SemVer): Int {
            major.compareTo(other.major).takeIf { it != 0 }?.let { return it }
            minor.compareTo(other.minor).takeIf { it != 0 }?.let { return it }
            patch.compareTo(other.patch).takeIf { it != 0 }?.let { return it }
            if (preRelease.isEmpty() && other.preRelease.isEmpty()) return 0
            if (preRelease.isEmpty()) return 1
            if (other.preRelease.isEmpty()) return -1
            val count = minOf(preRelease.size, other.preRelease.size)
            for (i in 0 until count) {
                val a = preRelease[i]
                val b = other.preRelease[i]
                val aNum = a.toIntOrNull()
                val bNum = b.toIntOrNull()
                val cmp = when {
                    aNum != null && bNum != null -> aNum.compareTo(bNum)
                    aNum != null -> -1
                    bNum != null -> 1
                    else -> a.compareTo(b)
                }
                if (cmp != 0) return cmp
            }
            return preRelease.size.compareTo(other.preRelease.size)
        }
    }

    companion object {
        private val VERSION_CODE_REGEX = Regex("""versionCode[：:]\s*(\d+)""")
        private val SEMVER_REGEX = Regex("""^[vV]?(\d+)\.(\d+)(?:\.(\d+))?(?:-([0-9A-Za-z.-]+))?$""")

        /**
         * 解析 `v0.0.1-beta.1` 等 SemVer 版本字符串。
         *
         * @param raw 原始版本名或 Git tag
         */
        fun parseSemVer(raw: String): SemVer? {
            val match = SEMVER_REGEX.matchEntire(raw.trim()) ?: return null
            val major = match.groupValues[1].toIntOrNull() ?: return null
            val minor = match.groupValues[2].toIntOrNull() ?: return null
            val patch = match.groupValues[3].toIntOrNull() ?: 0
            val preRelease = match.groupValues[4]
                .takeIf { it.isNotEmpty() }
                ?.split('.')
                ?.filter { it.isNotEmpty() }
                ?: emptyList()
            return SemVer(major, minor, patch, preRelease)
        }

        val Empty = ComposeAppRelease()
    }
}
