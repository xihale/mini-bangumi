package top.xihale.bangumi.mini.shared.ui.component.image

import coil3.intercept.Interceptor
import coil3.network.httpHeaders
import coil3.request.ImageResult
import top.xihale.bangumi.mini.shared.core.utils.blankImageUrlRegex
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeSetting
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders

/**
 * Coil 图片请求拦截器，用于修复巡礼图域名、为豆瓣图片注入 UA 与 Accept 头，以及过滤 Bangumi 缺省图。
 *
 * @param douBanUaProvider 提供豆瓣图片请求使用的 User-Agent 字符串
 */
class ImageInterceptor(
    private val douBanUaProvider: () -> String = { ComposeSetting.NetworkConfig.Default.douBanUA },
) : Interceptor {

    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
        val data = chain.request.data
        if (data !is String) return chain.proceed()

        // 巡礼图片修复
        if (data.contains("image.anitabi.cn")) {
            return chain.withRequest(
                chain.request
                    .newBuilder()
                    .data(data.replace("image.anitabi.cn", "image-anitabi.magiconch.com"))
                    .build()
            ).proceed()
        }

        // 豆瓣数据图片特殊处理
        if (data.contains("douban")) {
            return chain.withRequest(
                chain.request
                    .newBuilder()
                    .httpHeaders(
                        chain.request.httpHeaders.newBuilder()
                            .set(HttpHeaders.Accept, ContentType.Image.Any.toString())
                            .set(HttpHeaders.UserAgent, douBanUaProvider())
                            .build()
                    )
                    .build()
            ).proceed()
        }

        // 去除 Bgm.TV 缺省图，正常图片直接透传避免重复构建请求对象
        if (!blankImageUrlRegex.matches(data)) return chain.proceed()

        return chain.withRequest(
            chain.request
                .newBuilder()
                .data("")
                .build()
        ).proceed()
    }
}