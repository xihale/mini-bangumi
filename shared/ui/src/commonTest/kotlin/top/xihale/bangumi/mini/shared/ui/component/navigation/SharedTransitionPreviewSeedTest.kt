package top.xihale.bangumi.mini.shared.ui.component.navigation

import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeImages
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMono
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeRating
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * [ComposeSubject.toPreviewSeed] 与 [SharedTransitionOrigins.selectSubject] 单元测试。
 */
class SharedTransitionPreviewSeedTest {

    @Test
    fun toPreviewSeedMapsSubjectFieldsWithDefaultEmptySubtitle() {
        val images = ComposeImages(large = "https://lain.bgm.tv/pic/cover/l/c4/ca/1_d2tF2.jpg")
        val subject = ComposeSubject(
            id = 1001L,
            name = "Original Title",
            nameCn = "中文标题",
            images = images,
            rating = ComposeRating(rank = 12, score = 8.75),
        )

        val seed = subject.toPreviewSeed()

        assertEquals(
            SubjectPreviewSeed(
                id = 1001L,
                title = "中文标题",
                coverUrl = images.displayMediumImage,
                subtitle = "",
                score = 8.75f,
                rank = 12,
            ),
            seed,
        )
    }

    @Test
    fun toPreviewSeedFallsBackToOriginalNameWhenChineseNameIsBlank() {
        val subject = ComposeSubject(
            id = 1002L,
            name = "Cowboy Bebop",
            nameCn = "   ",
            rating = ComposeRating(rank = 0, score = 9.1),
        )

        val seed = subject.toPreviewSeed()

        assertEquals("Cowboy Bebop", seed.title)
        assertEquals("", seed.subtitle)
        assertEquals(9.1f, seed.score)
        assertEquals(0, seed.rank)
    }

    @Test
    fun selectSubjectRecordsOriginAndSeedForValidSubjectId() {
        val subject = ComposeSubject(
            id = 900_001L,
            name = "Frieren",
            nameCn = "葬送的芙莉莲",
            images = ComposeImages(large = "https://lain.bgm.tv/pic/cover/l/00/00/900001.jpg"),
            rating = ComposeRating(rank = 3, score = 9.2),
        )

        SharedTransitionOrigins.selectSubject(subject = subject, originTag = "home_today")

        assertEquals("home_today", SharedTransitionOrigins.subjectOrigin(900_001L))
        assertEquals(subject.toPreviewSeed(), SharedTransitionOrigins.subjectSeed(900_001L))

        SharedTransitionOrigins.selectSubject(subject = subject)

        assertEquals("", SharedTransitionOrigins.subjectOrigin(900_001L))
        assertEquals(subject.toPreviewSeed(), SharedTransitionOrigins.subjectSeed(900_001L))
    }

    @Test
    fun selectSubjectIgnoresNonPositiveSubjectIds() {
        val zeroIdSubject = ComposeSubject(id = 0L, name = "Zero")
        val negativeIdSubject = ComposeSubject(id = -5L, name = "Negative")

        SharedTransitionOrigins.selectSubject(subject = zeroIdSubject, originTag = "home_today")
        SharedTransitionOrigins.selectSubject(subject = negativeIdSubject, originTag = "home_tomorrow")

        assertEquals("", SharedTransitionOrigins.subjectOrigin(0L))
        assertNull(SharedTransitionOrigins.subjectSeed(0L))
        assertEquals("", SharedTransitionOrigins.subjectOrigin(-5L))
        assertNull(SharedTransitionOrigins.subjectSeed(-5L))
    }

    @Test
    fun selectSubjectPreservesSmallCoverUrlForCompactListTransitions() {
        val images = ComposeImages(large = "https://lain.bgm.tv/pic/cover/l/00/00/900002.jpg")
        val subject = ComposeSubject(
            id = 900_002L,
            name = "Compact Subject",
            images = images,
        )

        SharedTransitionOrigins.selectSubject(
            subject = subject,
            originTag = "tl_1_sub_0",
            coverUrl = images.displaySmallImage,
        )

        assertEquals("tl_1_sub_0", SharedTransitionOrigins.subjectOrigin(900_002L))
        assertEquals(images.displaySmallImage, SharedTransitionOrigins.subjectSeed(900_002L)?.coverUrl)
    }

    @Test
    fun selectMonoPreservesSmallAvatarUrlForCompactTileTransitions() {
        val images = ComposeImages(large = "https://lain.bgm.tv/pic/crt/l/00/00/900003.jpg")
        val mono = ComposeMono(
            id = 900_003L,
            name = "Original Name",
            nameCN = "中文名",
            images = images,
        )

        SharedTransitionOrigins.selectMono(
            mono = mono,
            type = "1",
            originTag = "tl_2_mono_0",
            avatarUrl = images.displaySmallImage,
        )

        assertEquals("tl_2_mono_0", SharedTransitionOrigins.monoOrigin(900_003L, "1"))
        assertEquals(
            MonoPreviewSeed(
                id = 900_003L,
                type = "1",
                name = "中文名",
                avatarUrl = images.displaySmallImage,
            ),
            SharedTransitionOrigins.monoSeed(900_003L, "1"),
        )
    }
}
