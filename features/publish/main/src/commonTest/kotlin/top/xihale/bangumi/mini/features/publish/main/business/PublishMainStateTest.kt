package top.xihale.bangumi.mini.features.publish.main.business

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import kotlinx.collections.immutable.persistentListOf
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.publish_title_blog
import top.xihale.bangumi.mini.shared.core.types.PublishPostType
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PublishMainStateTest {

    private fun initialBlogState(): PublishMainState {
        val initialSubjects = persistentListOf(ComposeSubject(id = 1L, name = "Initial"))
        return PublishMainState(
            type = PublishPostType.BLOG,
            title = Res.string.publish_title_blog,
            subject = TextFieldValue("Initial Title"),
            attachSubjects = initialSubjects,
            initialSubject = "Initial Title",
            initialAttachSubjects = initialSubjects,
        )
    }

    @Test
    fun hasUnsavedDraft_isFalseWhenUnchangedOrOnlySelectionOrTurnstileChanges() {
        val state = initialBlogState()
        assertFalse(state.hasUnsavedDraft)

        val selectionOnly = state.copy(
            subject = TextFieldValue("Initial Title", selection = TextRange(0, 7)),
            content = TextFieldValue("", selection = TextRange(0)),
            turnstileToken = "token-123",
            turnstileRefreshKey = 99L,
        )
        assertFalse(selectionOnly.hasUnsavedDraft)
    }

    @Test
    fun hasUnsavedDraft_detectsChangesAcrossAllDraftFieldsAndReverts() {
        val state = initialBlogState()

        val titleChanged = state.copy(subject = TextFieldValue("Edited Title"))
        assertTrue(titleChanged.hasUnsavedDraft)
        assertFalse(titleChanged.copy(subject = TextFieldValue("Initial Title")).hasUnsavedDraft)

        val contentChanged = state.copy(content = TextFieldValue("Draft body"))
        assertTrue(contentChanged.hasUnsavedDraft)
        assertFalse(contentChanged.copy(content = TextFieldValue("")).hasUnsavedDraft)

        val subjectsChanged = state.copy(
            attachSubjects = persistentListOf(
                ComposeSubject(id = 1L, name = "Initial"),
                ComposeSubject(id = 2L, name = "Added"),
            )
        )
        assertTrue(subjectsChanged.hasUnsavedDraft)
        assertFalse(subjectsChanged.copy(attachSubjects = state.initialAttachSubjects).hasUnsavedDraft)

        val tagsChanged = state.copy(attachTags = persistentListOf("动画"))
        assertTrue(tagsChanged.hasUnsavedDraft)
        assertFalse(tagsChanged.copy(attachTags = persistentListOf()).hasUnsavedDraft)

        val visibilityChanged = state.copy(public = false)
        assertTrue(visibilityChanged.hasUnsavedDraft)
        assertFalse(visibilityChanged.copy(public = true).hasUnsavedDraft)
    }
}
