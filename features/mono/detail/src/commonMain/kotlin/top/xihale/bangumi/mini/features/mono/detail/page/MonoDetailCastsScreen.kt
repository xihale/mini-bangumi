package top.xihale.bangumi.mini.features.mono.detail.page

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.compose.collectAsLazyPagingItems
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.empty_casts_subtitle
import top.xihale.bangumi.mini.core_resource.resources.empty_casts_title
import top.xihale.bangumi.mini.core_resource.resources.ic_person
import top.xihale.bangumi.mini.features.mono.detail.business.MonoDetailEvent
import top.xihale.bangumi.mini.features.mono.detail.business.MonoDetailState
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.model.request.list.mono.ListPersonCastParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoInfo
import top.xihale.bangumi.mini.shared.data.repository.MonoRepository
import top.xihale.bangumi.mini.shared.data.repository.datasource.bindMonoInfoPersonalState
import top.xihale.bangumi.mini.shared.ui.component.image.InfoImage
import top.xihale.bangumi.mini.shared.ui.view.subject.LocalSubjectQuickCollect
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenEditorialCard
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenStatusPill
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonBox
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonLine
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLazyColumn
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptySpec
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionKeys
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionOrigins
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedContainerBounds
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedCoverElement
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.kts.HideInPreview
import top.xihale.bangumi.mini.shared.ui.kts.monoCastTypeLabelRes
import top.xihale.bangumi.mini.shared.ui.theme.ContentCoverWidth
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun koinMonoDetailCastsViewModel(param: ListPersonCastParam): MonoDetailCastsViewModel {
    return koinViewModel(
        key = param.toString(),
        parameters = { parametersOf(param) }
    )
}

class MonoDetailCastsViewModel(
    param: ListPersonCastParam,
    monoRepository: MonoRepository,
    personalStateStore: PersonalStateStore,
) : ViewModel() {
    private val castPager = monoRepository.fetchPersonCastPager(param)
    val casts = castPager.cachedIn(viewModelScope)

    init {
        castPager.bindMonoInfoPersonalState(viewModelScope, personalStateStore)
    }
}

/**
 * 人物/角色出演列表页，采用无边框 tonal 卡片展示双向关联。
 *
 * @param state 人物/角色详情页面状态。
 * @param onUiEvent 页面导航等 UI 事件回调。
 * @param onActionEvent 业务动作回调。
 */
@Composable
fun MonoDetailCastsScreen(
    state: MonoDetailState,
    onUiEvent: (MonoDetailEvent.UI) -> Unit,
    onActionEvent: (MonoDetailEvent.Action) -> Unit,
) = HideInPreview {
    if (state.type == MonoType.CHARACTER) {
        // 角色类型：数据已在 MonoDetailViewModel 中加载到 state.casts
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = rememberScrollUpLazyListState(),
            contentPadding = PaddingValues(
                top = ContentMarginHalf,
                bottom = zenContentBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            items(
                items = state.casts,
                key = { it.subject.id },
                contentType = { "CharacterCast" }
            ) { item ->
                MonoCastItem(item, state, onUiEvent)
            }
        }
    } else {
        // 人物类型：使用分页加载
        val viewModel = koinMonoDetailCastsViewModel(param = remember(state.id) {
            ListPersonCastParam(
                personId = state.id,
            )
        })

        StateLazyColumn(
            state = rememberScrollUpLazyListState(),
            modifier = Modifier.fillMaxSize(),
            pagingItems = viewModel.casts.collectAsLazyPagingItems(),
            contentPadding = PaddingValues(
                top = ContentMarginHalf,
                bottom = zenContentBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            key = { item, index -> "${item.mono.id}_${item.subject.id}_$index" },
            contentType = { "PersonCast" },
            emptySpec = ZenEmptySpec(
                icon = Res.drawable.ic_person,
                titleRes = Res.string.empty_casts_title,
                subtitleRes = Res.string.empty_casts_subtitle,
                primaryAction = null,
            ),
            loadLayout = { MonoCastSkeletonList() },
        ) { item, _ ->
            MonoCastItem(item, state, onUiEvent)
        }
    }
}


@Composable
fun MonoCastItem(
    item: ComposeMonoInfo,
    state: MonoDetailState,
    onUiEvent: (MonoDetailEvent.UI) -> Unit,
) {
    ZenEditorialCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ContentMargin),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        if (state.type == MonoType.CHARACTER) {
            MonoCharacterCastItem(item, onUiEvent)
        } else {
            MonoPersonCastItem(item, onUiEvent)
        }
    }
}

@Composable
private fun MonoCharacterCastItem(
    item: ComposeMonoInfo,
    onUiEvent: (MonoDetailEvent.UI) -> Unit,
) {
    val quickCollect = LocalSubjectQuickCollect.current
    val subjectOriginTag = "cast_char_sub_${item.subject.id}_${item.hashCode()}"
    Row(
        modifier = Modifier
            .sharedContainerBounds(
                key = SharedTransitionKeys.subjectCard(item.subject.id, subjectOriginTag),
                shape = MaterialTheme.shapes.small,
                enabled = item.subject.id > 0L,
            )
            .combinedClickable(
                onClick = {
                    SharedTransitionOrigins.selectSubject(item.subject.id, subjectOriginTag)
                    onUiEvent(MonoDetailEvent.UI.OnNavScreen(Screen.SubjectDetail(item.subject.id)))
                },
                onLongClick = { quickCollect(item.subject) },
            )
            .fillMaxWidth()
            .padding(ContentMargin),
        horizontalArrangement = Arrangement.spacedBy(ContentMargin)
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(ContentMargin)
        ) {
            // 角色出演
            InfoImage(
                modifier = Modifier
                    .width(ContentCoverWidth)
                    .sharedCoverElement(
                        key = SharedTransitionKeys.subjectCover(item.subject.id, subjectOriginTag),
                        enabled = item.subject.id > 0L,
                    ),
                model = item.subject.images.displayMediumImage,
                text = stringResource(SubjectType.string(item.subject.type)),
                textStyle = MaterialTheme.typography.bodySmall,
            )

            Column(Modifier.weight(1f), Arrangement.spacedBy(ContentMarginHalf)) {
                Text(
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    text = item.subject.displayName,
                    style = MaterialTheme.typography.bodyLarge,
                )
                ZenStatusPill(
                    text = stringResource(monoCastTypeLabelRes(item.type)),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }

        if (item.characterCasts.isNotEmpty()) Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(ContentMargin)
        ) {
            // 角色出演对应的CV
            item.characterCasts.forEach { cast ->
                Row(horizontalArrangement = Arrangement.spacedBy(ContentMargin)) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            modifier = Modifier,
                            text = cast.person.displayName,
                            textAlign = TextAlign.End,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "CV",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    val cvOriginTag = "cast_cv_${item.subject.id}_${cast.person.id}"
                    InfoImage(
                        modifier = Modifier
                            .width(ContentCoverWidth)
                            .sharedContainerBounds(
                                key = SharedTransitionKeys.monoCard(cast.person.id, MonoType.PERSON.toString(), cvOriginTag),
                                shape = MaterialTheme.shapes.small,
                                enabled = cast.person.id > 0L,
                            )
                            .sharedCoverElement(
                                key = SharedTransitionKeys.monoAvatar(cast.person.id, MonoType.PERSON.toString(), cvOriginTag),
                                enabled = cast.person.id > 0L,
                            ),
                        model = cast.person.images.displayMediumImage,
                        onClick = {
                            SharedTransitionOrigins.selectMono(cast.person.id, MonoType.PERSON.toString(), cvOriginTag)
                            onUiEvent(MonoDetailEvent.UI.OnNavScreen(Screen.MonoDetail(cast.person.id, MonoType.PERSON)))
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MonoPersonCastItem(
    item: ComposeMonoInfo,
    onUiEvent: (MonoDetailEvent.UI) -> Unit,
) {
    val charOriginTag = "cast_per_char_${item.mono.id}"
    Row(
        modifier = Modifier
            .sharedContainerBounds(
                key = SharedTransitionKeys.monoCard(item.mono.id, MonoType.CHARACTER.toString(), charOriginTag),
                shape = MaterialTheme.shapes.small,
                enabled = item.mono.id > 0L,
            )
            .clickable {
                SharedTransitionOrigins.selectMono(item.mono.id, MonoType.CHARACTER.toString(), charOriginTag)
                onUiEvent(MonoDetailEvent.UI.OnNavScreen(Screen.MonoDetail(item.mono.id, MonoType.CHARACTER)))
            }
            .fillMaxWidth()
            .padding(ContentMargin),
        horizontalArrangement = Arrangement.spacedBy(ContentMargin)
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(ContentMargin)
        ) {
            // 人物出演
            InfoImage(
                modifier = Modifier
                    .width(ContentCoverWidth)
                    .sharedCoverElement(
                        key = SharedTransitionKeys.monoAvatar(item.mono.id, MonoType.CHARACTER.toString(), charOriginTag),
                        enabled = item.mono.id > 0L,
                    ),
                model = item.mono.images.displayMediumImage,
                text = item.mono.name,
                textStyle = MaterialTheme.typography.bodySmall,
                onClick = {
                    SharedTransitionOrigins.selectMono(item.mono.id, MonoType.CHARACTER.toString(), charOriginTag)
                    onUiEvent(MonoDetailEvent.UI.OnNavScreen(Screen.MonoDetail(item.mono.id, MonoType.CHARACTER)))
                }
            )

            Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
                Text(
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    text = item.mono.displayName,
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    text = item.mono.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(ContentMargin)
        ) {
            // 人物出演对应的条目
            item.relations.forEach {
                Row(horizontalArrangement = Arrangement.spacedBy(ContentMargin)) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            modifier = Modifier,
                            text = it.subject.displayName,
                            textAlign = TextAlign.End,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        ZenStatusPill(
                            text = stringResource(monoCastTypeLabelRes(it.type)),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    val relOriginTag = "cast_per_sub_${item.mono.id}_${it.subject.id}"
                    InfoImage(
                        modifier = Modifier
                            .width(ContentCoverWidth)
                            .sharedContainerBounds(
                                key = SharedTransitionKeys.subjectCard(it.subject.id, relOriginTag),
                                shape = MaterialTheme.shapes.small,
                                enabled = it.subject.id > 0L,
                            )
                            .sharedCoverElement(
                                key = SharedTransitionKeys.subjectCover(it.subject.id, relOriginTag),
                                enabled = it.subject.id > 0L,
                            ),
                        model = it.subject.images.displayMediumImage,
                        onClick = {
                            SharedTransitionOrigins.selectSubject(it.subject.id, relOriginTag)
                            onUiEvent(MonoDetailEvent.UI.OnNavScreen(Screen.SubjectDetail(it.subject.id)))
                        }
                    )
                }
            }
        }
    }
}

/**
 * 人物出演双列列表的静态骨架占位，匹配左侧角色与右侧作品条目结构。
 *
 * @param count 渲染的骨架行数量
 */
@Composable
private fun MonoCastSkeletonList(count: Int = 6) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        repeat(count) {
            ZenEditorialCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(ContentMargin),
                    horizontalArrangement = Arrangement.spacedBy(ContentMargin),
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(ContentMargin),
                    ) {
                        SkeletonBox(
                            modifier = Modifier
                                .width(ContentCoverWidth)
                                .aspectRatio(32 / 45f),
                            shape = MaterialTheme.shapes.small,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                        ) {
                            SkeletonLine(height = 16.dp, fraction = 0.90f)
                            SkeletonLine(height = 12.dp, fraction = 0.60f)
                        }
                    }
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(ContentMargin),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                            horizontalAlignment = Alignment.End,
                        ) {
                            SkeletonLine(height = 14.dp, fraction = 0.85f)
                            SkeletonLine(height = 18.dp, fraction = 0.45f)
                        }
                        SkeletonBox(
                            modifier = Modifier
                                .width(ContentCoverWidth)
                                .aspectRatio(32 / 45f),
                            shape = MaterialTheme.shapes.small,
                        )
                    }
                }
            }
        }
    }
}
