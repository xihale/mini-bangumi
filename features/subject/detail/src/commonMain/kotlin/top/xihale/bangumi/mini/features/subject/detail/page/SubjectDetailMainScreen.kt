package top.xihale.bangumi.mini.features.subject.detail.page

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Grid
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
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
import top.xihale.bangumi.mini.shared.ui.component.button.collectionButtonColors
import top.xihale.bangumi.mini.shared.ui.component.chart.RatingBarChart
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.BgmAlertDialog
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.rememberAlertDialogState
import top.xihale.bangumi.mini.shared.ui.component.dialog.sheet.rememberSheetDialogState
import top.xihale.bangumi.mini.shared.ui.component.image.StateImage
import top.xihale.bangumi.mini.shared.ui.component.layout.box.MaxHeightFadeBox
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionKeys
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionOrigins
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedContainerBounds
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedCoverElement
import top.xihale.bangumi.mini.shared.ui.component.space.BrushVerticalHalfBlackToTransparent
import top.xihale.bangumi.mini.shared.ui.component.space.BrushVerticalTransparentToHalfBlack
import top.xihale.bangumi.mini.shared.ui.component.space.LayoutGridWidth
import top.xihale.bangumi.mini.shared.ui.component.tab.DetailSectionTitle
import top.xihale.bangumi.mini.shared.ui.component.text.BgmLinkedText
import top.xihale.bangumi.mini.shared.ui.kts.isMediumScreen
import top.xihale.bangumi.mini.shared.ui.kts.isSmallScreen
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import top.xihale.bangumi.mini.shared.ui.view.episode.EpisodePager
import top.xihale.bangumi.mini.shared.ui.view.index.IndexCardItem
import top.xihale.bangumi.mini.shared.ui.view.mono.MonoCardItem
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectCardItem
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectCollectionDialog
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectTagColumn
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectTrackingBar
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState

/**
 * [SubjectDetailMainScreen]
 *
 * @since 2025/5/11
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
    ) {
        // 收藏
        item(key = "collection", contentType = "collection") {
            SubjectDetailCollection(state, onUiEvent, onActionEvent)
        }

        // 章节
        if (hasEpisodeSection) {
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

    DetailSectionTitle(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = ContentMargin),
        title = stringResource(Res.string.global_collection),
        action = if (state.subject.interest.type == CollectionType.UNKNOWN) null else stringResource(Res.string.subject_action_deleted),
        onActionClick = { deleteConfirmDialogState.show() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentMargin),
            verticalArrangement = Arrangement.spacedBy(ContentMargin)
        ) {
            val sharedState = LocalSharedState.current

            TextButton(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                colors = collectionButtonColors(state.subject.interest.type),
                shape = MaterialTheme.shapes.small,
                onClick = {
                    if (sharedState.isLogin) collectionDialogState.show() else {
                        onUiEvent(SubjectDetailEvent.UI.OnNavScreen(Screen.SignIn))
                    }
                },
            ) {
                Text(text = state.subject.rememberDisplayMyCollectionText())
            }

            Text(
                text = state.subject.rememberDisplayCollectionInfo(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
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
    DetailSectionTitle(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = ContentMargin),
        title = stringResource(Res.string.global_episode),
        onActionClick = {}
    ) {
        val subject = state.subject
        if (subject.interest.type != CollectionType.UNKNOWN) {
            val doneActionText = CollectionType.string(subject.type, CollectionType.DONE)
            when (subject.type) {
                // 动画和电视剧
                SubjectType.ANIME, SubjectType.REAL -> {
                    val firstUnCollectEp = remember(subject.episodes) {
                        subject.episodes.firstOrNull { it.collection.status == CollectionEpisodeType.UNKNOWN }
                    }

                    SubjectTrackingBar(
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

                    SubjectTrackingBar(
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

                    SubjectTrackingBar(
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
@Composable
private fun SubjectDetailSummary(
    state: SubjectDetailState,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
    onActionEvent: (SubjectDetailEvent.Action) -> Unit,
) {
    DetailSectionTitle(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = ContentMargin),
        title = stringResource(Res.string.global_summary),
        action = stringResource(Res.string.subject_action_more),
        onActionClick = { onUiEvent(SubjectDetailEvent.UI.OnNavScreen(Screen.PreviewText(state.subject.summary))) }
    ) {
        MaxHeightFadeBox(
            modifier = Modifier
                .fillMaxWidth()
                .clickWithoutRipped { onUiEvent(SubjectDetailEvent.UI.OnNavScreen(Screen.PreviewText(state.subject.summary))) },
            maxHeight = 300.dp,
        ) {
            BgmLinkedText(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ContentMargin),
                text = state.subject.summary.ifBlank { stringResource(Res.string.global_no_summary) },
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
    DetailSectionTitle(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = ContentMargin),
        title = stringResource(Res.string.global_tag),
        onActionClick = {}
    ) {
        SubjectTagColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentMargin),
            subject = state.subject,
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
    DetailSectionTitle(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = ContentMargin),
        title = stringResource(Res.string.global_preview),
        action = stringResource(Res.string.subject_action_more),
        onActionClick = { onUiEvent(SubjectDetailEvent.UI.OnSelectedPageType(SubjectDetailTab.PREVIEW)) }
    ) {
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
    DetailSectionTitle(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = ContentMargin),
        title = stringResource(Res.string.global_parade),
        action = stringResource(Res.string.subject_action_more),
        onActionClick = {
            onUiEvent(SubjectDetailEvent.UI.OnNavScreen(Screen.Web(state.subject.paradeUrl)))
        }
    ) {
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
                        style = MaterialTheme.typography.bodyMedium,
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
    DetailSectionTitle(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = ContentMargin),
        title = stringResource(Res.string.global_detail),
        action = stringResource(Res.string.subject_action_more),
        onActionClick = { onUiEvent(SubjectDetailEvent.UI.OnNavScreen(Screen.PreviewText(state.subject.webInfo.info))) }
    ) {
        MaxHeightFadeBox(
            modifier = Modifier
                .fillMaxWidth()
                .clickWithoutRipped { onUiEvent(SubjectDetailEvent.UI.OnNavScreen(Screen.PreviewText(state.subject.webInfo.info))) },
            maxHeight = 300.dp,
        ) {
            BgmLinkedText(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ContentMargin),
                text = state.subject.webInfo.shortInfo,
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
    DetailSectionTitle(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = ContentMargin),
        title = stringResource(Res.string.global_score),
        action = stringResource(Res.string.subject_action_score),
        onActionClick = {
            onUiEvent(SubjectDetailEvent.UI.OnSelectedPageType(SubjectDetailTab.CHART))
        }
    ) {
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
                    textDecoration = TextDecoration.Underline,
                    text = stringResource(
                        Res.string.subject_standard_deviation,
                        standardDeviation.toTrimString()
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        RatingBarChart(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentMargin)
                .padding(top = ContentMargin)
                .height(200.dp),
            rating = state.subject.displayRateCountMap
        )
    }
}
@Composable
private fun SubjectDetailCharacter(
    state: SubjectDetailState,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
    onActionEvent: (SubjectDetailEvent.Action) -> Unit,
) {
    DetailSectionTitle(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = ContentMargin),
        title = stringResource(Res.string.global_character),
        action = stringResource(Res.string.subject_action_more),
        onActionClick = { onUiEvent(SubjectDetailEvent.UI.OnSelectedPageType(SubjectDetailTab.CHARACTER)) }
    ) {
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
    DetailSectionTitle(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = ContentMargin),
        title = stringResource(Res.string.global_related_subject),
        action = stringResource(Res.string.subject_action_more),
        onActionClick = {
            onUiEvent(SubjectDetailEvent.UI.OnSelectedPageType(SubjectDetailTab.RELATED))
        }
    ) {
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
    DetailSectionTitle(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = ContentMargin),
        title = stringResource(Res.string.global_related_index),
        action = stringResource(Res.string.subject_action_more),
        onActionClick = {
            onUiEvent(SubjectDetailEvent.UI.OnSelectedPageType(SubjectDetailTab.INDEX))
        }
    ) {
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
