package top.xihale.bangumi.mini.features.subject.detail.page

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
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
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import top.xihale.bangumi.mini.core_resource.resources.global_recommendation_subject
import top.xihale.bangumi.mini.core_resource.resources.global_related_index
import top.xihale.bangumi.mini.core_resource.resources.global_related_subject
import top.xihale.bangumi.mini.core_resource.resources.global_score
import top.xihale.bangumi.mini.core_resource.resources.global_summary
import top.xihale.bangumi.mini.core_resource.resources.global_tag
import top.xihale.bangumi.mini.core_resource.resources.subject_action_deleted
import top.xihale.bangumi.mini.core_resource.resources.subject_action_more
import top.xihale.bangumi.mini.core_resource.resources.subject_action_score
import top.xihale.bangumi.mini.core_resource.resources.subject_book_progress
import top.xihale.bangumi.mini.core_resource.resources.subject_book_progress_hint
import top.xihale.bangumi.mini.core_resource.resources.subject_book_progress_unit_ep
import top.xihale.bangumi.mini.core_resource.resources.subject_book_progress_unit_vol
import top.xihale.bangumi.mini.core_resource.resources.subject_recommendation_count
import top.xihale.bangumi.mini.core_resource.resources.subject_standard_deviation
import top.xihale.bangumi.mini.core_resource.resources.subject_standard_deviation_tip
import top.xihale.bangumi.mini.core_resource.resources.tracking_increase_ep_cd
import top.xihale.bangumi.mini.core_resource.resources.tracking_increase_vol_cd
import top.xihale.bangumi.mini.features.subject.detail.business.SubjectDetailEvent
import top.xihale.bangumi.mini.features.subject.detail.business.SubjectDetailOverviewSlice
import top.xihale.bangumi.mini.features.subject.detail.business.SubjectDetailState
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.LoadingState
import top.xihale.bangumi.mini.shared.core.types.SubjectDetailTab
import top.xihale.bangumi.mini.shared.core.types.SubjectSortBrowserType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.core.utils.clickWithoutRipped
import top.xihale.bangumi.mini.shared.core.utils.toTrimString
import top.xihale.bangumi.mini.shared.data.manager.shared.currentIsLogin
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectProgressParam
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectBrowserBody
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoDisplay
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeParade
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeRating
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeTag
import top.xihale.bangumi.mini.shared.data.model.response.bgm.index.ComposeIndex
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeRelation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRecommendation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.data.model.response.db.ComposeDoubanPhoto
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
import top.xihale.bangumi.mini.shared.ui.component.text.BgmLinkedText
import top.xihale.bangumi.mini.shared.ui.kts.isMediumScreen
import top.xihale.bangumi.mini.shared.ui.kts.isSmallScreen
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.LocalReducedMotion
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import top.xihale.bangumi.mini.shared.ui.theme.semanticColors
import top.xihale.bangumi.mini.shared.ui.view.episode.EpisodePager
import top.xihale.bangumi.mini.shared.ui.view.index.IndexCardItem
import top.xihale.bangumi.mini.shared.ui.view.mono.MonoCardItem
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectCardItem
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectCollectionDialog
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectQuickTrackingBar
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectTagColumn
import top.xihale.bangumi.mini.shared.ui.view.subject.buildBookSlideOptions
import top.xihale.bangumi.mini.shared.ui.view.subject.clampBookProgress
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState

/**
 * 条目详情概览页，以无卡片边框的开放编辑风画布与充足纵向留白组织收藏、章节、简介、标签与关联内容。
 *
 * @param overview 条目详情概览切片数据。
 * @param onUiEvent 页面导航与切换 Tab 等 UI 事件回调。
 * @param onActionEvent 收藏与进度变更等业务动作回调。
 */
@Composable
fun SubjectDetailMainScreen(
    overview: SubjectDetailOverviewSlice,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
    onActionEvent: (SubjectDetailEvent.Action) -> Unit,
) {
    val listState = rememberScrollUpLazyListState()
    val hasBookProgressSection = overview.subject.type == SubjectType.BOOK
        && overview.subject.interest.type != CollectionType.UNKNOWN
    val hasEpisodeSection = overview.subject.type == SubjectType.MUSIC
        || overview.subject.type == SubjectType.REAL
        || overview.subject.type == SubjectType.ANIME
    val hasVisualMediaSection = overview.subject.type == SubjectType.REAL || overview.subject.type == SubjectType.ANIME

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(top = ContentMargin, bottom = zenContentBottomPadding()),
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        // 收藏
        item(key = "collection", contentType = "collection") {
            SubjectDetailCollection(
                subject = overview.subject,
                myTags = overview.myTags,
                loading = overview.loading,
                onUiEvent = onUiEvent,
                onActionEvent = onActionEvent,
            )
        }

        // 书籍阅读进度（已收藏的书籍条目直接展示章节与卷数进度）
        if (hasBookProgressSection) {
            item(key = "book_progress", contentType = "book_progress") {
                SubjectDetailBookProgress(
                    subject = overview.subject,
                    onActionEvent = onActionEvent,
                )
            }
        }

        // 章节（未加载出章节时隐藏空标题）
        if (hasEpisodeSection && overview.subject.episodes.isNotEmpty()) {
            item(key = "episode", contentType = "episode") {
                SubjectDetailEpisode(
                    episodes = overview.subject.episodes,
                    onUiEvent = onUiEvent,
                    onActionEvent = onActionEvent,
                )
            }
        }

        // 描述
        item(key = "summary", contentType = "summary") {
            SubjectDetailSummary(
                summary = overview.subject.summary,
                onUiEvent = onUiEvent,
            )
        }
        // 标签
        item(key = "tag", contentType = "tag") {
            SubjectDetailTag(
                subject = overview.subject,
                onUiEvent = onUiEvent,
            )
        }

        // 图片预览 | 巡礼数据（按需组合，避免首屏抢占主线程与图片带宽）
        if (hasVisualMediaSection && overview.photos.isNotEmpty()) {
            item(key = "preview", contentType = "preview") {
                SubjectDetailPreview(
                    photos = overview.photos,
                    onUiEvent = onUiEvent,
                )
            }
        }
        if (hasVisualMediaSection && overview.paradePoints.isNotEmpty()) {
            item(key = "parade", contentType = "parade") {
                SubjectDetailParade(
                    paradeUrl = overview.subject.paradeUrl,
                    litePoints = overview.paradePoints,
                    onUiEvent = onUiEvent,
                )
            }
        }

        // 详细信息
        item(key = "info", contentType = "info") {
            SubjectDetailInfo(
                shortInfo = overview.subject.webInfo.shortInfo,
                info = overview.subject.webInfo.info,
                onUiEvent = onUiEvent,
            )
        }
        // 评分
        item(key = "score", contentType = "score") {
            SubjectDetailScore(
                rating = overview.subject.rating,
                onUiEvent = onUiEvent,
            )
        }
        // 相关人物
        item(key = "character", contentType = "character") {
            SubjectDetailCharacter(
                id = overview.id,
                characters = overview.characters,
                onUiEvent = onUiEvent,
            )
        }
        // 相关条目
        item(key = "related", contentType = "related") {
            SubjectDetailRelated(
                id = overview.id,
                related = overview.related,
                onUiEvent = onUiEvent,
            )
        }
        // 相似推荐（无推荐或尚未加载时隐藏）
        if (overview.recommendations.isNotEmpty()) {
            item(key = "recommendation", contentType = "recommendation") {
                SubjectDetailRecommendation(
                    id = overview.id,
                    recommendations = overview.recommendations,
                    onUiEvent = onUiEvent,
                )
            }
        }
        // 相关目录
        item(key = "index", contentType = "index") {
            SubjectDetailIndexList(
                id = overview.id,
                indexList = overview.subject.webInfo.indexList,
                onUiEvent = onUiEvent,
            )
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
    subject: ComposeSubject,
    myTags: ImmutableList<ComposeTag>,
    loading: LoadingState,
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
        loadState = loading,
        subject = subject,
        myTags = myTags,
        onCollectionDelete = {
            collectionDialogState.dismiss()
            onActionEvent(SubjectDetailEvent.Action.DeleteCollection)
        },
        onCollectionUpdate = { collectionParam, progressParam ->
            onActionEvent(
                SubjectDetailEvent.Action.OnUpdateSubjectCollection(
                    update = collectionParam,
                    showLoadingDialog = false,
                    progressUpdate = progressParam,
                )
            )
        }
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ContentMargin),
    ) {
        ZenSectionHeader(
            title = stringResource(Res.string.global_collection),
            actionText = if (subject.interest.type != CollectionType.UNKNOWN) {
                stringResource(Res.string.subject_action_deleted)
            } else {
                null
            },
            onActionClick = if (subject.interest.type != CollectionType.UNKNOWN) {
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
            val isLogin = currentIsLogin()

            TextButton(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                colors = subjectCollectionButtonColors(subject.interest.type),
                shape = MaterialTheme.shapes.medium,
                onClick = {
                    if (isLogin) collectionDialogState.show() else {
                        onUiEvent(SubjectDetailEvent.UI.OnNavScreen(Screen.SignIn))
                    }
                },
            ) {
                Text(
                    text = subject.rememberDisplayMyCollectionText(),
                    style = MaterialTheme.typography.labelLarge.tabularNums(),
                )
            }

            Text(
                text = subject.rememberDisplayCollectionInfo(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall.tabularNums(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * 书籍条目详情页的内联阅读进度区块，沿用无边框 Zen Editorial 排布，提供 `Chp.` 与 `Vol.` 两行快速步进与输入条。
 *
 * @param subject 当前书籍条目数据。
 * @param onActionEvent 进度更新业务动作回调。
 */
@Composable
private fun SubjectDetailBookProgress(
    subject: ComposeSubject,
    onActionEvent: (SubjectDetailEvent.Action) -> Unit,
) {
    val epStatus = subject.interest.epStatus
    val epSlideOptions = remember(epStatus, subject.eps) {
        buildBookSlideOptions(status = epStatus, total = subject.eps)
    }
    val canIncreaseEp = subject.eps == 0 || epStatus < subject.eps

    val volStatus = subject.interest.volStatus
    val volSlideOptions = remember(volStatus, subject.volumes) {
        buildBookSlideOptions(status = volStatus, total = subject.volumes)
    }
    val canIncreaseVol = subject.volumes == 0 || volStatus < subject.volumes

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ContentMargin),
    ) {
        ZenSectionHeader(title = stringResource(Res.string.subject_book_progress))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentMargin),
            verticalArrangement = Arrangement.spacedBy(ContentMargin),
        ) {
            SubjectQuickTrackingBar(
                modifier = Modifier.fillMaxWidth(),
                status = epStatus,
                total = subject.eps,
                slideOptions = epSlideOptions,
                canIncrease = canIncreaseEp,
                prefixLabel = stringResource(Res.string.subject_book_progress_unit_ep),
                increaseContentDescription = stringResource(Res.string.tracking_increase_ep_cd),
                onClickIncrease = {
                    if (canIncreaseEp) {
                        onActionEvent(
                            SubjectDetailEvent.Action.OnUpdateSubjectProgress(
                                CollectionSubjectProgressParam(epStatus = epStatus + 1),
                            )
                        )
                    }
                },
                onSelectOption = { option ->
                    onActionEvent(
                        SubjectDetailEvent.Action.OnUpdateSubjectProgress(
                            CollectionSubjectProgressParam(
                                epStatus = clampBookProgress(target = option.value, total = subject.eps),
                            ),
                        )
                    )
                },
                onInputChangeConfirm = { target ->
                    onActionEvent(
                        SubjectDetailEvent.Action.OnUpdateSubjectProgress(
                            CollectionSubjectProgressParam(
                                epStatus = clampBookProgress(target = target, total = subject.eps),
                            ),
                        )
                    )
                },
            )

            SubjectQuickTrackingBar(
                modifier = Modifier.fillMaxWidth(),
                status = volStatus,
                total = subject.volumes,
                slideOptions = volSlideOptions,
                canIncrease = canIncreaseVol,
                prefixLabel = stringResource(Res.string.subject_book_progress_unit_vol),
                increaseContentDescription = stringResource(Res.string.tracking_increase_vol_cd),
                onClickIncrease = {
                    if (canIncreaseVol) {
                        onActionEvent(
                            SubjectDetailEvent.Action.OnUpdateSubjectProgress(
                                CollectionSubjectProgressParam(volStatus = volStatus + 1),
                            )
                        )
                    }
                },
                onSelectOption = { option ->
                    onActionEvent(
                        SubjectDetailEvent.Action.OnUpdateSubjectProgress(
                            CollectionSubjectProgressParam(
                                volStatus = clampBookProgress(target = option.value, total = subject.volumes),
                            ),
                        )
                    )
                },
                onInputChangeConfirm = { target ->
                    onActionEvent(
                        SubjectDetailEvent.Action.OnUpdateSubjectProgress(
                            CollectionSubjectProgressParam(
                                volStatus = clampBookProgress(target = target, total = subject.volumes),
                            ),
                        )
                    )
                },
            )

            Text(
                text = stringResource(Res.string.subject_book_progress_hint),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SubjectDetailEpisode(
    episodes: ImmutableList<ComposeEpisode>,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
    onActionEvent: (SubjectDetailEvent.Action) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ContentMargin),
    ) {
        ZenSectionHeader(title = stringResource(Res.string.global_episode))
        EpisodePager(
            modifier = Modifier.fillMaxWidth(),
            episodes = episodes,
            onEpisodeChange = { eps, type ->
                onActionEvent(SubjectDetailEvent.Action.OnUpdateEpisodeCollection(eps, type))
            },
            onClickEpisode = { episode ->
                subjectDetailEpisodeDestination(episode)?.let { destination ->
                    onUiEvent(SubjectDetailEvent.UI.OnNavScreen(destination))
                }
            },
        )
    }
}

@Composable
private fun SubjectDetailSummary(
    summary: String,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ContentMargin),
    ) {
        ZenSectionHeader(
            title = stringResource(Res.string.global_summary),
            actionText = stringResource(Res.string.subject_action_more),
            onActionClick = { onUiEvent(SubjectDetailEvent.UI.OnNavScreen(Screen.PreviewText(summary))) },
        )
        MaxHeightFadeBox(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onUiEvent(SubjectDetailEvent.UI.OnNavScreen(Screen.PreviewText(summary))) },
            maxHeight = 240.dp,
        ) {
            BgmLinkedText(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ContentMargin),
                text = summary.ifBlank { stringResource(Res.string.global_no_summary) },
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    lineHeight = 23.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                ),
            )
        }
    }
}

/**
 * 根据条目分类与标签名称构建条目浏览页路由；未知或非法分类回退为动画。
 *
 * @param subjectType 条目分类，取值见 [SubjectType]。
 * @param tagName 被点击的标签名称。
 * @return 目标 [Screen.SubjectBrowser] 路由。
 */
internal fun subjectDetailTagDestination(
    @SubjectType subjectType: Int,
    tagName: String,
): Screen.SubjectBrowser {
    val resolvedType = when (subjectType) {
        SubjectType.BOOK,
        SubjectType.ANIME,
        SubjectType.MUSIC,
        SubjectType.GAME,
        SubjectType.REAL,
        -> subjectType

        else -> SubjectType.ANIME
    }
    return Screen.SubjectBrowser(
        body = SubjectBrowserBody(
            subjectType = resolvedType,
            sort = SubjectSortBrowserType.TRENDS,
            tags = persistentListOf(tagName),
        ),
    )
}

/**
 * 解析条目详情标签区展开/收起尺寸变化的动画规格；减弱动态效果下返回 [snap]。
 *
 * @param reducedMotion 当前系统是否启用减弱动态效果。
 * @param motionScheme 当前主题提供的 Material 3 动态方案。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal fun resolveSubjectDetailTagContentSizeSpec(
    reducedMotion: Boolean,
    motionScheme: MotionScheme,
): FiniteAnimationSpec<IntSize> {
    return if (reducedMotion) {
        snap()
    } else {
        motionScheme.defaultSpatialSpec()
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SubjectDetailTag(
    subject: ComposeSubject,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
) {
    val contentSizeSpec = resolveSubjectDetailTagContentSizeSpec(
        reducedMotion = LocalReducedMotion.current,
        motionScheme = MaterialTheme.motionScheme,
    )
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ContentMargin),
    ) {
        ZenSectionHeader(title = stringResource(Res.string.global_tag))
        SubjectTagColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentMargin)
                .animateContentSize(animationSpec = contentSizeSpec),
            subject = subject,
            initialMaxTags = 9,
            onClick = {
                onUiEvent(
                    SubjectDetailEvent.UI.OnNavScreen(
                        subjectDetailTagDestination(subject.type, it.name)
                    )
                )
            }
        )
    }
}
@Composable
private fun SubjectDetailPreview(
    photos: ImmutableList<ComposeDoubanPhoto.Photo>,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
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
                items = photos,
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
                                        photos.map { it.displayLargeImage.url.orEmpty() }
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
    paradeUrl: String,
    litePoints: ImmutableList<ComposeParade.LitePoint>,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ContentMargin),
    ) {
        ZenSectionHeader(
            title = stringResource(Res.string.global_parade),
            actionText = stringResource(Res.string.subject_action_more),
            onActionClick = {
                onUiEvent(SubjectDetailEvent.UI.OnNavScreen(Screen.Web(paradeUrl)))
            },
        )

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp),
            contentPadding = PaddingValues(horizontal = ContentMargin),
            horizontalArrangement = Arrangement.spacedBy(ContentMargin)
        ) {
            itemsIndexed(
                items = litePoints,
                key = { index, item -> "${item.id}_${item.ep}_$index" },
                contentType = { _, _ -> "Parade" },
            ) { _, item ->
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(16 / 9f)
                        .clip(MaterialTheme.shapes.small)
                        .clickable { onUiEvent(SubjectDetailEvent.UI.OnNavScreen(Screen.Web(paradeUrl))) }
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
    shortInfo: String,
    info: String,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ContentMargin),
    ) {
        ZenSectionHeader(
            title = stringResource(Res.string.global_detail),
            actionText = stringResource(Res.string.subject_action_more),
            onActionClick = { onUiEvent(SubjectDetailEvent.UI.OnNavScreen(Screen.PreviewText(info))) },
        )
        MaxHeightFadeBox(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onUiEvent(SubjectDetailEvent.UI.OnNavScreen(Screen.PreviewText(info))) },
            maxHeight = 260.dp,
        ) {
            BgmLinkedText(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ContentMargin),
                text = shortInfo,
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
    rating: ComposeRating,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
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
        val standardDeviation = rating.rememberDisplayStandardDeviation()
        val rateCountMap = rating.rememberDisplayRateCountMap()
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
            rating = rateCountMap,
        )
    }
}
@Composable
private fun SubjectDetailCharacter(
    id: Long,
    characters: ImmutableList<ComposeMonoDisplay>,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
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
            val items = remember(column, characters) {
                characters.take(column * row)
            }

            items.fastForEach {
                val originTag = "subj_char_$id"
                MonoCardItem(
                    modifier = Modifier.fillMaxWidth(),
                    avatarModifier = Modifier.sharedCoverElement(
                        key = SharedTransitionKeys.monoAvatar(it.id, it.type.toString(), originTag),
                        enabled = it.id > 0L,
                    ),
                    item = it,
                    onClick = { monoId, type ->
                        SharedTransitionOrigins.selectMono(monoId, type.toString(), originTag)
                        onUiEvent(SubjectDetailEvent.UI.OnNavScreen(Screen.MonoDetail(monoId, type)))
                    }
                )
            }
        }
    }
}
@Composable
private fun SubjectDetailRelated(
    id: Long,
    related: ImmutableList<ComposeSubjectRelation>,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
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
            items(related, key = { it.subject.id }, contentType = { "Subject" }) {
                val originTag = "subj_rel_$id"
                SubjectCardItem(
                    modifier = Modifier.width(LayoutGridWidth),
                    coverModifier = Modifier.sharedCoverElement(
                        key = SharedTransitionKeys.subjectCover(it.subject.id, originTag),
                        enabled = it.subject.id > 0L && it.subject.id != id,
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

/**
 * 条目详情概览页的相似推荐横向列表区块，点击卡片跳转对应条目详情，点击更多切换至推荐标签页。
 *
 * @param id 当前条目 ID，用于隔离共享元素来源标识。
 * @param recommendations 推荐条目列表。
 * @param onUiEvent 页面导航与切换标签页等 UI 事件回调。
 */
@Composable
private fun SubjectDetailRecommendation(
    id: Long,
    recommendations: ImmutableList<ComposeSubjectRecommendation>,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ContentMargin),
    ) {
        ZenSectionHeader(
            title = stringResource(Res.string.global_recommendation_subject),
            actionText = stringResource(Res.string.subject_action_more),
            onActionClick = {
                onUiEvent(SubjectDetailEvent.UI.OnSelectedPageType(SubjectDetailTab.RECOMMENDATION))
            },
        )
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = ContentMargin),
            horizontalArrangement = Arrangement.spacedBy(ContentMargin),
        ) {
            items(recommendations, key = { it.subject.id }, contentType = { "Subject" }) {
                val originTag = "subj_rec_$id"
                val countLabel = if (it.count > 0) {
                    stringResource(Res.string.subject_recommendation_count, it.count)
                } else {
                    ""
                }
                val display = remember(it.subject, countLabel) {
                    ComposeSubjectRelation(
                        subject = it.subject,
                        order = it.count,
                        relation = if (countLabel.isNotEmpty()) {
                            ComposeRelation(cn = countLabel)
                        } else {
                            ComposeRelation.Empty
                        },
                    )
                }
                SubjectCardItem(
                    modifier = Modifier.width(LayoutGridWidth),
                    coverModifier = Modifier.sharedCoverElement(
                        key = SharedTransitionKeys.subjectCover(it.subject.id, originTag),
                        enabled = it.subject.id > 0L && it.subject.id != id,
                    ),
                    display = display,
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
    id: Long,
    indexList: ImmutableList<ComposeIndex>,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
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
                indexList,
                key = { it.id },
                contentType = { "Index" }
            ) {
                val originTag = "subj_idx_$id"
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
            overview = SubjectDetailState(
                id = 1,
                subject = ComposeSubject(
                    id = 1,
                    name = "Subject Name",
                    nameCn = "条目名称",
                    summary = "这是一段条目简介。这是一段条目简介。这是一段条目简介。这是一段条目简介。这是一段条目简介。",
                    type = SubjectType.ANIME,
                    rating = ComposeRating(score = 8.5, total = 1000)
                )
            ).toOverviewSlice(),
            onUiEvent = {},
            onActionEvent = {}
        )
    }
}
