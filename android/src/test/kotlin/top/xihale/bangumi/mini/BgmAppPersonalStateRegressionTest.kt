package top.xihale.bangumi.mini

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 回归校验：确保根部 [BgmApp.kt] 不再订阅 [PersonalStateStore] 或重新引入已移除的根部
 * CompositionLocal Provider，避免每次个人状态变更触发整棵应用树重组。
 */
class BgmAppPersonalStateRegressionTest {

    private fun resolveRepoFile(relativePath: String): File {
        val workingDir = File(System.getProperty("user.dir") ?: ".")
        val candidates = listOf(
            File(workingDir, relativePath),
            File(workingDir.parentFile, relativePath),
        )
        return candidates.firstOrNull { it.isFile }
            ?: error("Unable to locate $relativePath from ${workingDir.absolutePath}")
    }

    @Test
    fun bgmAppDoesNotCollectOrProvidePersonalStateAtRoot() {
        val bgmAppSource = resolveRepoFile(
            "composeApp/src/commonMain/kotlin/top/xihale/bangumi/mini/BgmApp.kt",
        ).readText()
        val forbiddenProviderSymbol = "Local" + "PersonalState"

        assertFalse(
            "BgmApp.kt must not reintroduce $forbiddenProviderSymbol at the root composable",
            bgmAppSource.contains(forbiddenProviderSymbol),
        )
        assertFalse(
            "BgmApp.kt must not inject PersonalStateStore at the root composable",
            bgmAppSource.contains("PersonalStateStore"),
        )
        assertFalse(
            "BgmApp.kt must not collect personalStateStore.state at the root composable",
            bgmAppSource.contains("personalStateStore"),
        )
    }

    @Test
    fun personalStateStoreDoesNotExposeUnusedCompositionLocal() {
        val storeSource = resolveRepoFile(
            "shared/data/src/commonMain/kotlin/top/xihale/bangumi/mini/shared/data/manager/app/PersonalStateStore.kt",
        ).readText()
        val forbiddenProviderSymbol = "Local" + "PersonalState"
        val forbiddenAccessorSymbol = "current" + "PersonalState"

        assertFalse(
            "PersonalStateStore.kt must not define $forbiddenProviderSymbol",
            storeSource.contains(forbiddenProviderSymbol),
        )
        assertFalse(
            "PersonalStateStore.kt must not define $forbiddenAccessorSymbol",
            storeSource.contains(forbiddenAccessorSymbol),
        )
        assertTrue(
            "PersonalStateStore.kt must keep @Stable on PersonalState and PersonalStateStore",
            storeSource.contains("@Stable"),
        )
    }
}
