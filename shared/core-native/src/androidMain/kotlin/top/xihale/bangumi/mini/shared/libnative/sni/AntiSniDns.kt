package top.xihale.bangumi.mini.shared.libnative.sni

import okhttp3.Dns
import java.net.Inet4Address
import java.net.InetAddress
import java.net.UnknownHostException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * 支持自定义 Hosts 映射与系统 DNS 短期缓存的 OkHttp [Dns] 实现。
 *
 * 对命中自定义 Hosts 的域名直接绑定物理 IP 与逻辑域名；对未命中的域名回退至 [delegate]
 * 并使用带 TTL（默认 5 分钟）与容量上限的有界内存缓存，避免重复触发慢速系统 DNS 查询。
 *
 * @param initialHosts 初始自定义 Hosts 映射表。
 * @param delegate 自定义 Hosts 未命中时的回退 DNS 实现。
 * @param cacheTtlMillis 系统 DNS 缓存有效期（毫秒）。
 * @param maxCacheEntries 系统 DNS 缓存最大条目数。
 * @param nowNanos 可注入的单调时钟函数（纳秒），默认取 [System.nanoTime]。
 */
class AntiSniDns(
    initialHosts: Map<String, List<String>> = emptyMap(),
    private val delegate: Dns = Dns.SYSTEM,
    private val cacheTtlMillis: Long = SYSTEM_DNS_CACHE_TTL_MS,
    private val maxCacheEntries: Int = MAX_SYSTEM_DNS_CACHE_ENTRIES,
    private val nowNanos: () -> Long = { System.nanoTime() },
) : Dns {
    private val writeLock = Any()
    @Volatile
    private var hostsSnapshot: Map<String, List<String>> = initialHosts.toMap()
    private val systemDnsCache = ConcurrentHashMap<String, CacheEntry>()

    /**
     * 清空临时的系统 DNS 解析缓存。
     */
    fun clearSystemDnsCache() {
        systemDnsCache.clear()
    }

    /**
     * 动态设置或更新单个域名的 IP 映射，并清理对应系统 DNS 缓存。
     *
     * @param hostname 目标域名。
     * @param ips 绑定的 IP 地址列表。
     */
    fun setHost(hostname: String, vararg ips: String) {
        synchronized(writeLock) {
            hostsSnapshot = hostsSnapshot + (hostname to ips.toList())
        }
        systemDnsCache.remove(hostname.lowercase())
    }

    /**
     * 批量更新 Hosts 映射表；仅在映射实际变化时清空系统 DNS 缓存，避免客户端懒加载误清热缓存。
     *
     * @param newHosts 新的 Hosts 映射表。
     */
    fun updateHosts(newHosts: Map<String, List<String>>) {
        val changed = synchronized(writeLock) {
            val next = newHosts.toMap()
            if (next == hostsSnapshot) {
                false
            } else {
                hostsSnapshot = next
                true
            }
        }
        if (changed) {
            systemDnsCache.clear()
        }
    }

    /**
     * 移除特定域名的自定义映射，并清理对应系统 DNS 缓存。
     *
     * @param hostname 待移除映射的域名。
     */
    fun removeHost(hostname: String) {
        synchronized(writeLock) {
            if (hostname in hostsSnapshot) {
                hostsSnapshot = hostsSnapshot - hostname
            }
        }
        systemDnsCache.remove(hostname.lowercase())
    }

    /**
     * 清空系统 DNS 内存缓存。
     */
    fun clearCache() {
        systemDnsCache.clear()
    }

    override fun lookup(hostname: String): List<InetAddress> {
        val customIps = hostsSnapshot[hostname]

        // 若命中自定义 Hosts，优先解析预置 IP 列表
        if (!customIps.isNullOrEmpty()) {
            val addresses = customIps.mapNotNull { ip ->
                try {
                    // 使用 getByAddress 绑定物理 IP 与逻辑 Hostname，避免二次 DNS 递归查询
                    InetAddress.getByAddress(hostname, InetAddress.getByName(ip).address)
                } catch (_: Exception) {
                    null
                }
            }

            if (addresses.isNotEmpty()) {
                return addresses
            }
        }

        // 未命中或自定义 IP 格式无效时，先查有界 TTL 内存缓存
        val cacheKey = hostname.lowercase()
        val now = nowNanos()
        val cached = systemDnsCache[cacheKey]
        if (cached != null && now < cached.expiresAtNanos) {
            return cached.addresses
        }

        // 缓存未命中或已过期，回退到系统默认 DNS 并将 IPv4 排在前面以降低双栈卡顿
        return try {
            val resolved = delegate.lookup(hostname)
                .sortedBy { if (it is Inet4Address) 0 else 1 }
            if (resolved.isNotEmpty()) {
                putSystemDnsCache(cacheKey, resolved, now)
            }
            resolved
        } catch (e: Exception) {
            throw UnknownHostException("Unable to resolve host: $hostname. Cause: ${e.message}")
        }
    }

    private fun putSystemDnsCache(
        cacheKey: String,
        addresses: List<InetAddress>,
        now: Long,
    ) {
        if (systemDnsCache.size >= maxCacheEntries && !systemDnsCache.containsKey(cacheKey)) {
            // 先清理过期条目；若仍达到上限则移除最早过期项，保证内存有界
            val iterator = systemDnsCache.entries.iterator()
            while (iterator.hasNext()) {
                if (now >= iterator.next().value.expiresAtNanos) {
                    iterator.remove()
                }
            }
            if (systemDnsCache.size >= maxCacheEntries) {
                val oldestKey = systemDnsCache.entries.minByOrNull { it.value.expiresAtNanos }?.key
                if (oldestKey != null) {
                    systemDnsCache.remove(oldestKey)
                }
            }
        }
        val expiresAtNanos = now + TimeUnit.MILLISECONDS.toNanos(cacheTtlMillis)
        systemDnsCache[cacheKey] = CacheEntry(addresses = addresses, expiresAtNanos = expiresAtNanos)
    }

    private data class CacheEntry(
        val addresses: List<InetAddress>,
        val expiresAtNanos: Long,
    )

    companion object {
        private const val SYSTEM_DNS_CACHE_TTL_MS = 5 * 60_000L
        private const val MAX_SYSTEM_DNS_CACHE_ENTRIES = 100
    }
}
