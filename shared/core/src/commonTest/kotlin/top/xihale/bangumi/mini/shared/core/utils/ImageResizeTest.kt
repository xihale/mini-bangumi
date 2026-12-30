package top.xihale.bangumi.mini.shared.core.utils

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * [String.bgmImageUrl] 图片尺寸变体重写单元测试。
 */
class ImageResizeTest {

    @Test
    fun lainCoverUrlResizesForAllVariants() {
        val input = "http://lain.bgm.tv/r/400/pic/cover/m/3f/22/523141_ifKkU.jpg?r=12345"

        assertEquals(
            "https://lain.bgm.tv/r/100/pic/cover/l/3f/22/523141_ifKkU.jpg",
            input.bgmImageUrl(BgmImageVariant.GRID),
        )
        assertEquals(
            "https://lain.bgm.tv/r/200/pic/cover/l/3f/22/523141_ifKkU.jpg",
            input.bgmImageUrl(BgmImageVariant.S),
        )
        assertEquals(
            "https://lain.bgm.tv/r/400/pic/cover/l/3f/22/523141_ifKkU.jpg",
            input.bgmImageUrl(BgmImageVariant.M),
        )
        assertEquals(
            "https://lain.bgm.tv/r/800/pic/cover/l/3f/22/523141_ifKkU.jpg",
            input.bgmImageUrl(BgmImageVariant.L),
        )
        assertEquals(
            "https://lain.bgm.tv/r/1200/pic/cover/l/3f/22/523141_ifKkU.jpg",
            input.bgmImageUrl(BgmImageVariant.XL),
        )
        assertEquals(
            "https://lain.bgm.tv/pic/cover/l/3f/22/523141_ifKkU.jpg",
            input.bgmImageUrl(BgmImageVariant.ORIGINAL),
        )
    }

    @Test
    fun lainCharacterUrlPreservesGridCroppingAndStripsWxHResize() {
        val input = "https://lain.bgm.tv/r/200x200/pic/crt/s/28/e5/181459_crt_a8ITi.jpg"

        assertEquals(
            "https://lain.bgm.tv/pic/crt/g/28/e5/181459_crt_a8ITi.jpg",
            input.bgmImageUrl(BgmImageVariant.GRID),
        )
        assertEquals(
            "https://lain.bgm.tv/r/200/pic/crt/l/28/e5/181459_crt_a8ITi.jpg",
            input.bgmImageUrl(BgmImageVariant.S),
        )
        assertEquals(
            "https://lain.bgm.tv/r/400/pic/crt/l/28/e5/181459_crt_a8ITi.jpg",
            input.bgmImageUrl(BgmImageVariant.M),
        )
    }

    @Test
    fun apiUserAvatarUrlRewritesTypeQueryForAllVariants() {
        val input = "https://api.bgm.tv/v0/users/sai/avatar?type=large"

        assertEquals(
            "https://api.bgm.tv/v0/users/sai/avatar?type=small",
            input.bgmImageUrl(BgmImageVariant.GRID),
        )
        assertEquals(
            "https://api.bgm.tv/v0/users/sai/avatar?type=medium",
            input.bgmImageUrl(BgmImageVariant.S),
        )
        assertEquals(
            "https://api.bgm.tv/v0/users/sai/avatar?type=medium",
            input.bgmImageUrl(BgmImageVariant.M),
        )
        assertEquals(
            "https://api.bgm.tv/v0/users/sai/avatar?type=large",
            input.bgmImageUrl(BgmImageVariant.L),
        )
        assertEquals(
            "https://api.bgm.tv/v0/users/sai/avatar?type=large",
            input.bgmImageUrl(BgmImageVariant.XL),
        )
        assertEquals(
            "https://api.bgm.tv/v0/users/sai/avatar?type=large",
            input.bgmImageUrl(BgmImageVariant.ORIGINAL),
        )
    }

    @Test
    fun apiSubjectImageUrlRewritesTypeQueryForAllVariants() {
        val input = "https://api.bgm.tv/v0/subjects/12345/image?type=large"

        assertEquals(
            "https://api.bgm.tv/v0/subjects/12345/image?type=grid",
            input.bgmImageUrl(BgmImageVariant.GRID),
        )
        assertEquals(
            "https://api.bgm.tv/v0/subjects/12345/image?type=small",
            input.bgmImageUrl(BgmImageVariant.S),
        )
        assertEquals(
            "https://api.bgm.tv/v0/subjects/12345/image?type=common",
            input.bgmImageUrl(BgmImageVariant.M),
        )
        assertEquals(
            "https://api.bgm.tv/v0/subjects/12345/image?type=medium",
            input.bgmImageUrl(BgmImageVariant.L),
        )
        assertEquals(
            "https://api.bgm.tv/v0/subjects/12345/image?type=large",
            input.bgmImageUrl(BgmImageVariant.XL),
        )
        assertEquals(
            "https://api.bgm.tv/v0/subjects/12345/image?type=large",
            input.bgmImageUrl(BgmImageVariant.ORIGINAL),
        )
    }

    @Test
    fun apiBgmImageUrlHandlesMissingQueryExtraParamsHttpAndFragment() {
        assertEquals(
            "https://api.bgm.tv/v0/users/sai/avatar?type=small",
            "http://api.bgm.tv/v0/users/sai/avatar".bgmImageUrl(BgmImageVariant.GRID),
        )
        assertEquals(
            "https://api.bgm.tv/v0/subjects/42/image?foo=1&type=small&bar=2#top",
            "https://api.bgm.tv/v0/subjects/42/image?foo=1&type=large&bar=2#top".bgmImageUrl(BgmImageVariant.S),
        )
        assertEquals(
            "https://api.bgm.tv/v0/subjects/42/image?foo=1&type=common",
            "https://api.bgm.tv/v0/subjects/42/image?foo=1".bgmImageUrl(BgmImageVariant.M),
        )
    }

    @Test
    fun nonBangumiAndNonImageUrlsPassThroughUnchanged() {
        assertEquals("", "".bgmImageUrl(BgmImageVariant.S))
        assertEquals("   ", "   ".bgmImageUrl(BgmImageVariant.S))
        assertEquals(
            "https://example.com/avatar.jpg?type=large",
            "https://example.com/avatar.jpg?type=large".bgmImageUrl(BgmImageVariant.S),
        )
        assertEquals(
            "https://api.bgm.tv/v0/episodes/123?type=large",
            "https://api.bgm.tv/v0/episodes/123?type=large".bgmImageUrl(BgmImageVariant.S),
        )
    }
}
