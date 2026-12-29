package top.xihale.bangumi.mini.features.community.blog

import top.xihale.bangumi.mini.features.community.blog.business.BlogDetailState
import top.xihale.bangumi.mini.shared.data.constant.WebConstant
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeBlogEntry
import kotlin.test.Test
import kotlin.test.assertEquals

class BlogDetailStateTest {

    @Test
    fun shareUrl_loadedBlog_usesLoadedBlogId() {
        val state = BlogDetailState(
            blogId = 100L,
            blog = ComposeBlogEntry(id = 456L),
        )

        assertEquals("${WebConstant.URL_BASE_WEB}blog/456", state.shareUrl)
    }

    @Test
    fun shareUrl_loadedBlogWithoutRouteId_usesLoadedBlogId() {
        val state = BlogDetailState(
            blogId = 0L,
            blog = ComposeBlogEntry(id = 789L),
        )

        assertEquals("${WebConstant.URL_BASE_WEB}blog/789", state.shareUrl)
    }

    @Test
    fun shareUrl_initialStateWithRouteBlogId_usesRouteBlogId() {
        val state = BlogDetailState(
            blogId = 123L,
            blog = ComposeBlogEntry.Empty,
        )

        assertEquals("${WebConstant.URL_BASE_WEB}blog/123", state.shareUrl)
    }

    @Test
    fun shareUrl_zeroBlogIds_fallsBackToBaseWebUrl() {
        val state = BlogDetailState()

        assertEquals(WebConstant.URL_BASE_WEB, state.shareUrl)
    }

    @Test
    fun shareUrl_negativeBlogIds_fallsBackToBaseWebUrl() {
        val state = BlogDetailState(
            blogId = -1L,
            blog = ComposeBlogEntry(id = -5L),
        )

        assertEquals(WebConstant.URL_BASE_WEB, state.shareUrl)
    }
}
