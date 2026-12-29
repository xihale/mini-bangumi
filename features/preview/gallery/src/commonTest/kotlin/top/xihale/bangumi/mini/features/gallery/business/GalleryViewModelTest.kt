package top.xihale.bangumi.mini.features.gallery.business

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.types.list.ListAlbumType
import top.xihale.bangumi.mini.shared.data.usecase.ImageRepoUseCase
import top.xihale.bangumi.mini.shared.test.fixtures.NoOpMultiLevelCache
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * [GalleryViewModel] 刷新事件处理测试。
 */
class GalleryViewModelTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Default)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun onRefreshWithLoadingTrueRunsRefreshAndClearsLoadingStatus() = runBlocking {
        val viewModel = GalleryViewModel(
            args = Screen.Gallery(id = "42", type = ListAlbumType.SUBJECT_PREVIEW),
            imageRepoUseCase = ImageRepoUseCase(),
            multiLevelCache = NoOpMultiLevelCache(),
        )
        try {
            assertEquals(PageStatus.Loading, viewModel.container.stateFlow.value.status)

            viewModel.onEvent(GalleryEvent.Action.OnRefresh(loading = true))

            awaitCondition { viewModel.container.stateFlow.value.status == PageStatus.Idle }
            assertEquals(PageStatus.Idle, viewModel.container.stateFlow.value.status)
        } finally {
            viewModel.container.cancel()
        }
    }

    private suspend fun awaitCondition(
        timeoutMs: Long = 3_000L,
        predicate: () -> Boolean,
    ) {
        val deadline = timeoutMs / 10L
        repeat(deadline.toInt()) {
            if (predicate()) return
            delay(10)
        }
        assertTrue(predicate(), "Condition not satisfied within ${timeoutMs}ms")
    }
}
