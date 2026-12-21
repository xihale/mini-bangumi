package top.xihale.bangumi.mini.shared.ui.view.timeline

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.ic_action_image
import top.xihale.bangumi.mini.core_resource.resources.ic_person
import top.xihale.bangumi.mini.core_resource.resources.timeline_member_cnt
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeGroup
import top.xihale.bangumi.mini.shared.data.model.response.bgm.timeline.ComposeTimeline
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.ui.component.image.StateImage
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenEditorialCard
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

internal const val CONTENT_TYPE_TIMELINE_DAILY = "CONTENT_TYPE_TIMELINE_DAILY"

/**
 * 时间线日常动态卡片列表（用户/小组）。
 *
 * @param item 时间线条目数据。
 * @param onClickGroup 点击小组回调。
 * @param onClickUser 点击用户回调。
 */
@Composable
internal fun TimelinePageItemDaily(
    item: ComposeTimeline,
    onClickGroup: (ComposeGroup) -> Unit,
    onClickUser: (ComposeUser) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        if (item.memo.daily.users.isNotEmpty()) {
            itemsIndexed(
                items = item.memo.daily.users,
                key = { index, user -> "u_${user.username}_$index" },
                contentType = { _, _ -> CONTENT_TYPE_TIMELINE_DAILY }
            ) { _, user ->
                ZenEditorialCard(
                    shape = MaterialTheme.shapes.medium,
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    onClick = { onClickUser(user) },
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(MaterialTheme.shapes.small)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                modifier = Modifier.size(20.dp),
                                imageVector = vectorResource(Res.drawable.ic_person),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            )
                            if (user.avatar.displayGridImage.isNotBlank()) {
                                StateImage(
                                    modifier = Modifier.fillMaxSize(),
                                    shape = MaterialTheme.shapes.small,
                                    model = user.avatar.displayGridImage,
                                    containerColor = Color.Transparent,
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = user.nickname,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = user.sign.ifBlank { "@" + user.username },
                                style = MaterialTheme.typography.bodySmall.tabularNums(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        if (item.memo.daily.groups.isNotEmpty()) {
            itemsIndexed(
                items = item.memo.daily.groups,
                key = { index, group -> "g_${group.name}_$index" },
                contentType = { _, _ -> CONTENT_TYPE_TIMELINE_DAILY }
            ) { _, group ->
                ZenEditorialCard(
                    shape = MaterialTheme.shapes.medium,
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    onClick = { onClickGroup(group) },
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(MaterialTheme.shapes.small)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                modifier = Modifier.size(20.dp),
                                imageVector = vectorResource(Res.drawable.ic_action_image),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.34f),
                            )
                            if (group.images.displayGridImage.isNotBlank()) {
                                StateImage(
                                    modifier = Modifier.fillMaxSize(),
                                    shape = MaterialTheme.shapes.small,
                                    model = group.images.displayGridImage,
                                    containerColor = Color.Transparent,
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = group.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(Res.string.timeline_member_cnt, group.members),
                                style = MaterialTheme.typography.bodySmall.tabularNums(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
