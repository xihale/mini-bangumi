package top.xihale.bangumi.mini.shared.libnative.cache

import top.xihale.bangumi.mini.shared.libnative.application
import java.io.File

private const val DIR_MULTI_CACHE = "multi_cache"
private const val DIR_HTTP_CACHE = "http_cache"
private const val DIR_IMAGE_CACHE = "image_cache_6"

/**
 * Android 平台缓存目录与文件系统辅助工具实现。
 */
actual object CacheStoragePaths {
    actual fun multiCacheDir(): String {
        return File(application.cacheDir, DIR_MULTI_CACHE).apply { mkdirs() }.absolutePath
    }

    actual fun httpCacheDir(): String {
        return File(application.cacheDir, DIR_HTTP_CACHE).apply { mkdirs() }.absolutePath
    }

    actual fun imageCacheDir(): String {
        return File(application.cacheDir, DIR_IMAGE_CACHE).apply { mkdirs() }.absolutePath
    }

    actual fun calculateDirectorySize(path: String): Long {
        val dir = File(path)
        if (!dir.exists()) return 0L
        return if (dir.isFile) {
            dir.length()
        } else {
            dir.walkTopDown()
                .filter { it.isFile }
                .sumOf { it.length() }
        }
    }

    actual fun deleteDirectoryContents(path: String): Long {
        val dir = File(path)
        if (!dir.exists()) {
            dir.mkdirs()
            return 0L
        }
        val freedBytes = calculateDirectorySize(path)
        dir.listFiles()?.forEach { child ->
            runCatching { child.deleteRecursively() }
        }
        dir.mkdirs()
        return freedBytes
    }
}
