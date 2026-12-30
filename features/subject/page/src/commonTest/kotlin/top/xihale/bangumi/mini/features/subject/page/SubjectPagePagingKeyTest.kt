package top.xihale.bangumi.mini.features.subject.page

import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * 条目分页列表项稳定键值生成辅助函数单元测试。
 */
class SubjectPagePagingKeyTest {

    @Test
    fun subjectPagePagingKeyUsesSubjectIdAndIndexWhenPositive() {
        val item = ComposeSubjectRelation(subject = ComposeSubject(id = 42L))

        assertEquals("42-0", subjectPagePagingKey(item = item, index = 0))
        assertEquals("42-7", subjectPagePagingKey(item = item, index = 7))
    }

    @Test
    fun subjectPagePagingKeyFallsBackToEmptyPrefixForNonPositiveIds() {
        val zeroItem = ComposeSubjectRelation(subject = ComposeSubject(id = 0L))
        val negativeItem = ComposeSubjectRelation(subject = ComposeSubject(id = -3L))

        assertEquals("empty-0", subjectPagePagingKey(item = zeroItem, index = 0))
        assertEquals("empty-5", subjectPagePagingKey(item = negativeItem, index = 5))
    }
}
