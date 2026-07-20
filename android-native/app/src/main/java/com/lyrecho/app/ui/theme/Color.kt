package com.lyrecho.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Material 3 配色令牌（严格对齐 prototype.html :root 变量）
 */
object LyrColors {
    // 品牌色（prototype --primary）
    val Primary = Color(0xFF6750A4)
    val OnPrimary = Color(0xFFFFFFFF)
    val PrimaryContainer = Color(0xFFEADDFF)

    // 表面（prototype --surface / --bg）
    val Surface = Color(0xFFFEF7FF)
    val SurfaceVariant = Color(0xFFE7E0EC)
    val Bg = Color(0xFFF3EDF7)
    val OnSurface = Color(0xFF1C1B1F)
    val OnSurfaceVariant = Color(0xFF49454F)
    val Outline = Color(0xFF79747E)

    // 错误（prototype --error）
    val Error = Color(0xFFB3261E)
    val ErrorContainer = Color(0xFFF9DEDC)
    val OnError = Color(0xFFFFFFFF)

    // 评分三色（prototype --score-low/mid/high）
    val ScoreLow = Color(0xFFD32F2F)
    val ScoreMid = Color(0xFFF57C00)
    val ScoreHigh = Color(0xFF388E3C)

    // 评分淡背景（prototype .score-high/mid/low 背景色）
    val ScoreLowBg = Color(0xFFFFEBEE)
    val ScoreMidBg = Color(0xFFFFF3E0)
    val ScoreHighBg = Color(0xFFE8F5E9)

    // 播放器深色背景渐变（prototype .player-page）
    val PlayerBg = Color(0xFF1C1B1F)
    val PlayerBgEnd = Color(0xFF2A2438)
    val PlayerText = Color(0xFFFFFFFF)
    val PlayerTextDim = Color(0xFFB7B0C4)
    val PlayerTextFade = Color(0x66FFFFFF)   // 40% 白
    val PlayerTextNext = Color(0x99FFFFFF)   // 60% 白

    // 封面渐变色（prototype .item-cover）
    val CoverPurpleStart = Color(0xFF6750A4)
    val CoverPurpleEnd = Color(0xFF9A82DB)
    val CoverBlueStart = Color(0xFF1976D2)
    val CoverBlueEnd = Color(0xFF42A5F5)
    val CoverGreenStart = Color(0xFF388E3C)
    val CoverGreenEnd = Color(0xFF66BB6A)
    val CoverOrangeStart = Color(0xFFF57C00)
    val CoverOrangeEnd = Color(0xFFFFB74D)

    // Snackbar 背景（prototype .snackbar）
    val SnackbarBg = Color(0xFF322F35)
    val SnackbarAction = Color(0xFFD0BCFF)

    // 混音日志（prototype .mixdown-log）
    val LogBg = Color(0xFF1C1B1F)
    val LogText = Color(0xFFB7B0C4)
}

/**
 * 深色模式色板
 */
object LyrColorsDark {
    val Primary = Color(0xFFD0BCFF)
    val OnPrimary = Color(0xFF381E72)
    val PrimaryContainer = Color(0xFF4F378B)

    val Surface = Color(0xFF141218)
    val SurfaceVariant = Color(0xFF49454F)
    val Bg = Color(0xFF0F0D13)
    val OnSurface = Color(0xFFE6E0E9)
    val OnSurfaceVariant = Color(0xFFCAC4D0)
    val Outline = Color(0xFF938F99)

    val Error = Color(0xFFF2B8B5)
    val ErrorContainer = Color(0xFF8C1D18)
    val OnError = Color(0xFF601410)

    val ScoreLow = Color(0xFFEF5350)
    val ScoreMid = Color(0xFFFFB74D)
    val ScoreHigh = Color(0xFF66BB6A)
    val ScoreLowBg = Color(0xFF4E221F)
    val ScoreMidBg = Color(0xFF4E3416)
    val ScoreHighBg = Color(0xFF1E3A1E)

    val PlayerBg = Color(0xFF000000)
    val PlayerBgEnd = Color(0xFF1A1A2E)
    val PlayerText = Color(0xFFFFFFFF)
    val PlayerTextDim = Color(0xFFB0B0B0)
    val PlayerTextFade = Color(0x66FFFFFF)
    val PlayerTextNext = Color(0x99FFFFFF)

    val SnackbarBg = Color(0xFF1A1A1A)
    val SnackbarAction = Color(0xFFD0BCFF)
    val LogBg = Color(0xFF000000)
    val LogText = Color(0xFFB0B0B0)
}

/** 评分阈值常量（prototype scoreClass 函数） */
object ScoreThresholds {
    const val LOW = 60
    const val HIGH = 85
}
