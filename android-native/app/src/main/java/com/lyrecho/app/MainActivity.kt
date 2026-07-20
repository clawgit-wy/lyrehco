package com.lyrecho.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.lyrecho.app.ui.nav.AppNav
import com.lyrecho.app.ui.theme.LyrEchoTheme

/**
 * 唯一 Activity，承载所有 Compose 页面
 *
 * - 使用 edge-to-edge 布局适配刘海屏/折叠屏
 * - 启动屏通过 core-splashscreen 接管
 * - UI 主题由 [LyrEchoTheme] 统一管理
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        // 必须在 super.onCreate 之前调用
        installSplashScreen()
        super.onCreate(savedInstanceState)

        // 边到边布局：状态栏与导航栏透明
        // 使用 0xFF000000 替代 Color.TRANSPARENT 常量避免导入冲突
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(0x00000000, 0x00000000),
            navigationBarStyle = SystemBarStyle.auto(0x00000000, 0x00000000)
        )

        setContent {
            LyrEchoTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppNav()
                }
            }
        }
    }
}
