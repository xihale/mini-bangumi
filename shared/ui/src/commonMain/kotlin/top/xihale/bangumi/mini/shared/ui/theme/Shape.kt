package top.xihale.bangumi.mini.shared.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Zen Editorial 统一圆角体系。
 *
 * - `extraSmall`: 6dp 标签、微型徽章、紧凑剧集芯片与筛选标记
 * - `small`: 10dp 常规按钮、分段控件、紧凑输入框与工具栏控件
 * - `medium`: 12dp 文本域、3:4 海报封面、主操作大按钮与嵌入式小卡片
 * - `large`: 16dp 无边框编辑风内容卡片、悬浮底栏与弹窗
 * - `extraLarge`: 22dp 底部弹出面板与大型模态容器
 */
val BgmShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp),
)

/**
 * 全圆形形状，仅保留给进度条轨道、状态/未读圆点以及圆形图标按钮或 FAB；
 * 不应用于标签、徽章、筛选芯片、选项卡或常规操作按钮。
 */
val BgmPillShape: Shape = CircleShape
