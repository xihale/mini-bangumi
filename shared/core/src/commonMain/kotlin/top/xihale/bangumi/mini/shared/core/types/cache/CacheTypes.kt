package top.xihale.bangumi.mini.shared.core.types.cache

import androidx.annotation.IntDef
import androidx.annotation.StringDef

/**
 * 多级缓存读取策略。
 *
 * - [CACHE_FIRST]: 优先读取缓存，未命中或已过期时回源网络。
 * - [NETWORK_FIRST]: 优先请求网络，失败时回退至本地缓存。
 * - [STALE_WHILE_REVALIDATE]: 命中缓存立即返回，若处于过期可刷新窗口则在后台静默回源更新。
 * - [CACHE_ONLY]: 仅读取本地缓存，不触发网络请求。
 * - [NETWORK_ONLY]: 跳过缓存读取，直接请求网络并按配置写入缓存。
 */
@IntDef(
    CachePolicy.CACHE_FIRST,
    CachePolicy.NETWORK_FIRST,
    CachePolicy.STALE_WHILE_REVALIDATE,
    CachePolicy.CACHE_ONLY,
    CachePolicy.NETWORK_ONLY,
)
@Retention(AnnotationRetention.SOURCE)
annotation class CachePolicy {
    companion object {
        const val CACHE_FIRST = 0
        const val NETWORK_FIRST = 1
        const val STALE_WHILE_REVALIDATE = 2
        const val CACHE_ONLY = 3
        const val NETWORK_ONLY = 4
    }
}

/**
 * 缓存数据作用域，用于在登出或账号切换时按作用域批量失效。
 *
 * - [GLOBAL]: 与登录态无关的全局公共数据。
 * - [USER]: 与当前登录用户强绑定的个人数据。
 */
@IntDef(
    CacheScope.GLOBAL,
    CacheScope.USER,
)
@Retention(AnnotationRetention.SOURCE)
annotation class CacheScope {
    companion object {
        const val GLOBAL = 0
        const val USER = 1
    }
}

/**
 * 缓存命中或数据来源层级。
 *
 * - [NONE]: 未命中任何层且无数据返回。
 * - [MEMORY]: 命中 L1 内存 LRU 缓存。
 * - [DISK]: 命中 L2 持久化磁盘缓存。
 * - [NETWORK]: 通过回源网络请求获得。
 */
@IntDef(
    CacheLayer.NONE,
    CacheLayer.MEMORY,
    CacheLayer.DISK,
    CacheLayer.NETWORK,
)
@Retention(AnnotationRetention.SOURCE)
annotation class CacheLayer {
    companion object {
        const val NONE = 0
        const val MEMORY = 1
        const val DISK = 2
        const val NETWORK = 3
    }
}

/**
 * 缓存命名空间，用于业务隔离、统计与按模块清理。
 */
@StringDef(
    CacheNamespace.DEFAULT,
    CacheNamespace.HOME,
    CacheNamespace.SUBJECT,
    CacheNamespace.MONO,
    CacheNamespace.USER,
    CacheNamespace.CALENDAR,
    CacheNamespace.GALLERY,
    CacheNamespace.BROWSER,
    CacheNamespace.DOUBAN,
    CacheNamespace.API,
    CacheNamespace.INDEX,
)
@Retention(AnnotationRetention.SOURCE)
annotation class CacheNamespace {
    companion object {
        const val DEFAULT = "default"
        const val HOME = "home"
        const val SUBJECT = "subject"
        const val MONO = "mono"
        const val USER = "user"
        const val CALENDAR = "calendar"
        const val GALLERY = "gallery"
        const val BROWSER = "browser"
        const val DOUBAN = "douban"
        const val API = "api"
        const val INDEX = "index"
    }
}

/**
 * 多级缓存默认配置常量，集中管理容量、TTL 与版本阈值，避免魔法值分散。
 */
object CacheDefaults {
    /**
     * L1 内存 LRU 最大缓存条目数。
     */
    const val DEFAULT_L1_MAX_ENTRIES = 128

    /**
     * L1 内存 LRU 最大占用字节数（16 MiB）。
     */
    const val DEFAULT_L1_MAX_BYTES = 16L * 1024 * 1024

    /**
     * L2 磁盘缓存最大条目数。
     */
    const val DEFAULT_L2_MAX_ENTRIES = 1000

    /**
     * L2 磁盘缓存最大占用字节数（128 MiB）。
     */
    const val DEFAULT_L2_MAX_BYTES = 128L * 1024 * 1024

    /**
     * 缓存硬过期时间（24 小时，单位毫秒）。
     */
    const val DEFAULT_TTL_MS = 24L * 60 * 60 * 1000

    /**
     * 缓存软过期时间，用于 SWR 后台静默刷新判断（10 分钟，单位毫秒）。
     */
    const val DEFAULT_STALE_TTL_MS = 10L * 60 * 1000

    /**
     * HTTP 磁盘缓存最大占用字节数（64 MiB）。
     */
    const val DEFAULT_HTTP_CACHE_MAX_BYTES = 64L * 1024 * 1024

    /**
     * 默认缓存数据序列化 Schema 版本号。
     */
    const val DEFAULT_SCHEMA_VERSION = 1

    /**
     * [PersonalStateStore] 各映射容器最大保留条目数。
     */
    const val DEFAULT_MAX_PERSONAL_ENTRIES = 500

    /**
     * 单条 L2 缓存允许写入的最大字节数（4 MiB）。
     */
    const val DEFAULT_MAX_ENTRY_BYTES = 4L * 1024 * 1024

    /**
     * 列表打开时触发后台静默刷新的防抖冷却时长（60 秒，单位毫秒）。
     */
    const val DEFAULT_LIST_REFRESH_DEBOUNCE_MS = 60L * 1000

    /**
     * 列表后台刷新失败后的重试退避时长（10 秒，单位毫秒）。
     */
    const val DEFAULT_LIST_CACHE_FAILURE_BACKOFF_MS = 10L * 1000

    /**
     * 分页列表首屏快照最大缓存条目数。
     */
    const val DEFAULT_LIST_CACHE_MAX_ITEMS = 40

    /**
     * 好友列表快照最大缓存条目数。
     */
    const val DEFAULT_FRIEND_CACHE_MAX_ITEMS = 200
}
