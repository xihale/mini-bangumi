package top.xihale.bangumi.mini.shared.data.model.response.bgm

import top.xihale.bangumi.mini.shared.data.constant.userImage
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * [ComposeImages]、[userImage] 及搜索结果头像回退尺寸变体单元测试。
 */
class ComposeImagesTest {

    @Test
    fun userImageDefaultsToMediumInsteadOfLarge() {
        assertEquals(
            "https://api.bgm.tv/v0/users/sai/avatar?type=medium",
            userImage("sai"),
        )
        assertEquals(
            "https://api.bgm.tv/v0/users/sai/avatar?type=small",
            userImage("sai", type = "small"),
        )
    }

    @Test
    fun fromUrlResizesApiBgmAvatarRedirectsAcrossVariants() {
        val images = ComposeImages.fromUrl(userImage("sai", type = "large"))

        assertEquals("https://api.bgm.tv/v0/users/sai/avatar?type=small", images.displayGridImage)
        assertEquals("https://api.bgm.tv/v0/users/sai/avatar?type=medium", images.displaySmallImage)
        assertEquals("https://api.bgm.tv/v0/users/sai/avatar?type=medium", images.displayMediumImage)
        assertEquals("https://api.bgm.tv/v0/users/sai/avatar?type=large", images.displayLargeImage)
    }

    @Test
    fun searchIndexAndSearchTopicFallbacksUseSizeMatchedUserImages() {
        val index = ComposeSearchIndex(
            id = 10L,
            title = "Test Index",
            username = "alice",
            nickname = "Alice",
        ).toComposeIndex()

        assertEquals("https://api.bgm.tv/v0/users/alice/avatar?type=small", index.creator.avatar.displayGridImage)
        assertEquals("https://api.bgm.tv/v0/users/alice/avatar?type=medium", index.creator.avatar.displaySmallImage)

        val topic = ComposeSearchTopic(
            id = 20L,
            title = "Test Topic",
            uid = "bob",
            userName = "bob",
            userAvatar = "",
        ).toComposeTopic()

        assertEquals("https://api.bgm.tv/v0/users/bob/avatar?type=small", topic.creator.avatar.displayGridImage)
        assertEquals("https://api.bgm.tv/v0/users/bob/avatar?type=medium", topic.creator.avatar.displaySmallImage)
    }
}
