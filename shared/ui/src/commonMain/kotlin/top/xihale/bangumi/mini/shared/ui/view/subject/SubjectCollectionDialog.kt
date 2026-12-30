package top.xihale.bangumi.mini.shared.ui.view.subject

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContent
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.collect_cancel_message
import top.xihale.bangumi.mini.core_resource.resources.collect_cancel_title
import top.xihale.bangumi.mini.core_resource.resources.global_private
import top.xihale.bangumi.mini.core_resource.resources.global_public
import top.xihale.bangumi.mini.core_resource.resources.global_update
import top.xihale.bangumi.mini.core_resource.resources.ic_action_delete
import top.xihale.bangumi.mini.core_resource.resources.ic_add
import top.xihale.bangumi.mini.core_resource.resources.subject_book_progress_decrease_ep_cd
import top.xihale.bangumi.mini.core_resource.resources.subject_book_progress_decrease_vol_cd
import top.xihale.bangumi.mini.core_resource.resources.subject_book_progress_increase_ep_cd
import top.xihale.bangumi.mini.core_resource.resources.subject_book_progress_increase_vol_cd
import top.xihale.bangumi.mini.core_resource.resources.subject_book_progress_unit_ep
import top.xihale.bangumi.mini.core_resource.resources.subject_book_progress_unit_vol
import top.xihale.bangumi.mini.core_resource.resources.subject_comment_hint
import top.xihale.bangumi.mini.core_resource.resources.subject_rating_clear
import top.xihale.bangumi.mini.core_resource.resources.subject_tag_count
import top.xihale.bangumi.mini.core_resource.resources.subject_tag_empty
import top.xihale.bangumi.mini.core_resource.resources.subject_tag_hint
import top.xihale.bangumi.mini.core_resource.resources.subject_tag_limit_reached
import top.xihale.bangumi.mini.core_resource.resources.subject_tag_loading
import top.xihale.bangumi.mini.core_resource.resources.subject_tag_mine
import top.xihale.bangumi.mini.core_resource.resources.subject_tag_normal
import top.xihale.bangumi.mini.core_resource.resources.type_score_unset
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.LoadingState
import top.xihale.bangumi.mini.shared.core.types.ScoreStarType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.utils.asTextFieldValue
import top.xihale.bangumi.mini.shared.core.utils.clickWithoutRipped
import top.xihale.bangumi.mini.shared.core.utils.toUiError
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.PreviewComposeSubject
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectProgressParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeTag
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectInterest
import top.xihale.bangumi.mini.shared.ui.component.bar.RatingSeekBar
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.BgmAlertDialog
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.rememberAlertDialogState
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.rememberUnsavedChangesDismissGuard
import top.xihale.bangumi.mini.shared.ui.component.dialog.sheet.BottomSheetDialog
import top.xihale.bangumi.mini.shared.ui.component.dialog.sheet.BottomSheetDialogState
import top.xihale.bangumi.mini.shared.ui.component.text.BmgTextField
import top.xihale.bangumi.mini.shared.ui.component.text.textFieldTransparentColors
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSegmentedBar
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSegmentedDivider
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSegmentedItem
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

internal const val SUBJECT_TAG_MAX_COUNT = 10

private val CollectionTagWhitespaceRegex = Regex("\\s+")

private val CollectionTypeOptions = listOf(
    CollectionType.WISH,
    CollectionType.DONE,
    CollectionType.DOING,
    CollectionType.ASIDE,
    CollectionType.DROP,
)

/**
 * 标签芯片切换操作结果。
 *
 * @param text 更新后的空格分隔标签输入文本
 * @param limitReached 是否因达到上限而未添加新标签
 */
internal data class CollectionTagToggleResult(
    val text: String,
    val limitReached: Boolean,
)

/**
 * 将标签输入文本按空白符拆分为去重后的精确标签列表。
 *
 * @param raw 原始标签输入文本
 * @return 去重且保持顺序的标签列表
 */
internal fun parseCollectionTags(raw: String): List<String> {
    if (raw.isBlank()) return emptyList()
    return raw.trim()
        .split(CollectionTagWhitespaceRegex)
        .filter { it.isNotBlank() }
        .distinct()
}

/**
 * 切换指定标签在输入文本中的选中状态。
 *
 * 已存在精确标签时直接移除；不存在且未达上限时追加；达到上限时保持原文本并标记 [CollectionTagToggleResult.limitReached]。
 *
 * @param raw 当前标签输入文本
 * @param tagName 点击的标签名
 * @param maxCount 允许的最大标签数量
 * @return 切换后的结果
 */
internal fun toggleCollectionTag(
    raw: String,
    tagName: String,
    maxCount: Int = SUBJECT_TAG_MAX_COUNT,
): CollectionTagToggleResult {
    val normalized = tagName.trim()
    if (normalized.isEmpty()) {
        return CollectionTagToggleResult(text = raw, limitReached = false)
    }

    val currentTags = parseCollectionTags(raw)
    if (normalized in currentTags) {
        val remaining = currentTags.filterNot { it == normalized }
        return CollectionTagToggleResult(
            text = remaining.joinToString(" "),
            limitReached = false,
        )
    }

    if (currentTags.size >= maxCount) {
        return CollectionTagToggleResult(
            text = currentTags.joinToString(" "),
            limitReached = true,
        )
    }

    return CollectionTagToggleResult(
        text = (currentTags + normalized).joinToString(" "),
        limitReached = false,
    )
}

/**
 * 构造条目收藏弹窗提交参数，显式输出已清空的评分、吐槽和标签字段，避免被 `explicitNulls = false` 忽略。
 *
 * @param type 收藏状态
 * @param rate 评分（0 表示清空评分）
 * @param comment 吐槽输入文本
 * @param isPrivate 是否仅自己可见
 * @param rawTags 标签输入文本
 * @return 包含显式清空值的 [CollectionSubjectParam]
 */
internal fun buildCollectionSubjectParam(
    @CollectionType type: Int,
    @ScoreStarType rate: Int,
    comment: String,
    isPrivate: Boolean,
    rawTags: String,
): CollectionSubjectParam {
    val effectiveRate = if (type == CollectionType.WISH || type == CollectionType.UNKNOWN) {
        ScoreStarType.TYPE_0
    } else {
        rate.coerceIn(ScoreStarType.TYPE_0, ScoreStarType.TYPE_10)
    }
    val effectiveComment = if (comment.isBlank()) "" else comment
    val effectiveTags = parseCollectionTags(rawTags)
        .take(SUBJECT_TAG_MAX_COUNT)
        .toPersistentList()

    return CollectionSubjectParam(
        type = type,
        rate = effectiveRate,
        comment = effectiveComment,
        isPrivate = isPrivate,
        tags = effectiveTags,
    )
}

/**
 * 解析并限制书籍进度输入框中的数字文本。
 *
 * 过滤非数字字符并安全处理整数溢出，按 [clampBookProgress] 限制在合法区间内。
 *
 * @param raw 输入框原始文本。
 * @param total 总章节数或卷数，`0` 表示未知。
 * @return 合法区间内的进度数值。
 */
internal fun parseBookProgressInput(
    raw: String,
    total: Int,
): Int {
    val digits = raw.filter { it.isDigit() }
    if (digits.isEmpty()) return 0
    val parsed = digits.toLongOrNull()
        ?.coerceAtMost(Int.MAX_VALUE.toLong())
        ?.toInt()
        ?: Int.MAX_VALUE
    return clampBookProgress(target = parsed, total = total)
}

/**
 * 构造收藏弹窗中的书籍阅读进度更新参数。
 *
 * 仅在条目为书籍、所选收藏状态非「想读」且非未收藏、且章节或卷数相对初始值发生变化时返回非空参数；
 * 仅填充发生变化的字段，未变化的字段保持为 `null`。
 *
 * @param subjectType 条目类型。
 * @param selectedType 当前选中的收藏状态。
 * @param initialEpStatus 弹窗打开时的初始章节进度。
 * @param initialVolStatus 弹窗打开时的初始卷数进度。
 * @param epStatus 当前输入的章节进度。
 * @param volStatus 当前输入的卷数进度。
 * @param totalEps 条目总章节数，`0` 表示未知。
 * @param totalVolumes 条目总卷数，`0` 表示未知。
 * @return 若需要提交阅读进度则返回 [CollectionSubjectProgressParam]，否则返回 `null`。
 */
internal fun buildCollectionBookProgressParam(
    @SubjectType subjectType: Int,
    @CollectionType selectedType: Int,
    initialEpStatus: Int,
    initialVolStatus: Int,
    epStatus: Int,
    volStatus: Int,
    totalEps: Int,
    totalVolumes: Int,
): CollectionSubjectProgressParam? {
    if (subjectType != SubjectType.BOOK) return null
    if (selectedType == CollectionType.WISH || selectedType == CollectionType.UNKNOWN) return null

    val safeEp = clampBookProgress(target = epStatus, total = totalEps)
    val safeVol = clampBookProgress(target = volStatus, total = totalVolumes)
    val epChanged = safeEp != initialEpStatus
    val volChanged = safeVol != initialVolStatus
    if (!epChanged && !volChanged) return null

    return CollectionSubjectProgressParam(
        epStatus = safeEp.takeIf { epChanged },
        volStatus = safeVol.takeIf { volChanged },
    )
}

/**
 * 判断条目收藏弹窗中的编辑字段相对初始收藏状态是否存在未保存修改。
 *
 * @param subjectType 条目类型，仅书籍条目在非「想读」且非未收藏状态时比较章节与卷数进度。
 * @param initialInterest 弹窗打开时的初始收藏状态。
 * @param totalEps 条目总章节数，`0` 表示未知。
 * @param totalVolumes 条目总卷数，`0` 表示未知。
 * @param type 当前选中的收藏状态。
 * @param rate 当前选中的评分。
 * @param commentInput 当前吐槽输入文本。
 * @param tagInput 当前标签输入文本。
 * @param isPrivate 当前是否仅自己可见。
 * @param epInput 当前章节进度输入文本。
 * @param volInput 当前卷数进度输入文本。
 * @param initialCollectionTypeOverride 可选初始收藏状态覆写（如完成流程预选 [CollectionType.DONE]），用于避免未编辑直接关闭时误触发放弃提示。
 * @return 若任一字段相对初始值发生变化则返回 `true`，否则返回 `false`。
 */
internal fun hasUnsavedCollectionChanges(
    @SubjectType subjectType: Int,
    initialInterest: ComposeSubjectInterest,
    totalEps: Int,
    totalVolumes: Int,
    @CollectionType type: Int,
    @ScoreStarType rate: Int,
    commentInput: String,
    tagInput: String,
    isPrivate: Boolean,
    epInput: String,
    volInput: String,
    @CollectionType initialCollectionTypeOverride: Int? = null,
): Boolean {
    val initialType = initialCollectionTypeOverride ?: initialInterest.type
    if (type != initialType) return true

    val initialRate = if (initialType == CollectionType.WISH || initialType == CollectionType.UNKNOWN) {
        ScoreStarType.TYPE_0
    } else {
        initialInterest.rate
    }
    val currentRate = if (type == CollectionType.WISH || type == CollectionType.UNKNOWN) {
        ScoreStarType.TYPE_0
    } else {
        rate
    }
    if (currentRate != initialRate) return true

    if (commentInput != initialInterest.comment) return true
    if (isPrivate != initialInterest.isPrivate) return true

    val initialTags = parseCollectionTags(initialInterest.tags.joinToString(" "))
    val currentTags = parseCollectionTags(tagInput)
    if (currentTags != initialTags) return true

    if (subjectType == SubjectType.BOOK && type != CollectionType.WISH && type != CollectionType.UNKNOWN) {
        val initialEp = clampBookProgress(target = initialInterest.epStatus.coerceAtLeast(0), total = totalEps)
        val initialVol = clampBookProgress(target = initialInterest.volStatus.coerceAtLeast(0), total = totalVolumes)
        val currentEp = parseBookProgressInput(raw = epInput, total = totalEps)
        val currentVol = parseBookProgressInput(raw = volInput, total = totalVolumes)
        if (currentEp != initialEp || currentVol != initialVol) return true
    }

    return false
}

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
 * @param onCollectionDelete 删除收藏回调，为空时不展示删除按钮
 * @param initialCollectionTypeOverride 可选初始收藏状态覆写（如完成流程预选 [CollectionType.DONE]）
 * @param onCollectionUpdate 保存收藏修改回调，第二参数为可选的书籍阅读进度更新参数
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
    onCollectionDelete: (() -> Unit)? = null,
    @CollectionType initialCollectionTypeOverride: Int? = null,
    onCollectionUpdate: (CollectionSubjectParam, CollectionSubjectProgressParam?) -> Unit,
) {
    val scrollState = rememberScrollState()
    val atTop by remember { derivedStateOf { scrollState.value == 0 } }
    var previousLoadState by remember(state.showing) { mutableStateOf(loadState) }
    var hasUnsavedChanges by remember(state.showing, subject.id, subject.interest, initialCollectionTypeOverride) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val requestDismiss = rememberUnsavedChangesDismissGuard(
        hasUnsavedChanges = hasUnsavedChanges,
        onDiscard = {
            hasUnsavedChanges = false
            scope.launch { state.dismissNow() }
        },
    )

    BottomSheetDialog(
        modifier = Modifier.fillMaxWidth(),
        state = state,
        sheetGesturesEnabled = atTop && !hasUnsavedChanges,
        onDismissRequest = {
            if (hasUnsavedChanges) {
                scope.launch { state.sheetState.show() }
            }
            requestDismiss()
        },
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
            onUnsavedChangesChanged = { hasUnsavedChanges = it },
            onCollectionDelete = onCollectionDelete,
            initialCollectionTypeOverride = initialCollectionTypeOverride,
            onCollectionUpdate = onCollectionUpdate
        )
    }

    LaunchedEffect(loadState, state.showing) {
        if (state.showing && previousLoadState == LoadingState.Loading && loadState == LoadingState.NotLoading) {
            hasUnsavedChanges = false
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
    onUnsavedChangesChanged: (Boolean) -> Unit = {},
    onCollectionDelete: (() -> Unit)? = null,
    @CollectionType initialCollectionTypeOverride: Int? = null,
    onCollectionUpdate: (CollectionSubjectParam, CollectionSubjectProgressParam?) -> Unit,
) {
    val canDeleteCollection = onCollectionDelete != null && subject.interest.type != CollectionType.UNKNOWN
    val deleteConfirmDialogState = rememberAlertDialogState()
    if (canDeleteCollection) {
        BgmAlertDialog(
            state = deleteConfirmDialogState,
            title = stringResource(Res.string.collect_cancel_title),
            text = stringResource(Res.string.collect_cancel_message),
            onConfirm = {
                onCollectionDelete()
            },
        )
    }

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

        val haptic = LocalHapticFeedback.current
        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current
        val commentFocusRequester = remember { FocusRequester() }
        val value = remember(subject.id, subject.interest) { subject.interest.toCollectionSubjectUpdate() }
        var tagPanelIndex by remember(subject.id) { mutableStateOf(if (subject.tags.isNotEmpty() || onRequestCommonTags == null) 0 else -1) }
        var commonTagsRequested by remember(subject.id) { mutableStateOf(subject.tags.isNotEmpty()) }
        var myTagsRequested by remember(subject.id) { mutableStateOf(myTags.isNotEmpty()) }
        val effectiveInitialType = initialCollectionTypeOverride ?: (value.type ?: CollectionType.UNKNOWN)
        var tagInput by remember(subject.id, subject.interest) { mutableStateOf(value.tags.orEmpty().joinToString(" ").asTextFieldValue()) }
        var commentInput by remember(subject.id, subject.interest) { mutableStateOf(value.comment.orEmpty().asTextFieldValue()) }
        var type by remember(subject.id, subject.interest, initialCollectionTypeOverride) { mutableStateOf(effectiveInitialType) }
        var rate by remember(subject.id, subject.interest, initialCollectionTypeOverride) {
            mutableStateOf(
                if (effectiveInitialType == CollectionType.WISH) ScoreStarType.TYPE_0 else (value.rate ?: ScoreStarType.TYPE_0)
            )
        }
        var private by remember(subject.id, subject.interest) { mutableStateOf(value.isPrivate ?: false) }
        var epInput by remember(subject.id, subject.interest) {
            mutableStateOf(subject.interest.epStatus.coerceAtLeast(0).toString())
        }
        var volInput by remember(subject.id, subject.interest) {
            mutableStateOf(subject.interest.volStatus.coerceAtLeast(0).toString())
        }

        val hasUnsavedChanges = hasUnsavedCollectionChanges(
            subjectType = subject.type,
            initialInterest = subject.interest,
            totalEps = subject.eps,
            totalVolumes = subject.volumes,
            type = type,
            rate = rate,
            commentInput = commentInput.text,
            tagInput = tagInput.text,
            isPrivate = private,
            epInput = epInput,
            volInput = volInput,
            initialCollectionTypeOverride = initialCollectionTypeOverride,
        )
        LaunchedEffect(hasUnsavedChanges) {
            onUnsavedChangesChanged(hasUnsavedChanges)
        }

        val selectedTags by remember { derivedStateOf { parseCollectionTags(tagInput.text) } }
        val selectedTagSet by remember { derivedStateOf { selectedTags.toSet() } }
        val isTagLimitReached = selectedTags.size >= SUBJECT_TAG_MAX_COUNT

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(ContentMargin),
        ) {
            // 评分组件
            if (type != CollectionType.WISH && type != CollectionType.UNKNOWN) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                ) {
                    Text(
                        text = if (rate == ScoreStarType.TYPE_0) {
                            stringResource(Res.string.type_score_unset)
                        } else {
                            ScoreStarType.string(rate)
                        },
                        color = if (rate == ScoreStarType.TYPE_0) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = if (rate > ScoreStarType.TYPE_0) FontWeight.Medium else FontWeight.Normal,
                        ),
                    )

                    if (rate > ScoreStarType.TYPE_0) {
                        OutlinedButton(
                            modifier = Modifier.defaultMinSize(minWidth = 44.dp, minHeight = 44.dp),
                            shape = MaterialTheme.shapes.small,
                            contentPadding = PaddingValues(horizontal = ContentMargin, vertical = ContentMarginHalf),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                rate = ScoreStarType.TYPE_0
                            },
                        ) {
                            Text(
                                text = stringResource(Res.string.subject_rating_clear),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }

                RatingSeekBar(
                    rating = rate,
                    stars = 5,
                    starSize = 44.dp,
                    onRatingChanged = { rate = it }
                )

                if (subject.type == SubjectType.BOOK) {
                    BookCollectionProgressSection(
                        epInput = epInput,
                        totalEps = subject.eps,
                        onEpInputChange = { epInput = it },
                        volInput = volInput,
                        totalVolumes = subject.volumes,
                        onVolInputChange = { volInput = it },
                    )
                }
            }
        }

        BmgTextField(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            value = tagInput,
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(
                onNext = { commentFocusRequester.requestFocus() },
            ),
            onValueChange = { tagInput = it },
            colors = textFieldTransparentColors(),
            placeholder = {
                Text(text = stringResource(Res.string.subject_tag_hint))
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .clickWithoutRipped {
                            tagPanelIndex = 0
                            if (!commonTagsRequested && subject.tags.isEmpty()) {
                                commonTagsRequested = true
                                onRequestCommonTags?.invoke()
                            }
                        },
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = stringResource(Res.string.subject_tag_normal),
                        color = if (tagPanelIndex == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (tagPanelIndex == 0) FontWeight.Medium else FontWeight.Normal,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                Text(
                    text = "/",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyLarge,
                )
                Box(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .clickWithoutRipped {
                            tagPanelIndex = 1
                            if (!myTagsRequested && myTags.isEmpty()) {
                                myTagsRequested = true
                                onRequestMyTags?.invoke()
                            }
                        },
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = stringResource(Res.string.subject_tag_mine),
                        color = if (tagPanelIndex == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (tagPanelIndex == 1) FontWeight.Medium else FontWeight.Normal,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }

            if (selectedTags.isNotEmpty()) {
                Text(
                    text = if (isTagLimitReached) {
                        stringResource(
                            Res.string.subject_tag_limit_reached,
                            selectedTags.size,
                            SUBJECT_TAG_MAX_COUNT,
                        )
                    } else {
                        stringResource(
                            Res.string.subject_tag_count,
                            selectedTags.size,
                            SUBJECT_TAG_MAX_COUNT,
                        )
                    },
                    style = MaterialTheme.typography.labelLarge.tabularNums(),
                    color = if (isTagLimitReached) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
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
                            .heightIn(min = 44.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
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
                        selectedTags = selectedTagSet,
                        onClick = { tag ->
                            val result = toggleCollectionTag(
                                raw = tagInput.text,
                                tagName = tag.name,
                                maxCount = SUBJECT_TAG_MAX_COUNT,
                            )
                            if (result.limitReached) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            } else {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                tagInput = result.text.asTextFieldValue()
                            }
                        }
                    )
                }

                hasRequested -> {
                    Text(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = ContentMarginHalf),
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
            focusRequester = commentFocusRequester,
            maxLines = 4,
            minLines = 4,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                },
            ),
            onValueChange = { commentInput = it },
            colors = textFieldTransparentColors(),
            placeholder = {
                Text(text = stringResource(Res.string.subject_comment_hint))
            }
        )

        CollectionStatusSegmentedBar(
            subjectType = subject.type,
            selectedType = type,
            onSelect = { selected ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                type = selected
                if (selected == CollectionType.WISH) {
                    rate = ScoreStarType.TYPE_0
                }
            },
        )

        Row(
            Modifier
                .fillMaxWidth()
                .padding(bottom = ContentMargin),
            horizontalArrangement = Arrangement.spacedBy(ContentMargin),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (canDeleteCollection) {
                FilledTonalIconButton(
                    modifier = Modifier.size(44.dp),
                    shape = MaterialTheme.shapes.small,
                    enabled = loadState != LoadingState.Loading,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        deleteConfirmDialogState.show()
                    },
                ) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_action_delete),
                        contentDescription = stringResource(Res.string.collect_cancel_title),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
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
                    val collectionParam = buildCollectionSubjectParam(
                        type = type,
                        rate = rate,
                        comment = commentInput.text,
                        isPrivate = private,
                        rawTags = tagInput.text,
                    )
                    val progressParam = buildCollectionBookProgressParam(
                        subjectType = subject.type,
                        selectedType = type,
                        initialEpStatus = subject.interest.epStatus,
                        initialVolStatus = subject.interest.volStatus,
                        epStatus = parseBookProgressInput(epInput, subject.eps),
                        volStatus = parseBookProgressInput(volInput, subject.volumes),
                        totalEps = subject.eps,
                        totalVolumes = subject.volumes,
                    )
                    onCollectionUpdate(collectionParam, progressParam)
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
                        val uiError = remember(loadState.error) { loadState.error.toUiError() }
                        Spacer(Modifier.width(4.dp))
                        Text(
                            modifier = Modifier.weight(1f, false),
                            text = uiError.asString(),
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
 * 收藏弹窗内的书籍阅读进度步进区，包含 `Chp.`（章节）与 `Vol.`（卷数）两行数字步进与输入控件。
 *
 * @param epInput 当前章节进度输入文本。
 * @param totalEps 总章节数，`0` 表示未知。
 * @param onEpInputChange 章节进度输入文本变化回调。
 * @param volInput 当前卷数进度输入文本。
 * @param totalVolumes 总卷数，`0` 表示未知。
 * @param onVolInputChange 卷数进度输入文本变化回调。
 * @param modifier 外部修饰符。
 */
@Composable
private fun BookCollectionProgressSection(
    epInput: String,
    totalEps: Int,
    onEpInputChange: (String) -> Unit,
    volInput: String,
    totalVolumes: Int,
    onVolInputChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val volFocusRequester = remember { FocusRequester() }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        BookProgressStepperRow(
            label = stringResource(Res.string.subject_book_progress_unit_ep),
            input = epInput,
            total = totalEps,
            decreaseContentDescription = stringResource(Res.string.subject_book_progress_decrease_ep_cd),
            increaseContentDescription = stringResource(Res.string.subject_book_progress_increase_ep_cd),
            imeAction = ImeAction.Next,
            keyboardActions = KeyboardActions(
                onNext = { volFocusRequester.requestFocus() },
            ),
            onInputChange = onEpInputChange,
        )
        BookProgressStepperRow(
            label = stringResource(Res.string.subject_book_progress_unit_vol),
            input = volInput,
            total = totalVolumes,
            decreaseContentDescription = stringResource(Res.string.subject_book_progress_decrease_vol_cd),
            increaseContentDescription = stringResource(Res.string.subject_book_progress_increase_vol_cd),
            imeAction = ImeAction.Done,
            keyboardActions = KeyboardActions(
                onDone = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                },
            ),
            focusRequester = volFocusRequester,
            onInputChange = onVolInputChange,
        )
    }
}

/**
 * 单行书籍进度步进控件，支持点击 `-`/`+` 逐一增减以及直接键入精确数字。
 *
 * @param label 行前缀标签（如 `Chp.` 或 `Vol.`）。
 * @param input 当前输入框文本。
 * @param total 总数，`0` 表示未知。
 * @param decreaseContentDescription 减少按钮的无障碍描述。
 * @param increaseContentDescription 增加按钮的无障碍描述。
 * @param imeAction 软键盘动作键类型。
 * @param keyboardActions 软键盘动作回调。
 * @param focusRequester 可选输入框焦点请求器。
 * @param onInputChange 输入文本变化回调。
 */
@Composable
private fun BookProgressStepperRow(
    label: String,
    input: String,
    total: Int,
    decreaseContentDescription: String,
    increaseContentDescription: String,
    imeAction: ImeAction = ImeAction.Done,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    focusRequester: FocusRequester? = null,
    onInputChange: (String) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val currentValue = parseBookProgressInput(raw = input, total = total)
    val canDecrease = currentValue > 0
    val canIncrease = total == 0 || currentValue < total

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        Text(
            modifier = Modifier.width(44.dp),
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )

        Spacer(modifier = Modifier.weight(1f))

        Surface(
            modifier = Modifier
                .size(40.dp)
                .clip(MaterialTheme.shapes.small)
                .semantics {
                    role = Role.Button
                    contentDescription = decreaseContentDescription
                }
                .clickable(enabled = canDecrease) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onInputChange(clampBookProgress(target = currentValue - 1, total = total).toString())
                },
            shape = MaterialTheme.shapes.small,
            color = if (canDecrease) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "−",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (canDecrease) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    },
                )
            }
        }

        Row(
            modifier = Modifier
                .heightIn(min = 40.dp)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = ContentMarginHalf + 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            BasicTextField(
                modifier = Modifier
                    .width(48.dp)
                    .let { base -> if (focusRequester != null) base.focusRequester(focusRequester) else base },
                value = input,
                onValueChange = { next ->
                    val digits = next.filter { it.isDigit() }
                    if (digits.isEmpty()) {
                        onInputChange("")
                    } else {
                        onInputChange(parseBookProgressInput(raw = digits, total = total).toString())
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = imeAction,
                ),
                keyboardActions = keyboardActions,
                textStyle = MaterialTheme.typography.titleSmall.tabularNums().copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.End,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            )
            Text(
                text = "/ ${if (total == 0) "?" else total}",
                style = MaterialTheme.typography.bodySmall.tabularNums(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }

        Surface(
            modifier = Modifier
                .size(40.dp)
                .clip(MaterialTheme.shapes.small)
                .semantics {
                    role = Role.Button
                    contentDescription = increaseContentDescription
                }
                .clickable(enabled = canIncrease) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onInputChange(clampBookProgress(target = currentValue + 1, total = total).toString())
                },
            shape = MaterialTheme.shapes.small,
            color = if (canIncrease) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_add),
                    contentDescription = null,
                    tint = if (canIncrease) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    },
                    modifier = Modifier.size(18.dp),
                )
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
    ZenSegmentedBar(
        modifier = modifier,
        height = 44.dp,
    ) {
        CollectionTypeOptions.forEachIndexed { index, option ->
            if (index > 0) {
                ZenSegmentedDivider()
            }
            ZenSegmentedItem(
                modifier = Modifier.weight(1f),
                label = CollectionType.string(subjectType, option),
                selected = selectedType == option,
                onClick = { onSelect(option) },
                horizontalPadding = 6.dp,
            )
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
            onCollectionUpdate = { _, _ ->

            },
        )
    }
}
