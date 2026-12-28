package top.xihale.bangumi.mini.shared.core.exception

import kotlinx.io.IOException

/**
 * DoH 域名解析超时异常。
 *
 * 仅在调试日志中保留超时域名，面向用户的文案由 [top.xihale.bangumi.mini.shared.core.utils.toUiError] 统一映射。
 *
 * @param hostname 解析超时的目标域名。
 * @param cause 可选的底层异常原因。
 */
class DnsTimeoutException(
    val hostname: String,
    cause: Throwable? = null,
) : IOException("DNS query timed out for $hostname", cause)
