package top.xihale.bangumi.mini.shared.libnative

import android.content.pm.PackageInfo
import android.os.Build

/**
 * Android 当前应用版本信息。
 */
actual object AppVersion {
    @Volatile
    private var cachedPackageInfo: PackageInfo? = null

    private fun currentPackageInfo(): PackageInfo? {
        cachedPackageInfo?.let { return it }
        return runCatching {
            application.packageManager.getPackageInfo(application.packageName, 0)
        }.getOrNull()?.also { cachedPackageInfo = it }
    }

    actual val versionCode: Long
        get() = currentPackageInfo()?.let { info ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                info.versionCode.toLong()
            }
        } ?: 0L

    actual val versionName: String
        get() = currentPackageInfo()?.versionName.orEmpty()
}
