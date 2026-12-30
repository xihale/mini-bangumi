package top.xihale.bangumi.mini.shared.libnative.sni

/**
 * 为 WebView 流量提供反 SNI 分片能力的本地回环代理。
 *
 * @param initialHosts 初始自定义 Hosts 映射表
 * @param tlsFragmentationDomains 需要启用 TLS ClientHello 分片的域名集合
 * @param connectTimeoutMillis 连接上游服务器的超时时间（毫秒）
 * @param headerTimeoutMillis 读取代理请求头的超时时间（毫秒）
 * @param errorHandler 代理运行或配置异常时的错误回调
 */
expect class AntiSniWebProxy(
    initialHosts: Map<String, List<String>>,
    tlsFragmentationDomains: Collection<String>,
    connectTimeoutMillis: Int,
    headerTimeoutMillis: Int,
    errorHandler: (Throwable) -> Unit,
) : AutoCloseable {

    /**
     * 在当前线程同步启动本地代理并触发 WebView 代理覆写。
     */
    fun start(): Int

    /**
     * 在 IO 调度器上绑定本地代理端口，并挂起直至 WebView 代理覆写生效。
     */
    suspend fun startAsync(): Int

    /**
     * 停止本地代理、关闭活跃隧道并清理 WebView 代理覆写。
     */
    override fun close()
}