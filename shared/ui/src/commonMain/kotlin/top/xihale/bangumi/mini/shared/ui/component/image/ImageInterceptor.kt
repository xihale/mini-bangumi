package top.xihale.bangumi.mini.shared.ui.component.image

import coil3.intercept.Interceptor
import coil3.network.httpHeaders
import coil3.request.ImageResult
import top.xihale.bangumi.mini.shared.core.utils.blankImageUrlRegex
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders

object ImageInterceptor : Interceptor {
    private const val DOU_BAN_UA =
        "api-client/1 com.douban.frodo/7.133.0(361) Android/36  udid/1741fb3b9fbeccd7ab183ae025c88b0be11b41b5  douban_udid/25066f2ce5455eae4feec44dc5dfe1c3fb0fb873 model/25098PN5AC brand/Xiaomi  rom/miui6  network/wifi  platform/mobile  foldable/0 nd/1 product/pandora vendor/Xiaomi udid/1741fb3b9fbeccd7ab183ae025c88b0be11b41b5"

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
                            .set(HttpHeaders.UserAgent, DOU_BAN_UA)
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