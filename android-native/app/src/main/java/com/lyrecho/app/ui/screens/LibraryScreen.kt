package com.lyrecho.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lyrecho.app.ui.components.MiniPlayer
import com.lyrecho.app.ui.components.SampleData
import com.lyrecho.app.ui.components.SongListItem
import com.lyrecho.app.ui.components.coverGradientByIndex
import com.lyrecho.app.ui.components.formatDuration
import com.lyrecho.app.vm.LibraryViewModel

/**
 * P01 曲库列表（对齐 prototype #page-library）
 *
 * - 顶部 AppBar
 * - 本地曲库标题 + 计数
 * - 歌曲列表（数据库为空时降级到 SampleData 演示）
 * - FAB：扫描导入本地歌曲包
 * - 底部 MiniPlayer
 */
@Composable
fun LibraryScreen(
    onSongClick: (String) -> Unit,
    viewModel: LibraryViewModel = viewModel(factory = LibraryViewModel.Factory),
) {
    val songs by viewModel.songs.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val displaySongs = songs.ifEmpty { SampleData.songs }

    // 扫描结果提示
    LaunchedEffect(isScanning) {
        if (!isScanning && songs.isNotEmpty()) {
            snackbarHostState.showSnackbar(
                message = "已扫描到 ${songs.size} 首歌曲",
                withDismissAction = true,
            )
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            // AppBar（对齐 prototype .app-bar）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(start = 16.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "LyrEcho",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = {}) {
                    Icon(Icons.Filled.Search, contentDescription = "搜索")
                }
                IconButton(onClick = {}) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "更多")
                }
            }

            // 内容区
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                item {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "本地曲库",
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${displaySongs.size} 首 · ${(displaySongs.size * 4)} MB",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
                    )
                }
                itemsIndexed(displaySongs) { index, song ->
                    SongListItem(
                        title = song.title,
                        subtitle = buildString {
                            song.artist?.let { append(it) }
                            append(" · ${formatDuration(song.durationMs)}")
                            if (song.highScore > 0) append(" · ${song.highScore.toInt()}分")
                        },
                        score = song.highScore,
                        coverGradient = coverGradientByIndex(index),
                        onClick = { onSongClick(song.id) },
                    )
                }
            }

            // Mini Player（对齐 prototype .mini-player）
            MiniPlayer(
                title = displaySongs.firstOrNull()?.title ?: "LyrEcho",
                progress = 0.35f,
                isPlaying = false,
                onClick = { onSongClick(displaySongs.firstOrNull()?.id ?: "") },
                onPlayClick = {},
            )
        }

        // FAB（对齐 prototype .fab）—— 触发扫描
        ExtendedFloatingActionButton(
            onClick = { viewModel.scanLocalPackages() },
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text(if (isScanning) "扫描中…" else "扫描导入") },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 72.dp),
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}
