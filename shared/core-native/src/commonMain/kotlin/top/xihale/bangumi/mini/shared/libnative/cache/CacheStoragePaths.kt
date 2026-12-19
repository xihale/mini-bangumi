package top.xihale.bangumi.mini.shared.libnative.cache

/**
 * 跨平台缓存目录与文件系统辅助工具。
 */
expect object CacheStoragePaths {
    /**
     * 获取多级缓存 L2 持久化目录绝对路径。
     */
    fun multiCacheDir(): String

    /**
     * 获取 HTTP 磁盘缓存目录绝对路径。
     */
    fun httpCacheDir(): String

    /**
     * 获取图片磁盘缓存目录绝对路径。
     */
    fun imageCacheDir(): String

    /**
     * 递归计算指定目录及其子文件的总字节数。
     *
     * @param path 目录绝对路径。
     * @return 目录总大小（字节），目录不存在时返回 `0`。
     */
    fun calculateDirectorySize(path: String): Long

    /**
     * 清空指定目录下的所有内容并重新确保目录存在。
     *
     * @param path 目录绝对路径。
     * @return 实际释放的字节数。
     */
    fun deleteDirectoryContents(path: String): Long
}
