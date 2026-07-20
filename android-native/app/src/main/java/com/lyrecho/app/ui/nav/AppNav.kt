package com.lyrecho.app.ui.nav

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.lyrecho.app.ui.screens.LibraryScreen
import com.lyrecho.app.ui.screens.MixdownScreen
import com.lyrecho.app.ui.screens.PlayerScreen
import com.lyrecho.app.ui.screens.SettingsScreen
import com.lyrecho.app.ui.screens.VocabularyScreen
import com.lyrecho.app.ui.screens.WorksScreen

/** Tab 路由常量 */
object Routes {
    const val LIBRARY = "library"
    const val VOCABULARY = "vocabulary"
    const val WORKS = "works"
    const val SETTINGS = "settings"
    const val PLAYER = "player/{songId}"
    const val MIXDOWN = "mixdown/{songId}"
    fun player(songId: String) = "player/$songId"
    fun mixdown(songId: String) = "mixdown/$songId"
}

enum class TabItem(val route: String, val labelRes: Int, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    LIBRARY(Routes.LIBRARY, com.lyrecho.app.R.string.tab_library, Icons.Filled.LibraryMusic),
    VOCABULARY(Routes.VOCABULARY, com.lyrecho.app.R.string.tab_vocabulary, Icons.AutoMirrored.Filled.MenuBook),
    WORKS(Routes.WORKS, com.lyrecho.app.R.string.tab_works, Icons.Filled.Equalizer),
    SETTINGS(Routes.SETTINGS, com.lyrecho.app.R.string.tab_settings, Icons.Filled.Settings),
}

/**
 * 应用导航容器（对齐 prototype 底部 4 Tab + 二级页面）
 */
@Composable
fun AppNav() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    Scaffold(
        bottomBar = {
            // 仅在 4 Tab 页面显示底部导航（player/mixdown 全屏不显示）
            val showBottomBar = currentDest?.route in setOf(
                Routes.LIBRARY, Routes.VOCABULARY, Routes.WORKS, Routes.SETTINGS
            )
            if (showBottomBar) {
                NavigationBar {
                    TabItem.entries.forEach { tab ->
                        val selected = currentDest?.hierarchy?.any { it.route == tab.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(stringResource(tab.labelRes)) },
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.LIBRARY,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.LIBRARY) {
                LibraryScreen(
                    onSongClick = { songId -> navController.navigate(Routes.player(songId)) }
                )
            }
            composable(Routes.VOCABULARY) { VocabularyScreen() }
            composable(Routes.WORKS) {
                WorksScreen(
                    onMixdown = { songId -> navController.navigate(Routes.mixdown(songId)) }
                )
            }
            composable(Routes.SETTINGS) { SettingsScreen() }
            composable(Routes.PLAYER) { entry ->
                val songId = entry.arguments?.getString("songId") ?: ""
                PlayerScreen(
                    songId = songId,
                    onBack = { navController.popBackStack() },
                    onMixdown = { navController.navigate(Routes.mixdown(songId)) }
                )
            }
            composable(Routes.MIXDOWN) { entry ->
                val songId = entry.arguments?.getString("songId") ?: ""
                MixdownScreen(
                    songId = songId,
                    onBack = { navController.popBackStack() },
                    onComplete = { navController.navigate(Routes.WORKS) {
                        popUpTo(Routes.WORKS) { inclusive = true }
                    }}
                )
            }
        }
    }
}
