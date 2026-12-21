package top.xihale.bangumi.mini.shared.ui.view.subject

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContent
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_clear
import top.xihale.bangumi.mini.core_resource.resources.global_private
import top.xihale.bangumi.mini.core_resource.resources.global_public
import top.xihale.bangumi.mini.core_resource.resources.global_update
import top.xihale.bangumi.mini.core_resource.resources.subject_comment_hint
import top.xihale.bangumi.mini.core_resource.resources.subject_tag_empty
import top.xihale.bangumi.mini.core_resource.resources.subject_tag_hint
import top.xihale.bangumi.mini.core_resource.resources.subject_tag_loading
import top.xihale.bangumi.mini.core_resource.resources.subject_tag_mine
import top.xihale.bangumi.mini.core_resource.resources.subject_tag_normal
import top.xihale.bangumi.mini.core_resource.resources.type_score_unset
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.LoadingState
import top.xihale.bangumi.mini.shared.core.types.ScoreStarType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.utils.appendText
import top.xihale.bangumi.mini.shared.core.utils.asTextFieldValue
import top.xihale.bangumi.mini.shared.core.utils.clickWithoutRipped
import top.xihale.bangumi.mini.shared.core.utils.errMsg
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.PreviewComposeSubject
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeTag
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.ui.component.bar.RatingSeekBar
import top.xihale.bangumi.mini.shared.ui.component.dialog.sheet.BottomSheetDialog
import top.xihale.bangumi.mini.shared.ui.component.dialog.sheet.BottomSheetDialogState
import top.xihale.bangumi.mini.shared.ui.component.text.BmgTextField
import top.xihale.bangumi.mini.shared.ui.component.text.textFieldTransparentColors
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import org.jetbrains.compose.resources.stringResource

private val CollectionTypeOptions = listOf(
    CollectionType.WISH,
    CollectionType.DONE,
    CollectionType.DOING,
    CollectionType.ASIDE,
    CollectionType.DROP,
)

/**
 * 更新条目收藏弹窗。
 *
 * @param state 底部弹窗状态
 * @param subject 当前条目数据
 * @param myTags 当前用户的标签列表
 * @param loadState 保存提交加载状态
 * @param commonTagsLoading 常用标签是否正在加载
 * @param myTagsLoading 我的标签是否正在加载
 * @param onRequestCommonTags 用户点击「常用标签」时触发的懒加载回调
 * @param onRequestMyTags 用户点击「我的标签」时触发的懒加载回调
 * @param onCollectionUpdate 保存收藏修改回调
 */
@Composable
fun SubjectCollectionDialog(
    state: BottomSheetDialogState,
    subject: ComposeSubject,
    myTags: SerializeList<ComposeTag> = persistentListOf(),
    loadState: LoadingState = LoadingState.NotLoading,
    commonTagsLoading: Boolean = false,
    myTagsLoading: Boolean = false,
    onRequestCommonTags: (() -> Unit)? = null,
    onRequestMyTags: (() -> Unit)? = null,
    onCollectionUpdate: (CollectionSubjectParam) -> Unit,
) {
    val scrollState = rememberScrollState()
    val atTop by remember { derivedStateOf { scrollState.value == 0 } }
    var previousLoadState by remember(state.showing) { mutableStateOf(loadState) }

    BottomSheetDialog(
        modifier = Modifier.fillMaxWidth(),
        state = state,
        sheetGesturesEnabled = atTop,
    ) {

        SubjectCollectionDialogContent(
            subject = subject,
            scrollState = scrollState,
            myTags = myTags,
            loadState = loadState,
            commonTagsLoading = commonTagsLoading,
            myTagsLoading = myTagsLoading,
            onRequestCommonTags = onRequestCommonTags,
            onRequestMyTags = onRequestMyTags,
            onCollectionUpdate = onCollectionUpdate
        )
    }

    LaunchedEffect(loadState, state.showing) {
        if (state.showing && previousLoadState == LoadingState.Loading && loadState == LoadingState.NotLoading) {
            state.dismissNow()
        }
        previousLoadState = loadState
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SubjectCollectionDialogContent(
    subject: ComposeSubject,
    myTags: SerializeList<ComposeTag>,
    loadState: LoadingState,
    scrollState: ScrollState = rememberScrollState(),
    commonTagsLoading: Boolean = false,
    myTagsLoading: Boolean = false,
    onRequestCommonTags: (() -> Unit)? = null,
    onRequestMyTags: (() -> Unit)? = null,
    onCollectionUpdate: (CollectionSubjectParam) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(scrollState,overscrollEffect = null)
            .windowInsetsPadding(WindowInsets.safeContent.only(WindowInsetsSides.Bottom))
            .padding(ContentMargin),
        verticalArrangement = Arrangement.spacedBy(ContentMargin),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = subject.displayName,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            textAlign = TextAlign.Center,
        )

        if (subject.nameCn.isNotEmpty()) Text(
            text = subject.name,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )

        val value = remember(subject.id, subject.interest) { subject.interest.toCollectionSubjectUpdate() }
        var tagPanelIndex by remember(subject.id) { mutableStateOf(if (subject.tags.isNotEmpty() || onRequestCommonTags == null) 0 else -1) }
        var commonTagsRequested by remember(subject.id) { mutableStateOf(subject.tags.isNotEmpty()) }
        var myTagsRequested by remember(subject.id) { mutableStateOf(myTags.isNotEmpty()) }
        var tagInput by remember(subject.id, subject.interest) { mutableStateOf(value.tags.orEmpty().joinToString(" ").asTextFieldValue()) }
        var commentInput by remember(subject.id, subject.interest) { mutableStateOf(value.comment.orEmpty().asTextFieldValue()) }
        var rate by remember(subject.id, subject.interest) { mutableStateOf(value.rate ?: 0) }
        var type by remember(subject.id, subject.interest) { mutableStateOf(value.type ?: CollectionType.UNKNOWN) }
        var private by remember(subject.id, subject.interest) { mutableStateOf(value.isPrivate ?: false) }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(ContentMargin),
        ) {
            // 评分组件
            if (type != CollectionType.WISH && type != CollectionType.UNKNOWN) {
                Text(
                    modifier = Modifier.clickWithoutRipped { rate = ScoreStarType.TYPE_0 },
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) {
                            append(if (rate == 0) stringResource(Res.string.type_score_unset) else ScoreStarType.string(rate))
                        }
                        append(" / ")
                        append(stringResource(Res.string.global_clear))
                    },
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge
                )

                RatingSeekBar(
                    rating = rate,
                    stars = 5,
                    starSize = 40.dp,
                    onRatingChanged = { rate = it }
                )
            }
        }

        BmgTextField(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            value = tagInput,
            singleLine = true,
            onValueChange = { tagInput = it },
            colors = textFieldTransparentColors(),
            placeholder = {
                Text(text = stringResource(Res.string.subject_tag_hint))
            }
        )

        Row(
            modifier = Modifier.align(Alignment.Start),
            horizontalArrangement = Arrangement.spacedBy(ContentMargin / 2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                modifier = Modifier.clickWithoutRipped {
                    tagPanelIndex = 0
                    if (!commonTagsRequested && subject.tags.isEmpty()) {
                        commonTagsRequested = true
                        onRequestCommonTags?.invoke()
                    }
                },
                text = stringResource(Res.string.subject_tag_normal),
                color = if (tagPanelIndex == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (tagPanelIndex == 0) FontWeight.Medium else FontWeight.Normal,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = "/",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                modifier = Modifier.clickWithoutRipped {
                    tagPanelIndex = 1
                    if (!myTagsRequested && myTags.isEmpty()) {
                        myTagsRequested = true
                        onRequestMyTags?.invoke()
                    }
                },
                text = stringResource(Res.string.subject_tag_mine),
                color = if (tagPanelIndex == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (tagPanelIndex == 1) FontWeight.Medium else FontWeight.Normal,
                style = MaterialTheme.typography.bodyLarge,
            )
        }

        if (tagPanelIndex != -1) {
            val isLoadingTags = if (tagPanelIndex == 0) commonTagsLoading else myTagsLoading
            val activeTags = if (tagPanelIndex == 0) subject.tags else myTags
            val hasRequested = if (tagPanelIndex == 0) commonTagsRequested else myTagsRequested

            when {
                isLoadingTags -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 36.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(ContentMargin / 2),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                        Text(
                            text = stringResource(Res.string.subject_tag_loading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                activeTags.isNotEmpty() -> {
                    SubjectTagRow(
                        modifier = Modifier.fillMaxWidth(),
                        tags = activeTags,
                        onClick = {
                            if (!tagInput.text.contains(it.name)) {
                                tagInput = tagInput.appendText(" " + it.name)
                            }
                        }
                    )
                }

                hasRequested -> {
                    Text(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = ContentMargin / 2),
                        text = stringResource(Res.string.subject_tag_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        BmgTextField(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            value = commentInput,
            maxLines = 4,
            minLines = 4,
            onValueChange = { commentInput = it },
            colors = textFieldTransparentColors(),
            placeholder = {
                Text(text = stringResource(Res.string.subject_comment_hint))
            }
        )

        val haptic = LocalHapticFeedback.current
        CollectionStatusSegmentedBar(
            subjectType = subject.type,
            selectedType = type,
            onSelect = { selected ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                type = selected
            },
        )

        Row(
            Modifier
                .fillMaxWidth()
                .padding(bottom = ContentMargin),
            horizontalArrangement = Arrangement.spacedBy(ContentMargin)
        ) {
            FilledTonalButton(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp),
                shape = MaterialTheme.shapes.small,
                onClick = { private = !private }
            ) {
                if (private) {
                    Text(text = stringResource(Res.string.global_private))
                } else {
                    Text(text = stringResource(Res.string.global_public))
                }
            }
            Button(
                modifier = Modifier
                    .weight(2f)
                    .heightIn(min = 44.dp),
                shape = MaterialTheme.shapes.medium,
                enabled = loadState != LoadingState.Loading && type != CollectionType.UNKNOWN,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCollectionUpdate(
                        CollectionSubjectParam(
                            type = type,
                            rate = if (rate == 0) null else rate,
                            comment = commentInput.text.takeIf { it.isNotBlank() },
                            isPrivate = private,
                            tags = tagInput.text.split(" ")
                                .mapNotNull { it.trim().takeIf { tag -> tag.isNotBlank() } }
                                .take(10)
                                .takeIf { it.isNotEmpty() }?.toPersistentList(),
                        )
                    )
                }
            ) {
                if (loadState == LoadingState.Loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(text = stringResource(Res.string.global_update))

                    if (loadState is LoadingState.Error) {
                        Spacer(Modifier.width(4.dp))
                        Text(
                            modifier = Modifier.weight(1f, false),
                            text = loadState.error.errMsg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}


/**
 * 条目收藏状态五段连体选择器（想看 | 看过 | 在看 | 搁置 | 抛弃）。
 *
 * @param subjectType 条目类型，用于解析状态文案
 * @param selectedType 当前选中的收藏状态
 * @param onSelect 选中某个收藏状态时的回调
 * @param modifier 外部修饰符
 */
@Composable
private fun CollectionStatusSegmentedBar(
    @SubjectType subjectType: Int,
    @CollectionType selectedType: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(MaterialTheme.shapes.small)
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CollectionTypeOptions.forEachIndexed { index, option ->
            if (index > 0) {
                Box(
                    modifier = Modifier
                        .width(0.5.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.outlineVariant),
                )
            }

            val selected = selectedType == option
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(
                        if (selected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
                        } else {
                            Color.Transparent
                        },
                    )
                    .clickable { onSelect(option) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = CollectionType.string(subjectType, option),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Preview(widthDp = 320, heightDp = 842)
@Composable
fun SubjectCollectionDialogPreview() {
    PreviewColumn {
        SubjectCollectionDialogContent(
            PreviewComposeSubject,
            myTags = persistentListOf(),
            loadState = LoadingState.NotLoading,
            onCollectionUpdate = {

            },
        )
    }
}
