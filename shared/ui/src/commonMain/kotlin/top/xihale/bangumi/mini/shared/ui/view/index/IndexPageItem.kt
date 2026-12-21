package top.xihale.bangumi.mini.shared.ui.view.index

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_index
import top.xihale.bangumi.mini.core_resource.resources.ic_action_topic
import top.xihale.bangumi.mini.core_resource.resources.ic_person
import top.xihale.bangumi.mini.core_resource.resources.index_detail_private_badge
import top.xihale.bangumi.mini.core_resource.resources.index_page_item_collects
import top.xihale.bangumi.mini.core_resource.resources.index_page_item_replies
import top.xihale.bangumi.mini.core_resource.resources.index_page_item_total
import top.xihale.bangumi.mini.core_resource.resources.index_page_item_updated
import top.xihale.bangumi.mini.shared.core.utils.formatAgo
import top.xihale.bangumi.mini.shared.data.model.response.bgm.index.ComposeIndex
import top.xihale.bangumi.mini.shared.ui.component.image.StateImage
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenEditorialCard
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenStatusPill

/**
 * 紧凑型目录卡片，用于多个目录并排展示的场景。
 *
 * @param item 目录数据模型。
 * @param modifier 外部修饰符。
 * @param onClick 点击跳转目录详情回调。
 */
@Composable
fun IndexCardItem(
    item: ComposeIndex,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    ZenEditorialCard(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(ContentMargin),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf)
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf)
            ) {
                IndexCreatorAvatar(
                    model = item.creator.avatar.displayMediumImage,
                )
                Text(
                    text = item.creator.nickname,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * 目录列表卡片，展示创建者信息、标题、简介与统计胶囊。
 *
 * 采用无边框色阶卡片设计，避免把创建者头像误用为封面图。
 *
 * @param item 目录数据模型。
 * @param modifier 外部修饰符。
 * @param onClick 点击跳转目录详情页回调。
 */
@Composable
@OptIn(ExperimentalLayoutApi::class)
fun IndexPageItem(
    item: ComposeIndex,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    ZenEditorialCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(ContentMargin),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            IndexPageItemCreator(item)

            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (item.desc.isNotBlank()) {
                Text(
                    text = item.desc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    lineHeight = 22.sp,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            FlowRow(
                modifier = Modifier.padding(top = ContentMarginHalf / 2),
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            ) {
                ZenStatusPill(
                    text = stringResource(Res.string.index_page_item_total, item.total),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (item.collects > 0) {
                    ZenStatusPill(
                        text = stringResource(Res.string.index_page_item_collects, item.collects),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (item.replies > 0) {
                    ZenStatusPill(
                        text = stringResource(Res.string.index_page_item_replies, item.replies),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (item.private) {
                    ZenStatusPill(
                        text = stringResource(Res.string.index_detail_private_badge),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
    }
}

/**
 * 展示目录创建者与最近更新时间的头部行。
 *
 * @param item 目录数据模型。
 */
@Composable
private fun IndexPageItemCreator(item: ComposeIndex) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        IndexCreatorAvatar(model = item.creator.avatar.displaySmallImage)
        Column(modifier = Modifier.weight(1f)) {
            val creatorName = item.creator.nickname.ifBlank { item.creator.username }
            if (creatorName.isNotBlank()) {
                Text(
                    text = creatorName,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (item.updatedAt > 0L) {
                val updatedAgo = remember(item.updatedAt) { item.updatedAt.formatAgo() }
                Text(
                    text = stringResource(Res.string.index_page_item_updated, updatedAgo),
                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * 目录创建者小头像，加载失败或为空时展示统一色调占位图标。
 *
 * @param model 头像图片地址。
 */
@Composable
private fun IndexCreatorAvatar(model: String) {
    Box(
        modifier = Modifier
            .size(ContentMargin + ContentMarginHalf)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            modifier = Modifier.size(ContentMargin - ContentMarginHalf / 2),
            imageVector = vectorResource(Res.drawable.ic_person),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
        )
        if (model.isNotBlank()) {
            StateImage(
                modifier = Modifier.fillMaxSize(),
                model = model,
                shape = CircleShape,
                containerColor = Color.Transparent,
            )
        }
    }
}

/**
 * 弹窗中的目录选择项。
 *
 * @param item 目录数据模型。
 * @param modifier 外部修饰符。
 * @param onClick 点击选中回调。
 */
@Composable
fun IndexDialogItem(
    item: ComposeIndex,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    ListItem(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = {
            Icon(
                imageVector = vectorResource(Res.drawable.ic_action_topic),
                contentDescription = stringResource(Res.string.global_index),
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        headlineContent = {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        supportingContent = if (item.desc.isBlank()) null else {
            {
                Text(
                    text = item.desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    )
}
