package com.xiaoyv.bangumi.shared.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * 应用圆角阶梯
 *
 * 严格遵循 `4dp` 基准网格：`8 / 8 / 10 / 14 / 20`。
 */
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

/**
 * 全圆角胶囊形状
 *
 * 用于浮动底栏、搜索框、状态胶囊、头像与 FAB。
 */
val PillShape = RoundedCornerShape(percent = 50)
