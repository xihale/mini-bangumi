package top.xihale.bangumi.mini.shared.data.model.response.bgm.timeline

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.stringResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.timeline_progress_action_batch_done
import top.xihale.bangumi.mini.core_resource.resources.timeline_progress_action_done
import top.xihale.bangumi.mini.core_resource.resources.timeline_progress_action_dropped
import top.xihale.bangumi.mini.core_resource.resources.timeline_progress_action_wish
import top.xihale.bangumi.mini.core_resource.resources.timeline_progress_batch_eps
import top.xihale.bangumi.mini.core_resource.resources.timeline_progress_batch_vols
import top.xihale.bangumi.mini.core_resource.resources.timeline_progress_single_episode
import top.xihale.bangumi.mini.core_resource.resources.timeline_progress_updated
import top.xihale.bangumi.mini.shared.core.types.TimelineProgressAction
import top.xihale.bangumi.mini.shared.core.utils.addUrl
import top.xihale.bangumi.mini.shared.core.utils.toTrimString
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisodeRelated
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject

@Immutable
@Serializable
data class ComposeTimelineProgress(
    @SerialName("batch") val batch: ComposeTimelineBatch = ComposeTimelineBatch.Empty,
    @SerialName("single") val single: ComposeTimelineSingle = ComposeTimelineSingle.Empty,
) {
    @Composable
    fun rememberTimelineTitle(
        @TimelineProgressAction action: Int,
        highlightColor: Color = MaterialTheme.colorScheme.primary,
        onEpisodeClickListener: (ComposeEpisodeRelated) -> Unit = {},
        onSubjectClickListener: (ComposeSubject) -> Unit = {},
    ): AnnotatedString {
        val actionText = when (action) {
            TimelineProgressAction.WISH -> stringResource(Res.string.timeline_progress_action_wish)
            TimelineProgressAction.DONE -> stringResource(Res.string.timeline_progress_action_done)
            TimelineProgressAction.DROPPED -> stringResource(Res.string.timeline_progress_action_dropped)
            TimelineProgressAction.BATCH_DONE -> stringResource(Res.string.timeline_progress_action_batch_done)
            else -> ""
        }
        val singleEpisodeText = if (single != ComposeTimelineSingle.Empty) {
            stringResource(
                Res.string.timeline_progress_single_episode,
                single.episode.sort.toTrimString(),
                single.episode.displayName,
            ).trim()
        } else {
            ""
        }
        val batchVolsText = if (batch != ComposeTimelineBatch.Empty && batch.volsUpdate > 0) {
            stringResource(Res.string.timeline_progress_batch_vols, batch.volsUpdate, batch.volsTotal)
        } else {
            ""
        }
        val batchEpsText = if (batch != ComposeTimelineBatch.Empty && batch.epsUpdate > 0) {
            stringResource(Res.string.timeline_progress_batch_eps, batch.epsUpdate, batch.epsTotal)
        } else {
            ""
        }
        val fallbackUpdatedText = if (single == ComposeTimelineSingle.Empty && batch == ComposeTimelineBatch.Empty) {
            stringResource(Res.string.timeline_progress_updated)
        } else {
            ""
        }

        return remember(
            this,
            actionText,
            singleEpisodeText,
            batchVolsText,
            batchEpsText,
            fallbackUpdatedText,
            highlightColor,
            onEpisodeClickListener,
            onSubjectClickListener,
        ) {
            buildAnnotatedString {
                append(actionText)
                append(" ")

                when {
                    single != ComposeTimelineSingle.Empty -> {
                        addUrl(
                            text = singleEpisodeText,
                            style = SpanStyle(highlightColor, textDecoration = TextDecoration.Underline),
                            listener = { onEpisodeClickListener(single.episode) }
                        )
                    }

                    batch != ComposeTimelineBatch.Empty -> {
                        addUrl(
                            text = batch.subject.displayName,
                            style = SpanStyle(highlightColor, textDecoration = TextDecoration.Underline),
                            listener = { onSubjectClickListener(batch.subject) }
                        )
                        if (batchVolsText.isNotEmpty()) {
                            append(" ")
                            append(batchVolsText)
                        }
                        if (batchEpsText.isNotEmpty()) {
                            append(" ")
                            append(batchEpsText)
                        }
                    }

                    else -> append(fallbackUpdatedText)
                }
            }
        }
    }

    companion object {
        val Empty = ComposeTimelineProgress()
    }
}
