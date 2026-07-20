package com.lyrecho.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

/**
 * LyrEcho 应用主题
 * - Android 12+ 动态取色
 * - 深浅色跟随系统
 * - 严格对齐 prototype.html 配色
 */
private val LightColors = lightColorScheme(
    primary = LyrColors.Primary,
    onPrimary = LyrColors.OnPrimary,
    primaryContainer = LyrColors.PrimaryContainer,
    surface = LyrColors.Surface,
    onSurface = LyrColors.OnSurface,
    surfaceVariant = LyrColors.SurfaceVariant,
    onSurfaceVariant = LyrColors.OnSurfaceVariant,
    outline = LyrColors.Outline,
    error = LyrColors.Error,
    onError = LyrColors.OnError,
    errorContainer = LyrColors.ErrorContainer,
)

private val DarkColors = darkColorScheme(
    primary = LyrColorsDark.Primary,
    onPrimary = LyrColorsDark.OnPrimary,
    primaryContainer = LyrColorsDark.PrimaryContainer,
    surface = LyrColorsDark.Surface,
    onSurface = LyrColorsDark.OnSurface,
    surfaceVariant = LyrColorsDark.SurfaceVariant,
    onSurfaceVariant = LyrColorsDark.OnSurfaceVariant,
    outline = LyrColorsDark.Outline,
    error = LyrColorsDark.Error,
    onError = LyrColorsDark.OnError,
    errorContainer = LyrColorsDark.ErrorContainer,
)

@Composable
fun LyrEchoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,  // 默认关闭动态取色，保证设计稿色彩还原
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = LyrTypography,
        shapes = LyrShapes,
        content = content,
    )
}
