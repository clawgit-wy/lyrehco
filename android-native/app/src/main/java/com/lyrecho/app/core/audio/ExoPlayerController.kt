package com.lyrecho.app.core.audio

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * ExoPlayer 封装
 * 替代 RN 工程的 react-native-track-player
 *
 * 特点：
 * 1. 同步提供 [currentPositionMs]，供 LyricSyncEngine 30ms 高频轮询
 * 2. 暴露 [StateFlow] 形式的播放状态，便于 Compose 订阅
 * 3. 不依赖 MediaSession（适配 dsg spark 定制 ROM 裁剪场景）
 * 4. 支持倍速、原/伴奏切换、seekTo
 * 5. 支持播放列表与上一首/下一首
 *
 * 用法：
 * ```
 * val controller = ExoPlayerController(context, scope)
 * controller.setTrack("/path/to/original.mp3", title="...", artist="...")
 * controller.play()
 * ```
 */
class ExoPlayerController(
    private val context: Context,
    private val scope: CoroutineScope,
) {

    private var player: ExoPlayer? = null

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _currentPositionMs = MutableStateFlow(0L)
    val currentPositionMs: StateFlow<Long> = _currentPositionMs.asStateFlow()

    private val _playbackRate = MutableStateFlow(1.0f)
    val playbackRate: StateFlow<Float> = _playbackRate.asStateFlow()

    private val _hasNext = MutableStateFlow(false)
    val hasNext: StateFlow<Boolean> = _hasNext.asStateFlow()

    private val _hasPrevious = MutableStateFlow(false)
    val hasPrevious: StateFlow<Boolean> = _hasPrevious.asStateFlow()

    private val _currentMediaIndex = MutableStateFlow(0)
    val currentMediaIndex: StateFlow<Int> = _currentMediaIndex.asStateFlow()

    /** 当前播放的音轨类型（原唱 / 伴奏） */
    private val _trackMode = MutableStateFlow(TrackMode.ORIGINAL)
    val trackMode: StateFlow<TrackMode> = _trackMode.asStateFlow()

    /** A-B 循环区间（毫秒），null 表示未启用 */
    private val _abLoop = MutableStateFlow<Pair<Long, Long>?>(null)
    val abLoop: StateFlow<Pair<Long, Long>?> = _abLoop.asStateFlow()

    private var progressJob: Job? = null
    /** 缓存待切换的伴奏路径，便于 toggleTrack 时使用 */
    private var pendingInstrumentalPath: String? = null
    /** 当前音轨路径 */
    private var currentTrackPath: String? = null
    /** 当前 MediaItem 元数据 */
    private var currentTitle: String? = null
    private var currentArtist: String? = null

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _isPlaying.value = isPlaying
            if (isPlaying) startProgressTick() else stopProgressTick()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_READY) {
                _durationMs.value = player?.duration?.coerceAtLeast(0L) ?: 0L
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            updateNavigationFlags()
            _currentMediaIndex.value = player?.currentMediaItemIndex ?: 0
        }
    }

    /**
     * 设置当前播放音轨（单曲模式）
     *
     * @param path 本地文件路径
     * @param title 元数据标题（通知栏显示）
     * @param artist 元数据艺术家
     * @param instrumentalPath 伴奏路径（可选，供切换音轨使用）
     */
    fun setTrack(
        path: String,
        title: String? = null,
        artist: String? = null,
        instrumentalPath: String? = null,
    ) {
        ensurePlayer()
        currentTrackPath = path
        pendingInstrumentalPath = instrumentalPath
        currentTitle = title
        currentArtist = artist
        _trackMode.value = TrackMode.ORIGINAL
        _abLoop.value = null

        val mediaItem = buildMediaItem(path, title, artist)
        player!!.setMediaItem(mediaItem)
        player!!.prepare()
        updateNavigationFlags()
    }

    /**
     * 设置播放列表（多曲模式）
     *
     * @param tracks 路径列表
     * @param startIndex 起始播放索引
     * @param titles 元数据标题列表（与 tracks 等长，可选）
     */
    fun setPlaylist(
        tracks: List<String>,
        startIndex: Int = 0,
        titles: List<String?> = emptyList(),
    ) {
        if (tracks.isEmpty()) return
        ensurePlayer()
        val items = tracks.mapIndexed { i, path ->
            buildMediaItem(path, titles.getOrNull(i), null)
        }
        player!!.setMediaItems(items, startIndex.coerceIn(0, items.lastIndex), 0L)
        player!!.prepare()
        updateNavigationFlags()
    }

    /**
     * 切换原唱/伴奏
     *
     * 切换时保持当前位置（毫秒），实现无缝切轨。
     * 若无可用伴奏路径，则忽略本次切换。
     */
    fun toggleTrack() {
        val instrumental = pendingInstrumentalPath ?: return
        val currentPos = player?.currentPosition ?: 0L
        val wasPlaying = _isPlaying.value

        val newPath = if (_trackMode.value == TrackMode.ORIGINAL) {
            instrumental
        } else {
            currentTrackPath ?: return
        }

        ensurePlayer()
        val mediaItem = buildMediaItem(newPath, currentTitle, currentArtist)
        player!!.setMediaItem(mediaItem)
        player!!.seekTo(currentPos)
        player!!.prepare()
        if (wasPlaying) player!!.play()

        _trackMode.value = if (_trackMode.value == TrackMode.ORIGINAL) {
            TrackMode.INSTRUMENTAL
        } else {
            TrackMode.ORIGINAL
        }
    }

    /** 设置为原唱音轨 */
    fun setOriginalTrack() {
        if (_trackMode.value != TrackMode.ORIGINAL) toggleTrack()
    }

    /** 设置为伴奏音轨 */
    fun setInstrumentalTrack() {
        if (_trackMode.value != TrackMode.INSTRUMENTAL && pendingInstrumentalPath != null) {
            toggleTrack()
        }
    }

    fun play() {
        ensurePlayer()
        player?.play()
    }

    fun pause() {
        player?.pause()
    }

    /** 切换播放/暂停状态 */
    fun togglePlayPause() {
        if (_isPlaying.value) pause() else play()
    }

    fun stop() {
        player?.stop()
    }

    /**
     * 跳转到指定位置
     * @param positionMs 目标位置（毫秒），自动 clamp 到 [0, duration]
     */
    fun seekTo(positionMs: Long) {
        val duration = _durationMs.value
        val pos = if (duration > 0) {
            positionMs.coerceIn(0L, duration)
        } else {
            positionMs.coerceAtLeast(0L)
        }
        player?.seekTo(pos)
        _currentPositionMs.value = pos
    }

    /** 相对当前位置跳转（前进/后退） */
    fun seekBy(deltaMs: Long) {
        val target = (player?.currentPosition ?: 0L) + deltaMs
        seekTo(target.coerceAtLeast(0L))
    }

    /** 后退 10 秒 */
    fun rewind10s() = seekBy(-10_000L)

    /** 前进 30 秒 */
    fun forward30s() = seekBy(30_000L)

    fun next() {
        if (player?.hasNextMediaItem() == true) player?.seekToNextMediaItem()
    }

    fun previous() {
        if (player?.hasPreviousMediaItem() == true) player?.seekToPreviousMediaItem()
    }

    fun setPlaybackRate(rate: Float) {
        val r = rate.coerceIn(0.25f, 4.0f)
        _playbackRate.value = r
        player?.setPlaybackSpeed(r)
    }

    /**
     * 设置 A-B 循环
     * @param aMs A 点时间戳（毫秒）
     * @param bMs B 点时间戳（毫秒），需大于 aMs
     */
    fun setAbLoop(aMs: Long, bMs: Long) {
        if (aMs >= bMs) return
        _abLoop.value = aMs to bMs
    }

    /** 清除 A-B 循环 */
    fun clearAbLoop() {
        _abLoop.value = null
    }

    /**
     * 同步获取当前播放位置（毫秒）
     * 供 LyricSyncEngine 高频轮询调用，避免 StateFlow 采样延迟
     */
    fun currentPositionMs(): Long = player?.currentPosition?.coerceAtLeast(0L) ?: 0L

    fun release() {
        stopProgressTick()
        player?.release()
        player = null
    }

    private fun ensurePlayer() {
        if (player == null) {
            player = ExoPlayer.Builder(context)
                .build()
                .also { it.addListener(listener) }
        }
    }

    private fun startProgressTick() {
        stopProgressTick()
        progressJob = scope.launch {
            while (isActive) {
                val pos = currentPositionMs()
                _currentPositionMs.value = pos

                // A-B 循环检测：超过 B 点则回到 A 点
                _abLoop.value?.let { (a, b) ->
                    if (pos >= b) {
                        player?.seekTo(a)
                    }
                }

                delay(TICK_INTERVAL_MS)
            }
        }
    }

    private fun stopProgressTick() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun updateNavigationFlags() {
        _hasNext.value = player?.hasNextMediaItem() == true
        _hasPrevious.value = player?.hasPreviousMediaItem() == true
        _currentMediaIndex.value = player?.currentMediaItemIndex ?: 0
    }

    private fun buildMediaItem(path: String, title: String?, artist: String?): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .build()
        return MediaItem.Builder()
            .setUri(path)
            .setMediaMetadata(metadata)
            .build()
    }

    /** 音轨类型 */
    enum class TrackMode { ORIGINAL, INSTRUMENTAL }

    companion object {
        // 引用歌词同步引擎的 30ms 频率
        // 与 com.lyrecho.app.core.lyric.LyricSyncEngine.TICK_INTERVAL_MS 保持一致
        private const val TICK_INTERVAL_MS = 30L
    }
}
