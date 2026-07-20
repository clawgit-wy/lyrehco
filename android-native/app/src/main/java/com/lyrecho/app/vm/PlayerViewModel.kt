package com.lyrecho.app.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lyrecho.app.LyrEchoApp
import com.lyrecho.app.core.audio.ExoPlayerController
import com.lyrecho.app.core.lyric.LrcLoader
import com.lyrecho.app.core.lyric.LyricLine
import com.lyrecho.app.core.lyric.LyricSyncEngine
import com.lyrecho.app.data.db.entity.SongEntity
import com.lyrecho.app.data.repo.SongRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 播放器 ViewModel
 *
 * 职责：
 * 1. 加载歌曲（含原唱 mp3 + 歌词 lrc）
 * 2. 通过 [ExoPlayerController] 控制播放/暂停/seek/切轨
 * 3. 通过 [LyricSyncEngine] 同步当前歌词行
 * 4. 暴露 Compose 可订阅的状态流
 *
 * 用法：
 * ```
 * val vm: PlayerViewModel = viewModel(factory = PlayerViewModel.Factory)
 * vm.loadSong(songId)
 * vm.togglePlay()
 * ```
 */
class PlayerViewModel(
    private val repo: SongRepository,
    private val app: LyrEchoApp,
) : ViewModel() {

    /** ExoPlayer 控制器 */
    val player = ExoPlayerController(app, viewModelScope)

    /** 歌词同步引擎（30ms 轮询） */
    private val syncEngine = LyricSyncEngine(
        scope = viewModelScope,
        positionProvider = { player.currentPositionMs() },
    )

    /** 当前加载的歌曲 */
    private val _currentSong = MutableStateFlow<SongEntity?>(null)
    val currentSong: StateFlow<SongEntity?> = _currentSong.asStateFlow()

    /** 当前歌词行列表 */
    private val _lyrics = MutableStateFlow<List<LyricLine>>(emptyList())
    val lyrics: StateFlow<List<LyricLine>> = _lyrics.asStateFlow()

    /** 当前活动歌词行 index（-1 表示无） */
    val activeLyricIndex: StateFlow<Int> = syncEngine.activeIndex

    /** 是否有伴奏可切换 */
    private val _hasInstrumental = MutableStateFlow(false)
    val hasInstrumental: StateFlow<Boolean> = _hasInstrumental.asStateFlow()

    init {
        // 启动歌词同步引擎
        syncEngine.start()
    }

    /**
     * 加载歌曲：扫描数据库 → 设置 ExoPlayer → 解析歌词 → 启动同步
     *
     * @param songId 歌曲 ID（即 SongEntity.id）
     */
    fun loadSong(songId: String) {
        viewModelScope.launch {
            val song = repo.getById(songId) ?: return@launch
            _currentSong.value = song
            _hasInstrumental.value = !song.instrumentalPath.isNullOrBlank()

            // 1. 设置 ExoPlayer 音轨
            val originalPath = song.originalPath
            if (!originalPath.isNullOrBlank()) {
                player.setTrack(
                    path = originalPath,
                    title = song.title,
                    artist = song.artist,
                    instrumentalPath = song.instrumentalPath,
                )
            }

            // 2. 加载并解析歌词
            val parsed = LrcLoader.load(song.lyricsPath)
            _lyrics.value = parsed.lines
            syncEngine.bind(parsed.lines)

            // 3. 持久化时长（若数据库中为 0）
            player.durationMs
        }
    }

    /** 切换播放/暂停 */
    fun togglePlay() = player.togglePlayPause()

    /** 播放 */
    fun play() = player.play()

    /** 暂停 */
    fun pause() = player.pause()

    /** 跳转到指定位置 */
    fun seekTo(positionMs: Long) = player.seekTo(positionMs)

    /** 后退 10 秒 */
    fun rewind10s() = player.rewind10s()

    /** 前进 30 秒 */
    fun forward30s() = player.forward30s()

    /** 切换原唱/伴奏 */
    fun toggleTrack() = player.toggleTrack()

    /** 设置 A-B 循环 */
    fun setAbLoop(startMs: Long, endMs: Long) {
        player.setAbLoop(startMs, endMs)
        syncEngine.setAbLoop(startMs, endMs)
    }

    /** 清除 A-B 循环 */
    fun clearAbLoop() {
        player.clearAbLoop()
        syncEngine.clearAbLoop()
    }

    /** 设置倍速 */
    fun setPlaybackRate(rate: Float) = player.setPlaybackRate(rate)

    override fun onCleared() {
        super.onCleared()
        syncEngine.stop()
        player.release()
    }

    companion object {
        val Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val app = LyrEchoApp.get()
                val repo = SongRepository(app.database.songDao(), app)
                return PlayerViewModel(repo, app) as T
            }
        }
    }
}
