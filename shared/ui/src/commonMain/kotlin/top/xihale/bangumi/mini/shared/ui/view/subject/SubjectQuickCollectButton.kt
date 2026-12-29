package top.xihale.bangumi.mini.shared.ui.view.subject

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.ic_action_bookmark_add
import top.xihale.bangumi.mini.core_resource.resources.ic_action_bookmark_added
import top.xihale.bangumi.mini.core_resource.resources.subject_quick_collect_cd
import top.xihale.bangumi.mini.core_resource.resources.subject_quick_collect_edit_cd
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject

private val QuickCollectButtonMinSize = 28.dp

/**
 * 条目卡片上的轻量快捷收藏图标按钮。
 *
 * 保持最小 `28.dp` 点击热区与低干扰配色，点击后通过 [LocalSubjectQuickCollect] 直接唤起快捷收藏弹窗；
 * 当 [subject] 无效（[ComposeSubject.Empty] 或 `id <= 0L`）时不渲染。
 *
 * @param subject 目标条目数据。
 * @param modifier 外部修饰符。
 * @param isCollected 当前条目是否已收藏，用于切换已收藏/未收藏图标与无障碍描述。
 * @param iconSize 图标视觉尺寸，默认 `18.dp`。
 * @param tint 可选自定义图标着色；为空时使用与收藏状态匹配的柔和主题色。
 * @param onClick 可选自定义点击回调；为空时默认触发 [LocalSubjectQuickCollect]。
 */
@Composable
fun SubjectQuickCollectButton(
    subject: ComposeSubject,
    modifier: Modifier = Modifier,
    isCollected: Boolean = subject.interest.type != CollectionType.UNKNOWN,
    iconSize: Dp = 18.dp,
    tint: Color? = null,
    onClick: (() -> Unit)? = null,
) {
    if (subject == ComposeSubject.Empty || subject.id <= 0L) return

    val quickCollect = LocalSubjectQuickCollect.current
    val resolvedTint = tint ?: if (isCollected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
    }
    val contentDescription = stringResource(
        if (isCollected) Res.string.subject_quick_collect_edit_cd else Res.string.subject_quick_collect_cd,
    )

    Box(
        modifier = modifier
            .size(QuickCollectButtonMinSize)
            .clip(CircleShape)
            .clickable(
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick ?: { quickCollect(subject) },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            modifier = Modifier.size(iconSize),
            imageVector = vectorResource(
                if (isCollected) Res.drawable.ic_action_bookmark_added else Res.drawable.ic_action_bookmark_add,
            ),
            contentDescription = contentDescription,
            tint = resolvedTint,
        )
    }
}
