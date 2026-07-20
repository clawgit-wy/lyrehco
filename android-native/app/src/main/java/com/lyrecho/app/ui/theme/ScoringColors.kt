package com.lyrecho.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** 评分扩展属性（对齐 prototype.js scoreClass） */
val androidx.compose.material3.ColorScheme.scoringLow: Color
    @Composable get() = if (!isDark()) LyrColors.ScoreLow else LyrColorsDark.ScoreLow

val androidx.compose.material3.ColorScheme.scoringMid: Color
    @Composable get() = if (!isDark()) LyrColors.ScoreMid else LyrColorsDark.ScoreMid

val androidx.compose.material3.ColorScheme.scoringHigh: Color
    @Composable get() = if (!isDark()) LyrColors.ScoreHigh else LyrColorsDark.ScoreHigh

val androidx.compose.material3.ColorScheme.scoringLowBg: Color
    @Composable get() = if (!isDark()) LyrColors.ScoreLowBg else LyrColorsDark.ScoreLowBg

val androidx.compose.material3.ColorScheme.scoringMidBg: Color
    @Composable get() = if (!isDark()) LyrColors.ScoreMidBg else LyrColorsDark.ScoreMidBg

val androidx.compose.material3.ColorScheme.scoringHighBg: Color
    @Composable get() = if (!isDark()) LyrColors.ScoreHighBg else LyrColorsDark.ScoreHighBg

/** 播放器深色背景（对齐 prototype .player-page） */
val androidx.compose.material3.ColorScheme.playerBackground: Brush
    @Composable get() = if (!isDark()) {
        Brush.verticalGradient(listOf(LyrColors.PlayerBg, LyrColors.PlayerBgEnd))
    } else {
        Brush.verticalGradient(listOf(LyrColorsDark.PlayerBg, LyrColorsDark.PlayerBgEnd))
    }

val androidx.compose.material3.ColorScheme.playerText: Color
    @Composable get() = LyrColors.PlayerText

val androidx.compose.material3.ColorScheme.playerTextDim: Color
    @Composable get() = if (!isDark()) LyrColors.PlayerTextDim else LyrColorsDark.PlayerTextDim

val androidx.compose.material3.ColorScheme.playerTextFade: Color
    @Composable get() = LyrColors.PlayerTextFade

val androidx.compose.material3.ColorScheme.playerTextNext: Color
    @Composable get() = LyrColors.PlayerTextNext

val androidx.compose.material3.ColorScheme.snackbarBg: Color
    @Composable get() = if (!isDark()) LyrColors.SnackbarBg else LyrColorsDark.SnackbarBg

val androidx.compose.material3.ColorScheme.snackbarAction: Color
    @Composable get() = if (!isDark()) LyrColors.SnackbarAction else LyrColorsDark.SnackbarAction

val androidx.compose.material3.ColorScheme.logBg: Color
    @Composable get() = if (!isDark()) LyrColors.LogBg else LyrColorsDark.LogBg

val androidx.compose.material3.ColorScheme.logText: Color
    @Composable get() = if (!isDark()) LyrColors.LogText else LyrColorsDark.LogText

/** 封面渐变（对齐 prototype .item-cover 多色渐变） */
val coverGradientPurple @Composable get() = Brush.linearGradient(
    listOf(LyrColors.CoverPurpleStart, LyrColors.CoverPurpleEnd)
)
val coverGradientBlue @Composable get() = Brush.linearGradient(
    listOf(LyrColors.CoverBlueStart, LyrColors.CoverBlueEnd)
)
val coverGradientGreen @Composable get() = Brush.linearGradient(
    listOf(LyrColors.CoverGreenStart, LyrColors.CoverGreenEnd)
)
val coverGradientOrange @Composable get() = Brush.linearGradient(
    listOf(LyrColors.CoverOrangeStart, LyrColors.CoverOrangeEnd)
)

/** 主背景渐变（对齐 prototype body） */
val appBackgroundGradient @Composable get() = Brush.linearGradient(
    listOf(LyrColors.SurfaceVariant, LyrColors.Bg)
)

/** 按评分返回背景色 */
@Composable
fun scoreBackground(score: Float): Color {
    val c = MaterialTheme.colorScheme
    return when {
        score < ScoreThresholds.LOW -> c.scoringLowBg
        score >= ScoreThresholds.HIGH -> c.scoringHighBg
        else -> c.scoringMidBg
    }
}

/** 按评分返回前景色 */
@Composable
fun colorForScore(score: Float): Color {
    val c = MaterialTheme.colorScheme
    return when {
        score < ScoreThresholds.LOW -> c.scoringLow
        score >= ScoreThresholds.HIGH -> c.scoringHigh
        else -> c.scoringMid
    }
}

@Composable
private fun isDark(): Boolean = androidx.compose.foundation.isSystemInDarkTheme()
