package top.xihale.bangumi.mini.features.search.input

import androidx.compose.ui.text.input.TextFieldValue
import kotlinx.collections.immutable.persistentListOf
import top.xihale.bangumi.mini.features.search.input.business.SearchInputState
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * 搜索输入内容区离散状态分桶的单元测试。
 */
class SearchInputTransitionTest {

    @Test
    fun resolveSearchInputContentModeDistinguishesSuggestionsHistoryAndEmpty() {
        assertEquals(
            SearchInputContentMode.SUGGESTIONS,
            resolveSearchInputContentMode(
                SearchInputState(
                    query = TextFieldValue("eva"),
                    suggestions = persistentListOf("Evangelion"),
                    histories = persistentListOf("clannad"),
                )
            ),
        )

        assertEquals(
            SearchInputContentMode.HISTORY,
            resolveSearchInputContentMode(
                SearchInputState(
                    query = TextFieldValue("   "),
                    suggestions = persistentListOf(),
                    histories = persistentListOf("clannad"),
                )
            ),
        )

        assertEquals(
            SearchInputContentMode.EMPTY,
            resolveSearchInputContentMode(
                SearchInputState(
                    query = TextFieldValue("nonexistent"),
                    suggestions = persistentListOf(),
                    histories = persistentListOf("clannad"),
                )
            ),
        )

        assertEquals(
            SearchInputContentMode.EMPTY,
            resolveSearchInputContentMode(
                SearchInputState(
                    query = TextFieldValue(""),
                    suggestions = persistentListOf(),
                    histories = persistentListOf(),
                )
            ),
        )
    }
}
