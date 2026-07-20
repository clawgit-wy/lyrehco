package com.lyrecho.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Material 3 形状令牌
 * 迁移自 RN 工程 src/theme/tokens.ts §Radius
 */
val LyrShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** 触摸目标尺寸（dp），遵循 Material 3 可访问性要求 */
object TouchTarget {
    val Minimum = 48.dp
    val Comfortable = 56.dp
}

/** 间距（dp），4dp 基准单位 */
object Spacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}
