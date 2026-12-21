package top.xihale.bangumi.mini.features.subject.detail.page

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Grid
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.xihale.bangumi.mini.shared.ui.theme.BgmPillShape
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSectionHeader
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import androidx.compose.ui.util.fastForEach
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.collect_cancel_message
import top.xihale.bangumi.mini.core_resource.resources.collect_cancel_title
import top.xihale.bangumi.mini.core_resource.resources.global_character
import top.xihale.bangumi.mini.core_resource.resources.global_collection
import top.xihale.bangumi.mini.core_resource.resources.global_detail
import top.xihale.bangumi.mini.core_resource.resources.global_episode
import top.xihale.bangumi.mini.core_resource.resources.global_no_summary
import top.xihale.bangumi.mini.core_resource.resources.global_parade
import top.xihale.bangumi.mini.core_resource.resources.global_preview
import top.xihale.bangumi.mini.core_resource.resources.global_related_index
import top.xihale.bangumi.mini.core_resource.resources.global_related_subject
import top.xihale.bangumi.mini.core_resource.resources.global_score
import top.xihale.bangumi.mini.core_resource.resources.global_summary
import top.xihale.bangumi.mini.core_resource.resources.global_tag
import top.xihale.bangumi.mini.core_resource.resources.subject_action_deleted
import top.xihale.bangumi.mini.core_resource.resources.subject_action_more
import top.xihale.bangumi.mini.core_resource.resources.subject_action_score
import top.xihale.bangumi.mini.core_resource.resources.subject_standard_deviation
import top.xihale.bangumi.mini.core_resource.resources.subject_standard_deviation_tip
import top.xihale.bangumi.mini.core_resource.resources.subject_track_dialog_title
import top.xihale.bangumi.mini.core_resource.resources.subject_track_input_disable_tip
import top.xihale.bangumi.mini.core_resource.resources.tracking_chap_all_completed
import top.xihale.bangumi.mini.core_resource.resources.tracking_ep_all_watched
import top.xihale.bangumi.mini.core_resource.resources.tracking_vol_all_read
import top.xihale.bangumi.mini.features.subject.detail.business.SubjectDetailEvent
import top.xihale.bangumi.mini.features.subject.detail.business.SubjectDetailState
import top.xihale.bangumi.mini.shared.core.types.CollectionEpisodeType
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.SubjectDetailTab
import top.xihale.bangumi.mini.shared.core.types.SubjectSortBrowserType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.core.utils.clickWithoutRipped
import top.xihale.bangumi.mini.shared.core.utils.toTrimString
import top.xihale.bangumi.mini.shared.data.manager.shared.LocalSharedState
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectProgressParam
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectBrowserBody
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeRating
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.ui.component.chart.RatingBarChart
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.BgmAlertDialog
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.BgmAlertInputDialog
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.rememberAlertDialogState
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.rememberAlertInputDialogState
import top.xihale.bangumi.mini.shared.ui.component.dialog.sheet.rememberSheetDialogState
import top.xihale.bangumi.mini.shared.ui.component.image.StateImage
import top.xihale.bangumi.mini.shared.ui.component.layout.box.MaxHeightFadeBox
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionKeys
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionOrigins
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedContainerBounds
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedCoverElement
import top.xihale.bangumi.mini.shared.ui.component.popup.LocalPopupTipState
import top.xihale.bangumi.mini.shared.ui.component.space.BrushVerticalHalfBlackToTransparent
import top.xihale.bangumi.mini.shared.ui.component.space.BrushVerticalTransparentToHalfBlack
import top.xihale.bangumi.mini.shared.ui.component.space.LayoutGridWidth
import top.xihale.bangumi.mini.shared.ui.component.text.BgmLinkedText
import top.xihale.bangumi.mini.shared.ui.kts.isMediumScreen
import top.xihale.bangumi.mini.shared.ui.kts.isSmallScreen
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import top.xihale.bangumi.mini.shared.ui.theme.semanticColors
import top.xihale.bangumi.mini.shared.ui.view.episode.EpisodePager
import top.xihale.bangumi.mini.shared.ui.view.index.IndexCardItem
import top.xihale.bangumi.mini.shared.ui.view.mono.MonoCardItem
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectCardItem
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectCollectionDialog
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectTagColumn
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState

/**
 * 条目详情概览页，以无卡片边框的开放编辑风画布与充足纵向留白组织收藏、进度、简介、标签与关联内容。
 *
 * @param state 条目详情页面状态。
 * @param onUiEvent 页面导航与切换 Tab 等 UI 事件回调。
 * @param onActionEvent 收藏与进度变更等业务动作回调。
 */
@Composable
fun SubjectDetailMainScreen(
    state: SubjectDetailState,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
    onActionEvent: (SubjectDetailEvent.Action) -> Unit,
) {
    val listState = rememberScrollUpLazyListState()
    val hasEpisodeSection = state.subject.type == SubjectType.MUSIC
        || state.subject.type == SubjectType.REAL
        || state.subject.type == SubjectType.ANIME
    val hasVisualMediaSection = state.subject.type == SubjectType.REAL || state.subject.type == SubjectType.ANIME

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(top = ContentMargin, bottom = zenContentBottomPadding()),
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        // 收藏
        item(key = "collection", contentType = "collection") {
            SubjectDetailCollection(state, onUiEvent, onActionEvent)
        }

        // 章节（未加载出章节且无收藏进度条时隐藏空标题）
        val showEpisodeSection = hasEpisodeSection && (
            state.subject.episodes.isNotEmpty() || state.subject.interest.type != CollectionType.UNKNOWN
        )
        if (showEpisodeSection) {
            item(key = "episode", contentType = "episode") {
                SubjectDetailEpisode(state, onUiEvent, onActionEvent)
            }
        }

        // 描述
        item(key = "summary", contentType = "summary") {
            SubjectDetailSummary(state, onUiEvent, onActionEvent)
        }
        // 标签
        item(key = "tag", contentType = "tag") {
            SubjectDetailTag(state, onUiEvent, onActionEvent)
        }

        // 图片预览 | 巡礼数据（按需组合，避免首屏抢占主线程与图片带宽）
        if (hasVisualMediaSection && state.photo.photos.isNotEmpty()) {
            item(key = "preview", contentType = "preview") {
                SubjectDetailPreview(state, onUiEvent, onActionEvent)
            }
        }
        if (hasVisualMediaSection && state.parade.litePoints.isNotEmpty()) {
            item(key = "parade", contentType = "parade") {
                SubjectDetailParade(state, onUiEvent, onActionEvent)
            }
        }

        // 详细信息
        item(key = "info", contentType = "info") {
            SubjectDetailInfo(state, onUiEvent, onActionEvent)
        }
        // 评分
        item(key = "score", contentType = "score") {
            SubjectDetailScore(state, onUiEvent, onActionEvent)
        }
        // 相关人物
        item(key = "character", contentType = "character") {
            SubjectDetailCharacter(state, onUiEvent, onActionEvent)
        }
        // 相关条目
        item(key = "related", contentType = "related") {
            SubjectDetailRelated(state, onUiEvent, onActionEvent)
        }
        // 相关目录
        item(key = "index", contentType = "index") {
            SubjectDetailIndexList(state, onUiEvent, onActionEvent)
        }
    }
}

/**
 * 根据条目收藏状态返回对应的状态实心背景色与高对比度前景文字色，保持与原始收藏按钮语义色一致。
 *
 * @param type 收藏状态类型。
 * @return 与当前收藏状态及明暗主题匹配的 [ButtonColors]。
 */
@Composable
private fun subjectCollectionButtonColors(@CollectionType type: Int): ButtonColors {
    val colorScheme = MaterialTheme.colorScheme
    val semantic = MaterialTheme.semanticColors
    return when (type) {
        CollectionType.WISH -> ButtonDefaults.textButtonColors(
            containerColor = semantic.statusWish,
            contentColor = colorScheme.onPrimary,
        )

        CollectionType.DOING -> ButtonDefaults.textButtonColors(
            containerColor = semantic.statusDoing,
            contentColor = colorScheme.onPrimary,
        )

        CollectionType.DONE -> ButtonDefaults.textButtonColors(
            containerColor = semantic.statusDone,
            contentColor = colorScheme.onPrimary,
        )

        CollectionType.ASIDE -> ButtonDefaults.textButtonColors(
            containerColor = semantic.statusOnHold,
            contentColor = colorScheme.onPrimary,
        )

        CollectionType.DROP -> ButtonDefaults.textButtonColors(
            containerColor = semantic.statusDropped,
            contentColor = colorScheme.onPrimary,
        )

        else -> ButtonDefaults.textButtonColors(
            containerColor = colorScheme.primary,
            contentColor = colorScheme.onPrimary,
        )
    }
}

@Composable
private fun SubjectDetailCollection(
    state: SubjectDetailState,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
    onActionEvent: (SubjectDetailEvent.Action) -> Unit,
) {
    val deleteConfirmDialogState = rememberAlertDialogState()
    val collectionDialogState = rememberSheetDialogState()

    BgmAlertDialog(
        state = deleteConfirmDialogState,
        title = stringResource(Res.string.collect_cancel_title),
        text = stringResource(Res.string.collect_cancel_message),
        onConfirm = {
            deleteConfirmDialogState.dismiss()
            onActionEvent(SubjectDetailEvent.Action.DeleteCollection)
        }
    )

    SubjectCollectionDialog(
        state = collectionDialogState,
        loadState = state.loading,
        subject = state.subject,
        myTags = state.myTags,
        onCollectionUpdate = {
            onActionEvent(SubjectDetailEvent.Action.OnUpdateSubjectCollection(it, showLoadingDialog = false))
        }
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ContentMargin),
    ) {
        ZenSectionHeader(
            title = stringResource(Res.string.global_collection),
            actionText = if (state.subject.interest.type != CollectionType.UNKNOWN) {
                stringResource(Res.string.subject_action_deleted)
            } else {
                null
            },
            onActionClick = if (state.subject.interest.type != CollectionType.UNKNOWN) {
                { deleteConfirmDialogState.show() }
            } else {
                null
            },
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentMargin),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf + 2.dp),
        ) {
            val sharedState = LocalSharedState.current

            TextButton(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                colors = subjectCollectionButtonColors(state.subject.interest.type),
                shape = MaterialTheme.shapes.medium,
                onClick = {
                    if (sharedState.isLogin) collectionDialogState.show() else {
                        onUiEvent(SubjectDetailEvent.UI.OnNavScreen(Screen.SignIn))
                    }
                },
            ) {
                Text(
                    text = state.subject.rememberDisplayMyCollectionText(),
                    style = MaterialTheme.typography.labelLarge.tabularNums(),
                )
            }

            Text(
                text = state.subject.rememberDisplayCollectionInfo(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall.tabularNums(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SubjectDetailEpisode(
    state: SubjectDetailState,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
    onActionEvent: (SubjectDetailEvent.Action) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ContentMargin),
    ) {
        ZenSectionHeader(title = stringResource(Res.string.global_episode))
        val subject = state.subject
        if (subject.interest.type != CollectionType.UNKNOWN) {
            val doneActionText = CollectionType.string(subject.type, CollectionType.DONE)
            when (subject.type) {
                // 动画和电视剧
                SubjectType.ANIME, SubjectType.REAL -> {
                    val firstUnCollectEp = remember(subject.episodes) {
                        subject.episodes.firstOrNull { it.collection.status == CollectionEpisodeType.UNKNOWN }
                    }

                    SubjectEpisodeTrackingRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = ContentMargin),
                        status = subject.interest.epStatus,
                        total = subject.eps,
                        button = buildString {
                            if (firstUnCollectEp == null) append(stringResource(Res.string.tracking_ep_all_watched)) else {
                                append("Ep.")
                                append(firstUnCollectEp.sortOrder.toTrimString())
                                append(doneActionText)
                            }
                        },
                        onClickIncrease = {
                            // 进度加一；若全部剧集均已标记则直接标为看过
                            if (firstUnCollectEp != null) {
                                onActionEvent(
                                    SubjectDetailEvent.Action.OnUpdateEpisodeCollection(
                                        episodes = listOf(firstUnCollectEp),
                                        type = CollectionEpisodeType.DONE
                                    )
                                )
                            } else if (subject.interest.type != CollectionType.DONE) {
                                onActionEvent(
                                    SubjectDetailEvent.Action.OnUpdateSubjectCollection(
                                        update = CollectionSubjectParam(type = CollectionType.DONE),
                                        showLoadingDialog = true,
                                    )
                                )
                            }
                        }
                    )
                }
                // 书籍
                SubjectType.BOOK -> {
                    val nextEp = subject.interest.epStatus + 1
                    val nextVol = subject.interest.volStatus + 1

                    SubjectEpisodeTrackingRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = ContentMargin),
                        status = subject.interest.epStatus,
                        total = subject.eps,
                        button = buildString {
                            when {
                                subject.eps == 0 -> append("Chap.$nextEp$doneActionText")
                                nextEp >= subject.eps -> append(stringResource(Res.string.tracking_chap_all_completed))
                                else -> append("Chap.$nextEp$doneActionText")
                            }
                        },
                        onInputChangeConfirm = {
                            // 直接更新进度值
                            onActionEvent(
                                SubjectDetailEvent.Action.OnUpdateSubjectProgress(
                                    update = CollectionSubjectProgressParam(epStatus = it)
                                )
                            )
                        },
                        onClickIncrease = {
                            // 直接更新进度值
                            onActionEvent(
                                SubjectDetailEvent.Action.OnUpdateSubjectProgress(
                                    update = CollectionSubjectProgressParam(epStatus = nextEp)
                                )
                            )
                        }
                    )

                    SubjectEpisodeTrackingRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = ContentMargin),
                        status = subject.interest.volStatus,
                        total = subject.volumes,
                        button = buildString {
                            when {
                                subject.volumes == 0 -> append("Vol.$nextVol$doneActionText")
                                nextVol >= subject.volumes -> append(stringResource(Res.string.tracking_vol_all_read))
                                else -> append("Vol.$nextVol$doneActionText")
                            }
                        },
                        onInputChangeConfirm = {
                            // 直接更新进度值
                            onActionEvent(
                                SubjectDetailEvent.Action.OnUpdateSubjectProgress(
                                    update = CollectionSubjectProgressParam(volStatus = it)
                                )
                            )
                        },
                        onClickIncrease = {
                            // 直接更新进度值
                            onActionEvent(
                                SubjectDetailEvent.Action.OnUpdateSubjectProgress(
                                    update = CollectionSubjectProgressParam(volStatus = nextVol)
                                )
                            )
                        }
                    )
                }
            }
        }

        if (state.subject.episodes.isNotEmpty()) {
            EpisodePager(
                modifier = Modifier.fillMaxWidth(),
                episodes = state.subject.episodes,
                onEpisodeChange = { eps, type ->
                    onActionEvent(SubjectDetailEvent.Action.OnUpdateEpisodeCollection(eps, type))
                },
                onClickEpisode = { }
            )
        }
    }
}

/**
 * 详情页专用精简追番进度行，采用细圆角进度条与右侧轻描边操作按钮，避免厚重胶囊挤压。
 *
 * @param status 当前已完成进度。
 * @param total 总话数或章节数，`0` 表示未知。
 * @param button 操作按钮文案。
 * @param onClickIncrease 点击推进进度回调。
 * @param modifier 外部修饰符。
 * @param onInputChangeConfirm 手动输入进度确认回调，为空时点击提示使用格子批量标记。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SubjectEpisodeTrackingRow(
    status: Int,
    total: Int,
    button: String,
    onClickIncrease: () -> Unit,
    modifier: Modifier = Modifier,
    onInputChangeConfirm: ((Int) -> Unit)? = null,
) {
    val inputDialogState = rememberAlertInputDialogState()
    val popupTipState = LocalPopupTipState.current
    val haptic = LocalHapticFeedback.current
    val dialogTitle = stringResource(Res.string.subject_track_dialog_title)
    val inputDisabledText = stringResource(Res.string.subject_track_input_disable_tip)

    val targetProgress = when {
        total > 0 -> (status / total.toFloat()).coerceIn(0f, 1f)
        status > 0 -> 1f
        else -> 0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "SubjectDetailEpisodeProgress",
    )

    BgmAlertInputDialog(
        state = inputDialogState,
        onConfirm = {
            onInputChangeConfirm?.invoke(it.value.toIntOrNull() ?: 0)
        },
    )

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ContentMargin),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(MaterialTheme.shapes.extraSmall)
                .clickable {
                    if (onInputChangeConfirm != null) {
                        inputDialogState.show {
                            it.copy(
                                title = dialogTitle,
                                singleLine = true,
                                onlyNumber = true,
                                value = status.toString(),
                            )
                        }
                    } else {
                        popupTipState.showToast(inputDisabledText)
                    }
                }
                .padding(vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "$status/${if (total == 0) "*" else total}",
                style = MaterialTheme.typography.labelMedium.tabularNums(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(BgmPillShape),
                gapSize = 0.dp,
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                strokeCap = StrokeCap.Round,
                drawStopIndicator = {},
                progress = { animatedProgress },
            )
        }

        Surface(
            modifier = Modifier.height(32.dp),
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClickIncrease()
            },
            shape = MaterialTheme.shapes.small,
            color = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.primary,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
            ),
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = button,
                    style = MaterialTheme.typography.labelMedium.tabularNums().copy(
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SubjectDetailSummary(
    state: SubjectDetailState,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
    onActionEvent: (SubjectDetailEvent.Action) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ContentMargin),
    ) {
        ZenSectionHeader(
            title = stringResource(Res.string.global_summary),
            actionText = stringResource(Res.string.subject_action_more),
            onActionClick = { onUiEvent(SubjectDetailEvent.UI.OnNavScreen(Screen.PreviewText(state.subject.summary))) },
        )
        MaxHeightFadeBox(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onUiEvent(SubjectDetailEvent.UI.OnNavScreen(Screen.PreviewText(state.subject.summary))) },
            maxHeight = 240.dp,
        ) {
            BgmLinkedText(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ContentMargin),
                text = state.subject.summary.ifBlank { stringResource(Res.string.global_no_summary) },
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    lineHeight = 23.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                ),
            )
        }
    }
}

@Composable
private fun SubjectDetailTag(
    state: SubjectDetailState,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
    onActionEvent: (SubjectDetailEvent.Action) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ContentMargin),
    ) {
        ZenSectionHeader(title = stringResource(Res.string.global_tag))
        SubjectTagColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentMargin)
                .animateContentSize(),
            subject = state.subject,
            initialMaxTags = 9,
            onClick = {
                onUiEvent(
                    SubjectDetailEvent.UI.OnNavScreen(
                        Screen.SubjectBrowser(
                            body = SubjectBrowserBody(
                                subjectType = SubjectType.ANIME,
                                sort = SubjectSortBrowserType.TRENDS,
                                tags = persistentListOf(it.name)
                            )
                        )
                    )
                )
            }
        )
    }
}
@Composable
private fun SubjectDetailPreview(
    state: SubjectDetailState,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
    onActionEvent: (SubjectDetailEvent.Action) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ContentMargin),
    ) {
        ZenSectionHeader(
            title = stringResource(Res.string.global_preview),
            actionText = stringResource(Res.string.subject_action_more),
            onActionClick = { onUiEvent(SubjectDetailEvent.UI.OnSelectedPageType(SubjectDetailTab.PREVIEW)) },
        )
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp),
            contentPadding = PaddingValues(horizontal = ContentMargin),
            horizontalArrangement = Arrangement.spacedBy(ContentMargin)
        ) {
            itemsIndexed(
                items = state.photo.photos,
                key = { index, item ->
                    val thumbImage = item.image.small ?: item.displayNormalImage
                    thumbImage.url?.ifBlank { "photo_$index" } ?: "photo_$index"
                },
                contentType = { _, _ -> "Photo" },
            ) { index, item ->
                val thumbImage = item.image.small ?: item.displayNormalImage
                val largeImageUrl = item.displayLargeImage.url.orEmpty()
                StateImage(
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(thumbImage.displayAspect)
                        .clip(MaterialTheme.shapes.small)
                        .clickable {
                            onUiEvent(
                                SubjectDetailEvent.UI.OnNavScreen(
                                    Screen.PreviewMain(
                                        index,
                                        state.photo.photos.map { it.displayLargeImage.url.orEmpty() }
                                    )
                                )
                            )
                        },
                    model = thumbImage.url,
                    shape = MaterialTheme.shapes.small,
                    sharedBoundsKey = largeImageUrl,
                    trackImageSource = true,
                    sourceCornerRadius = 8.dp,
                )
            }
        }
    }
}
@Composable
private fun SubjectDetailParade(
    state: SubjectDetailState,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
    onActionEvent: (SubjectDetailEvent.Action) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ContentMargin),
    ) {
        ZenSectionHeader(
            title = stringResource(Res.string.global_parade),
            actionText = stringResource(Res.string.subject_action_more),
            onActionClick = {
                onUiEvent(SubjectDetailEvent.UI.OnNavScreen(Screen.Web(state.subject.paradeUrl)))
            },
        )
        val photos = state.parade.litePoints.orEmpty()

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp),
            contentPadding = PaddingValues(horizontal = ContentMargin),
            horizontalArrangement = Arrangement.spacedBy(ContentMargin)
        ) {
            itemsIndexed(
                items = photos,
                key = { index, item -> "${item.id}_${item.ep}_$index" },
                contentType = { _, _ -> "Parade" },
            ) { _, item ->
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(16 / 9f)
                        .clip(MaterialTheme.shapes.small)
                        .clickable { onUiEvent(SubjectDetailEvent.UI.OnNavScreen(Screen.Web(state.subject.paradeUrl))) }
                ) {
                    StateImage(
                        modifier = Modifier.matchParentSize(),
                        model = item.image,
                    )

                    Text(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(BrushVerticalHalfBlackToTransparent)
                            .padding(horizontal = ContentMarginHalf)
                            .padding(top = ContentMarginHalf, bottom = ContentMarginHalf * 2),
                        text = item.displayEp,
                        textAlign = TextAlign.End,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium.tabularNums(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(BrushVerticalTransparentToHalfBlack)
                            .padding(horizontal = ContentMarginHalf)
                            .padding(bottom = ContentMarginHalf, top = ContentMarginHalf * 2)
                            .align(Alignment.BottomCenter),
                        text = item.cn.orEmpty().ifBlank { item.name.orEmpty() },
                        color = Color.White,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
@Composable
private fun SubjectDetailInfo(
    state: SubjectDetailState,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
    onActionEvent: (SubjectDetailEvent.Action) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ContentMargin),
    ) {
        ZenSectionHeader(
            title = stringResource(Res.string.global_detail),
            actionText = stringResource(Res.string.subject_action_more),
            onActionClick = { onUiEvent(SubjectDetailEvent.UI.OnNavScreen(Screen.PreviewText(state.subject.webInfo.info))) },
        )
        MaxHeightFadeBox(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onUiEvent(SubjectDetailEvent.UI.OnNavScreen(Screen.PreviewText(state.subject.webInfo.info))) },
            maxHeight = 260.dp,
        ) {
            BgmLinkedText(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ContentMargin),
                text = state.subject.webInfo.shortInfo,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    lineHeight = 23.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                ),
            )
        }
    }
}
@Composable
private fun SubjectDetailScore(
    state: SubjectDetailState,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
    onActionEvent: (SubjectDetailEvent.Action) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        ZenSectionHeader(
            title = stringResource(Res.string.global_score),
            actionText = stringResource(Res.string.subject_action_score),
            onActionClick = {
                onUiEvent(SubjectDetailEvent.UI.OnSelectedPageType(SubjectDetailTab.CHART))
            },
        )
        val standardDeviation = state.subject.rememberDisplayStandardDeviation()
        if (standardDeviation > 0) {
            val tooltipState = rememberTooltipState(isPersistent = true)
            TooltipBox(
                modifier = Modifier.padding(horizontal = ContentMargin),
                state = tooltipState,
                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below, 4.dp),
                tooltip = {
                    PlainTooltip(
                        modifier = Modifier.padding(horizontal = ContentMargin),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        shape = MaterialTheme.shapes.small,
                        shadowElevation = 1.dp
                    ) {
                        Text(
                            modifier = Modifier.padding(ContentMarginHalf),
                            text = stringResource(Res.string.subject_standard_deviation_tip),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            ) {
                val scope = rememberCoroutineScope()
                Text(
                    modifier = Modifier.clickWithoutRipped {
                        scope.launch {
                            if (tooltipState.isVisible) tooltipState.dismiss() else tooltipState.show()
                        }
                    },
                    text = stringResource(
                        Res.string.subject_standard_deviation,
                        standardDeviation.toTrimString()
                    ),
                    style = MaterialTheme.typography.bodyMedium.tabularNums(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        RatingBarChart(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentMargin)
                .padding(top = ContentMarginHalf)
                .height(200.dp),
            rating = state.subject.displayRateCountMap,
        )
    }
}
@Composable
private fun SubjectDetailCharacter(
    state: SubjectDetailState,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
    onActionEvent: (SubjectDetailEvent.Action) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ContentMargin),
    ) {
        ZenSectionHeader(
            title = stringResource(Res.string.global_character),
            actionText = stringResource(Res.string.subject_action_more),
            onActionClick = { onUiEvent(SubjectDetailEvent.UI.OnSelectedPageType(SubjectDetailTab.CHARACTER)) },
        )
        val column = if (isSmallScreen) 3 else if (isMediumScreen) 5 else 7
        val row = if (isSmallScreen) 3 else if (isMediumScreen) 2 else 1

        val gridSpacing = ContentMargin
        Grid(
            config = {
                repeat(column) { column(minmax(0.dp, 1.fr)) }
                gap(gridSpacing)
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentMargin),
        ) {
            val items = remember(column, state.characters) {
                state.characters.take(column * row)
            }

            items.fastForEach {
                val originTag = "subj_char_${state.id}"
                MonoCardItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .sharedContainerBounds(
                            key = SharedTransitionKeys.monoCard(it.id, it.type.toString(), originTag),
                            shape = MaterialTheme.shapes.small,
                            enabled = it.id > 0L,
                        ),
                    avatarModifier = Modifier.sharedCoverElement(
                        key = SharedTransitionKeys.monoAvatar(it.id, it.type.toString(), originTag),
                        enabled = it.id > 0L,
                    ),
                    item = it,
                    onClick = { id, type ->
                        SharedTransitionOrigins.selectMono(id, type.toString(), originTag)
                        onUiEvent(SubjectDetailEvent.UI.OnNavScreen(Screen.MonoDetail(id, type)))
                    }
                )
            }
        }
    }
}
@Composable
private fun SubjectDetailRelated(
    state: SubjectDetailState,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
    onActionEvent: (SubjectDetailEvent.Action) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ContentMargin),
    ) {
        ZenSectionHeader(
            title = stringResource(Res.string.global_related_subject),
            actionText = stringResource(Res.string.subject_action_more),
            onActionClick = {
                onUiEvent(SubjectDetailEvent.UI.OnSelectedPageType(SubjectDetailTab.RELATED))
            },
        )
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = ContentMargin),
            horizontalArrangement = Arrangement.spacedBy(ContentMargin)
        ) {
            items(state.related, key = { it.subject.id }, contentType = { "Subject" }) {
                val originTag = "subj_rel_${state.id}"
                SubjectCardItem(
                    modifier = Modifier
                        .width(LayoutGridWidth)
                        .sharedContainerBounds(
                            key = SharedTransitionKeys.subjectCard(it.subject.id, originTag),
                            shape = MaterialTheme.shapes.small,
                            enabled = it.subject.id > 0L && it.subject.id != state.id,
                        ),
                    coverModifier = Modifier.sharedCoverElement(
                        key = SharedTransitionKeys.subjectCover(it.subject.id, originTag),
                        enabled = it.subject.id > 0L && it.subject.id != state.id,
                    ),
                    display = it,
                    maxLine = 1,
                    onClick = {
                        SharedTransitionOrigins.selectSubject(it.subject.id, originTag)
                        onUiEvent(SubjectDetailEvent.UI.OnNavScreen(Screen.SubjectDetail(it.subject.id)))
                    },
                )
            }
        }
    }
}

@Composable
private fun SubjectDetailIndexList(
    state: SubjectDetailState,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
    onActionEvent: (SubjectDetailEvent.Action) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ContentMargin),
    ) {
        ZenSectionHeader(
            title = stringResource(Res.string.global_related_index),
            actionText = stringResource(Res.string.subject_action_more),
            onActionClick = {
                onUiEvent(SubjectDetailEvent.UI.OnSelectedPageType(SubjectDetailTab.INDEX))
            },
        )
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = ContentMargin),
            horizontalArrangement = Arrangement.spacedBy(ContentMargin)
        ) {
            items(
                state.subject.webInfo.indexList,
                key = { it.id },
                contentType = { "Index" }
            ) {
                val originTag = "subj_idx_${state.id}"
                IndexCardItem(
                    modifier = Modifier
                        .width(180.dp)
                        .fillParentMaxHeight()
                        .sharedContainerBounds(
                            key = SharedTransitionKeys.indexCard(it.id.toString(), originTag),
                            shape = MaterialTheme.shapes.medium,
                            enabled = it.id > 0L,
                        ),
                    item = it,
                    onClick = {
                        SharedTransitionOrigins.selectIndex(it.id.toString(), originTag)
                        onUiEvent(SubjectDetailEvent.UI.OnNavScreen(Screen.IndexDetail(it.id)))
                    }
                )
            }
        }
    }
}

@Preview
@Composable
private fun SubjectDetailMainScreenPreview() {
    PreviewColumn {
        SubjectDetailMainScreen(
            state = SubjectDetailState(
                id = 1,
                subject = ComposeSubject(
                    id = 1,
                    name = "Subject Name",
                    nameCn = "条目名称",
                    summary = "这是一段条目简介。这是一段条目简介。这是一段条目简介。这是一段条目简介。这是一段条目简介。",
                    type = SubjectType.ANIME,
                    rating = ComposeRating(score = 8.5, total = 1000)
                )
            ),
            onUiEvent = {},
            onActionEvent = {}
        )
    }
}
