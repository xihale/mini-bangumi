package top.xihale.bangumi.mini.shared.ui.view.subject

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_timeline
import top.xihale.bangumi.mini.core_resource.resources.ic_action_calendar_month
import top.xihale.bangumi.mini.core_resource.resources.ic_person
import top.xihale.bangumi.mini.core_resource.resources.reply_comment
import top.xihale.bangumi.mini.shared.core.utils.clickWithoutRipped
import top.xihale.bangumi.mini.shared.core.utils.formatDate
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeBlogDisplay
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeBlogEntry
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeImages
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.libnative.System
import top.xihale.bangumi.mini.shared.ui.component.image.StateImage
import top.xihale.bangumi.mini.shared.ui.theme.ContentCoverWidth
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenUnobstructedCover

/**
 * 条目关联日志列表项组件。
 *
 * @param item 日志展示数据。
 * @param modifier 外部修饰符。
 * @param onClickUser 点击作者头像或昵称回调。
 * @param onClick 点击日志回调。
 */
@Composable
fun SubjectBlogItem(
    item: ComposeBlogDisplay,
    modifier: Modifier = Modifier,
    onClickUser: (ComposeUser) -> Unit = {},
    onClick: () -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = ContentMargin, vertical = ContentMarginHalf + 4.dp),
        horizontalArrangement = Arrangement.spacedBy(ContentMargin)
    ) {
        ZenUnobstructedCover(
            modifier = Modifier.width(ContentCoverWidth),
            model = item.blog.icon,
            contentDescription = item.blog.title,
            shape = MaterialTheme.shapes.medium,
            onClick = onClick,
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf)
        ) {
            Row(
                modifier = Modifier.clickWithoutRipped { onClickUser(item.user) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf)
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        modifier = Modifier.size(13.dp),
                        imageVector = vectorResource(Res.drawable.ic_person),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                    )
                    if (item.user.avatar.displaySmallImage.isNotBlank()) {
                        StateImage(
                            modifier = Modifier.fillMaxSize(),
                            model = item.user.avatar.displaySmallImage,
                            shape = CircleShape,
                            containerColor = Color.Transparent,
                        )
                    }
                }
                Text(
                    modifier = Modifier.weight(1f),
                    text = item.user.nickname,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Medium,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                modifier = Modifier.fillMaxWidth(),
                text = item.blog.title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.SemiBold
            )

            if (item.blog.summary.isNotBlank()) Text(
                modifier = Modifier.fillMaxWidth(),
                text = item.blog.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf)
            ) {
                if (item.blog.replies > 0) Text(
                    text = buildString {
                        append(item.blog.replies)
                        append(" ")
                        append(stringResource(Res.string.reply_comment))
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelMedium.tabularNums(),
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.weight(1f))
                Icon(
                    modifier = Modifier.size(14.dp),
                    imageVector = vectorResource(Res.drawable.ic_action_calendar_month),
                    contentDescription = stringResource(Res.string.global_timeline),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = item.blog.updatedAt.formatDate("yyyy-MM-dd"),
                    style = MaterialTheme.typography.labelMedium.tabularNums(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Preview
@Composable
private fun PreviewSubjectBlogItem() {
    PreviewColumn {
        SubjectBlogItem(
            item = ComposeBlogDisplay(
                user = ComposeUser(
                    nickname = "Bangumi User",
                    avatar = ComposeImages(large = "https://lain.bgm.tv/pic/user/l/icon.jpg")
                ),
                blog = ComposeBlogEntry(
                    title = "Sample Blog Title",
                    summary = "This is a sample summary for the blog post. It can be multiple lines long and should be truncated if it exceeds the maximum number of lines.",
                    replies = 10,
                    updatedAt = System.currentTimeMillis(),
                    icon = "https://lain.bgm.tv/pic/user/l/icon.jpg"
                )
            )
        )
    }
}
