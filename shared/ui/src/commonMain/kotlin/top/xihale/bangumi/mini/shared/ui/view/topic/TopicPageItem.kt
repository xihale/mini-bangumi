package top.xihale.bangumi.mini.shared.ui.view.topic

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.ic_action_more_horiz
import top.xihale.bangumi.mini.shared.core.types.ButtonType
import top.xihale.bangumi.mini.shared.core.types.RakuenFlagType
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.core.utils.clickWithoutRipped
import top.xihale.bangumi.mini.shared.core.utils.formatAgo
import top.xihale.bangumi.mini.shared.core.utils.withSpanStyle
import top.xihale.bangumi.mini.shared.data.model.request.list.topic.LocalListTopicParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoDisplay
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.topic.ComposeTopicDetail
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.ui.component.action.LocalActionHandler
import top.xihale.bangumi.mini.shared.ui.component.chip.DropMenuActionButton
import top.xihale.bangumi.mini.shared.ui.component.image.StateImage
import top.xihale.bangumi.mini.shared.ui.component.tab.rememberButtonTypeMenu
import top.xihale.bangumi.mini.shared.ui.component.text.HighlightedText
import top.xihale.bangumi.mini.shared.ui.component.text.StarColor
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

@Composable
fun TopicPageItem(
    modifier: Modifier,
    item: ComposeTopicDetail = ComposeTopicDetail.Empty,
    showMenu: Boolean = true,
    onClick: (ComposeTopicDetail) -> Unit = {},
    onClickUser: (ComposeUser) -> Unit = {},
    onClickSubject: (ComposeSubject) -> Unit = {},
    onClickMono: (ComposeMonoDisplay) -> Unit = {},
    onReport: () -> Unit = {},
) {
    ListItem(
        modifier = modifier.clickable { onClick(item) },
        leadingContent = {
            TopicPageItemAvatar(
                item = item,
                onClickUser = onClickUser,
                onClickMono = onClickMono,
                onClickSubject = onClickSubject
            )
        },
        overlineContent = {
            TopicPageItemOverline(
                item = item,
                onClickUser = onClickUser,
                onClickMono = onClickMono,
                onClickSubject = onClickSubject
            )
        },
        headlineContent = {
            TopicPageItemHeadline(item = item)
        },
        supportingContent = {
            val updatedAgo = remember(item.updatedAt) { item.updatedAt.formatAgo() }
            Text(
                text = updatedAgo,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        },
        trailingContent = if (!showMenu) null else {
            {
                TopicPageItemTrailing(
                    item = item,
                    onReport = onReport
                )
            }
        }
    )
}

@Composable
fun TopicPageItemHeadline(item: ComposeTopicDetail) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = ContentMarginHalf),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf)
    ) {
        val title = when (item.topicType) {
            TopicType.TYPE_GROUP,
            TopicType.TYPE_EP,
            TopicType.TYPE_SUBJECT,
            TopicType.TYPE_BLOG,
                -> item.title

            TopicType.TYPE_PERSON,
            TopicType.TYPE_CRT,
                -> item.mono.info.mono.displayName

            else -> ""
        }

        val param = LocalListTopicParam.current
        val keyword = param.search.keyword

        val replyFontSize = MaterialTheme.typography.bodyMedium.fontSize
        val headlineText = remember(title, item.replyCount, replyFontSize) {
            buildAnnotatedString {
                append(title)
                if (item.replyCount > 0) {
                    withSpanStyle(
                        color = StarColor,
                        fontWeight = FontWeight.Normal,
                        fontSize = replyFontSize
                    ) {
                        append(" (+${item.replyCount})")
                    }
                }
            }
        }
        HighlightedText(
            modifier = Modifier.fillMaxWidth(),
            text = headlineText,
            highlights = remember(keyword) { persistentListOf(keyword) },
            highlightColor = Color.Green.copy(green = 0.8f)
        )

        // 搜索的条目会填充
        if (item.summary.isNotBlank() && param.ui.showSummary) {
            OutlinedCard(Modifier.fillMaxWidth()) {
                HighlightedText(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    text = item.summary,
                    highlights = remember(keyword) { persistentListOf(keyword) },
                    highlightColor = Color.Green.copy(green = 0.8f),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 20.sp
                )
            }
        }
    }
}

@Composable
private fun TopicPageItemTrailing(
    item: ComposeTopicDetail,
    onReport: () -> Unit,
) {
    when (item.topicType) {
        TopicType.TYPE_SUBJECT,
        TopicType.TYPE_GROUP,
        TopicType.TYPE_BLOG -> {
            DropMenuActionButton(
                modifier = Modifier.size(20.dp),
                imageVector = vectorResource(Res.drawable.ic_action_more_horiz),
                imageTint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                options = rememberButtonTypeMenu(key = ButtonType.Report) { add(ButtonType.Report) },
                onOptionClick = {
                    when (it.type) {
                        ButtonType.Report -> onReport()
                        else -> Unit
                    }
                }
            )
        }

        TopicType.TYPE_EP,
        TopicType.TYPE_PERSON,
        TopicType.TYPE_CRT -> {
            val actionHandler = LocalActionHandler.current

            DropMenuActionButton(
                modifier = Modifier.size(20.dp),
                imageVector = vectorResource(Res.drawable.ic_action_more_horiz),
                imageTint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                options = rememberButtonTypeMenu(key = ButtonType.Share) { add(ButtonType.Share) },
                onOptionClick = {
                    actionHandler.shareContent(item.shareUrl)
                }
            )
        }

        else -> Unit
    }
}

@Composable
private fun TopicPageItemOverline(
    item: ComposeTopicDetail,
    onClickUser: (ComposeUser) -> Unit,
    onClickMono: (ComposeMonoDisplay) -> Unit,
    onClickSubject: (ComposeSubject) -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        when (item.topicType) {
            // 展示用户名称
            TopicType.TYPE_GROUP -> {
                Text(
                    modifier = Modifier.clickWithoutRipped { onClickUser(item.creator) },
                    text = item.creator.nickname,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                )
            }
            // 展示条目名称
            TopicType.TYPE_BLOG,
            TopicType.TYPE_SUBJECT,
            TopicType.TYPE_EP,
                -> {
                Text(
                    modifier = Modifier.clickWithoutRipped {
                        if (item.subject != ComposeSubject.Empty) {
                            onClickSubject(item.subject)
                        } else if (item.creator != ComposeUser.Empty) {
                            onClickUser(item.creator)
                        }
                    },
                    text = item.subject.displayName.ifBlank { item.creator.nickname },
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                )
            }
            // 展示人物名称
            TopicType.TYPE_PERSON,
            TopicType.TYPE_CRT,
                -> {
                Text(
                    modifier = Modifier.clickWithoutRipped { onClickMono(item.mono) },
                    text = item.mono.mono.displayName,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                )
            }
        }

        Text(
            text = stringResource(TopicType.string(item.topicType)),
            modifier = Modifier
                .background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.extraSmall)
                .padding(vertical = 2.dp, horizontal = 4.dp),
            style = MaterialTheme.typography.bodySmall.copy(
                color = MaterialTheme.colorScheme.onPrimary
            )
        )

        TopicPageFlag(item)
    }
}

@Composable
private fun TopicPageFlag(item: ComposeTopicDetail) {
    item.flags.forEach {
        when (it) {
            RakuenFlagType.TYPE_HOT -> Text(
                text = "🔥火热",
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.error, MaterialTheme.shapes.extraSmall)
                    .padding(vertical = 2.dp, horizontal = 4.dp),
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onError
                )
            )

            RakuenFlagType.TYPE_OLD -> Text(
                text = "旧贴",
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.onSurface, MaterialTheme.shapes.extraSmall)
                    .padding(vertical = 2.dp, horizontal = 4.dp),
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.surface
                )
            )

            RakuenFlagType.TYPE_OLDEST -> Text(
                text = "坟贴",
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.onSurface, MaterialTheme.shapes.extraSmall)
                    .padding(vertical = 2.dp, horizontal = 4.dp),
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.surface
                )
            )

            RakuenFlagType.TYPE_NEW -> Text(
                text = "新帖",
                modifier = Modifier
                    .background(Color.Green.copy(green = 0.8f), MaterialTheme.shapes.extraSmall)
                    .padding(vertical = 2.dp, horizontal = 4.dp),
                style = MaterialTheme.typography.bodySmall.copy(
                    color = Color.White
                )
            )
        }
    }
}

@Composable
private fun TopicPageItemAvatar(
    item: ComposeTopicDetail,
    onClickUser: (ComposeUser) -> Unit,
    onClickMono: (ComposeMonoDisplay) -> Unit,
    onClickSubject: (ComposeSubject) -> Unit,
) {
    when (item.topicType) {
        TopicType.TYPE_SUBJECT -> {
            StateImage(
                modifier = Modifier
                    .size(44.dp)
                    .clickWithoutRipped {
                        if (item.subject != ComposeSubject.Empty) onClickSubject(item.subject)
                        else if (item.creator != ComposeUser.Empty) onClickUser(item.creator)
                    },
                shape = MaterialTheme.shapes.small,
                model = item.creator.avatar.displayMediumImage
            )
        }

        TopicType.TYPE_GROUP -> {
            StateImage(
                modifier = Modifier
                    .size(44.dp)
                    .clickWithoutRipped { onClickUser(item.creator) },
                shape = MaterialTheme.shapes.small,
                model = item.creator.avatar.displayMediumImage
            )
        }

        TopicType.TYPE_BLOG -> {
            StateImage(
                modifier = Modifier
                    .size(44.dp)
                    .clickWithoutRipped { onClickUser(item.creator) },
                shape = MaterialTheme.shapes.small,
                model = item.creator.avatar.displayMediumImage
            )
        }

        TopicType.TYPE_EP -> {
            StateImage(
                modifier = Modifier
                    .width(44.dp)
                    .aspectRatio(3 / 4f)
                    .clickWithoutRipped { onClickSubject(item.subject) },
                shape = MaterialTheme.shapes.small,
                model = item.subject.images.displayMediumImage
            )
        }

        TopicType.TYPE_PERSON,
        TopicType.TYPE_CRT,
            -> {
            StateImage(
                modifier = Modifier
                    .width(44.dp)
                    .aspectRatio(3 / 4f)
                    .clickWithoutRipped { onClickMono(item.mono) },
                shape = MaterialTheme.shapes.small,
                model = item.mono.mono.images.displayMediumImage,
                alignment = Alignment.TopCenter
            )
        }

        TopicType.TYPE_INDEX -> {
            Spacer(modifier = Modifier.size(44.dp))
        }

        else -> {
            Spacer(modifier = Modifier.size(44.dp))
        }
    }
}
