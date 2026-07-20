package com.lyrecho.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Forward30
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lyrecho.app.ui.components.LyrChip
import com.lyrecho.app.ui.components.SampleData
import com.lyrecho.app.ui.components.formatDuration
import com.lyrecho.app.ui.theme.playerBackground
import com.lyrecho.app.ui.theme.playerTextDim
import com.lyrecho.app.vm.PlayerViewModel

/**
 * P03 全屏播放器（对齐 prototype #page-player）
 *
 * 深色渐变背景 + 歌词滚动 + 进度条 + 控制栏 + chip 行
 *
 * 通过 [PlayerViewModel] 集成 ExoPlayer + LrcLoader + LyricSyncEngine：
 * - 进入页面自动加载歌曲（含原唱 mp3 + lrc 歌词）
 * - 30ms 同步歌词行高亮
 * - 进度条拖拽 seek
 * - 控制栏：播放/暂停/上下首/前后退/录音/A-B 循环
 * - 音轨切换：原唱 ↔ 伴奏
 */
@Composable
fun PlayerScreen(
    songId: String,
    onBack: () -> Unit,
    onMixdown: () -> Unit,
    viewModel: PlayerViewModel = viewModel(factory = PlayerViewModel.Factory),
) {
    val song by viewModel.currentSong.collectAsState()
    val lyrics by viewModel.lyrics.collectAsState()
    val activeIndex by viewModel.activeLyricIndex.collectAsState()
    val isPlaying by viewModel.player.isPlaying.collectAsState()
    val durationMs by viewModel.player.durationMs.collectAsState()
    val positionMs by viewModel.player.currentPositionMs.collectAsState()
    val trackMode by viewModel.player.trackMode.collectAsState()
    @Suppress("unused") val abLoop by viewModel.player.abLoop.collectAsState()
    val hasInstrumental by viewModel.hasInstrumental.collectAsState()
    val playbackRate by viewModel.player.playbackRate.collectAsState()

    // 进入页面时加载歌曲
    LaunchedEffect(songId) {
        viewModel.loadSong(songId)
    }

    // 数据库未找到时降级到 SampleData（便于无文件场景下预览 UI）
    val displayTitle = song?.title ?: SampleData.songs.find { it.id == songId }?.title ?: "未知歌曲"
    val displayArtist = song?.artist ?: SampleData.songs.find { it.id == songId }?.artist
    val displayDuration = if (durationMs > 0) durationMs else (song?.durationMs ?: 0L)

    // 歌词列表（数据库为空时降级到示例歌词）
    val displayLyrics = remember(lyrics) {
        if (lyrics.isEmpty()) {
            SampleData.songs.find { it.id == songId }?.let { emptyList() } ?: placeholderLyrics
        } else {
            lyrics
        }
    }
    val activeLineIndex = if (lyrics.isEmpty()) 11 else activeIndex.coerceAtLeast(0)
    val listState = rememberLazyListState()

    // 自动滚动到当前行
    LaunchedEffect(activeLineIndex, displayLyrics.size) {
        if (displayLyrics.isNotEmpty() && activeLineIndex < displayLyrics.size) {
            listState.animateScrollToItem(activeLineIndex)
        }
    }

    // 进度条拖拽态
    var isSeeking by remember { mutableStateOf(false) }
    var seekPosition by remember { mutableStateOf(0L) }
    val progressValue = if (displayDuration > 0) {
        (if (isSeeking) seekPosition else positionMs).toFloat() / displayDuration
    } else 0f

    // A-B 循环态
    var abLoopActive by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.playerBackground),
    ) {
        Column(Modifier.fillMaxSize()) {
            // AppBar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(start = 8.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "返回", tint = Color.White)
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = {}) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "更多", tint = Color.White)
                }
                IconButton(onClick = {}) {
                    Icon(Icons.Filled.FavoriteBorder, contentDescription = "收藏", tint = Color.White)
                }
            }

            // 歌曲信息
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = displayArtist ?: "未知艺术家",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.playerTextDim,
                    modifier = Modifier.padding(top = 2.dp),
                )
                if (hasInstrumental) {
                    Spacer(Modifier.height(8.dp))
                    // 音轨切换（对齐 prototype .track-toggle）
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White.copy(alpha = 0.1f))
                            .padding(4.dp),
                    ) {
                        TrackToggle("原唱", trackMode == com.lyrecho.app.core.audio.ExoPlayerController.TrackMode.ORIGINAL) {
                            viewModel.player.setOriginalTrack()
                        }
                        TrackToggle("伴奏", trackMode == com.lyrecho.app.core.audio.ExoPlayerController.TrackMode.INSTRUMENTAL) {
                            viewModel.player.setInstrumentalTrack()
                        }
                    }
                }
            }

            // 歌词区（对齐 prototype .lyrics-container）
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 80.dp),
                ) {
                    items(displayLyrics.size) { index ->
                        val line = displayLyrics[index]
                        val isCurrent = index == activeLineIndex
                        val isSung = index < activeLineIndex
                        val isNext = index == activeLineIndex + 1
                        val textColor = when {
                            isCurrent -> Color.White
                            isSung -> Color.White.copy(alpha = 0.3f)
                            isNext -> Color.White.copy(alpha = 0.6f)
                            else -> Color.White.copy(alpha = 0.4f)
                        }
                        val fontSize = if (isCurrent) 22.sp else 14.sp
                        val fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                        Text(
                            text = line.text,
                            color = textColor,
                            fontSize = fontSize,
                            fontWeight = fontWeight,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    // 点击歌词行：seek 到该行时间戳
                                    viewModel.seekTo(line.timeMs)
                                }
                                .padding(horizontal = 24.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            // 进度条（对齐 prototype .progress-row）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formatDuration(if (isSeeking) seekPosition else positionMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.playerTextDim,
                )
                Slider(
                    value = progressValue.coerceIn(0f, 1f),
                    onValueChange = { v ->
                        isSeeking = true
                        seekPosition = (v * displayDuration).toLong()
                    },
                    onValueChangeFinished = {
                        viewModel.seekTo(seekPosition)
                        isSeeking = false
                    },
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = Color.White.copy(alpha = 0.2f),
                    ),
                )
                Text(
                    text = formatDuration(displayDuration),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.playerTextDim,
                )
            }

            // 控制栏（对齐 prototype .controls）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = {
                    abLoopActive = !abLoopActive
                    if (!abLoopActive) viewModel.clearAbLoop()
                }) {
                    Icon(
                        Icons.Filled.Repeat,
                        contentDescription = "A-B循环",
                        tint = if (abLoopActive) MaterialTheme.colorScheme.primary else Color.White,
                        modifier = Modifier.size(28.dp),
                    )
                }
                IconButton(onClick = { viewModel.player.previous() }) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "上一首", tint = Color.White, modifier = Modifier.size(28.dp))
                }
                IconButton(onClick = { viewModel.rewind10s() }) {
                    Icon(Icons.Filled.Replay10, contentDescription = "后退10秒", tint = Color.White, modifier = Modifier.size(28.dp))
                }
                // 播放/暂停主按钮
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable { viewModel.togglePlay() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "暂停" else "播放",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp),
                    )
                }
                IconButton(onClick = { viewModel.forward30s() }) {
                    Icon(Icons.Filled.Forward30, contentDescription = "前进30秒", tint = Color.White, modifier = Modifier.size(28.dp))
                }
                IconButton(onClick = { viewModel.player.next() }) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "下一首", tint = Color.White, modifier = Modifier.size(28.dp))
                }
                IconButton(onClick = { /* 打开录音 */ }) {
                    Icon(Icons.Filled.Mic, contentDescription = "录音", tint = Color.White, modifier = Modifier.size(28.dp))
                }
            }

            // Chip 行（对齐 prototype .chip-row）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                LyrChip(
                    text = "倍速 ${playbackRate}×",
                    selected = playbackRate != 1.0f,
                    onClick = {
                        // 在 0.75 / 1.0 / 1.25 / 1.5 之间循环
                        val next = when (playbackRate) {
                            0.75f -> 1.0f
                            1.0f -> 1.25f
                            1.25f -> 1.5f
                            1.5f -> 0.75f
                            else -> 1.0f
                        }
                        viewModel.setPlaybackRate(next)
                    },
                )
                Spacer(Modifier.size(8.dp))
                LyrChip(
                    text = "A-B循环",
                    selected = abLoopActive,
                    onClick = {
                        abLoopActive = !abLoopActive
                        if (!abLoopActive) viewModel.clearAbLoop()
                    },
                )
                Spacer(Modifier.size(8.dp))
                LyrChip("混音", false, onMixdown)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun TrackToggle(text: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) MaterialTheme.colorScheme.primary else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
        )
    }
}

/** 占位歌词（数据库无歌词时使用，便于 UI 预览） */
private val placeholderLyrics = listOf(
    com.lyrecho.app.core.lyric.LyricLine(timeMs = 0L, text = "暂无歌词", index = 0),
    com.lyrecho.app.core.lyric.LyricLine(timeMs = 4_000L, text = "请将 .lrc 文件放入歌曲包目录", index = 1),
)
