package com.lyrecho.app.core.lyric

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * 歌词同步引擎
 *
 * 核心机制：
 * 1. 以 30ms 频率轮询播放进度（由 [positionProvider] 同步返回）
 * 2. 二分查找当前行 [LyricBinarySearch.findActiveIndex]
 * 3. 仅当 index 变化时更新 [StateFlow]，避免 UI 重复重组
 * 4. A-B 循环边界检测：进度 >= endMs 时回调 [onLoopBack]
 *
 * 性能要点（对应 design-spec.md §6.2.1）：
 * - 30ms ≈ 33fps，足够流畅且不过度
 * - 二分查找 O(log n)
 * - 通过 StateFlow 区分值变化，Compose 仅在 index 变化时重组
 *
 * 用法：
 * ```
 * val engine = LyricSyncEngine(scope, positionProvider = { player.currentPositionMs })
 * engine.bind(lyrics)
 * engine.start()
 * engine.activeIndex.collect { ... }
 * ```
 */
class LyricSyncEngine(
    private val scope: CoroutineScope,
    private val positionProvider: () -> Long,
    private val onLoopBack: (() -> Unit)? = null,
) {
    private val _activeIndex = MutableStateFlow(-1)
    val activeIndex: StateFlow<Int> = _activeIndex.asStateFlow()

    private val _abLoop = MutableStateFlow<AbLoop?>(null)
    val abLoop: StateFlow<AbLoop?> = _abLoop.asStateFlow()

    private var lyrics: List<LyricLine> = emptyList()
    private var tickJob: Job? = null

    /** 绑定歌词行 */
    fun bind(lyrics: List<LyricLine>) {
        this.lyrics = lyrics
        _activeIndex.value = if (lyrics.isEmpty()) -1 else 0
    }

    /** 启动 30ms 轮询 */
    fun start() {
        stop()
        tickJob = scope.launch {
            while (isActive) {
                tick()
                delay(TICK_INTERVAL_MS)
            }
        }
    }

    /** 停止轮询 */
    fun stop() {
        tickJob?.cancel()
        tickJob = null
    }

    /** 设置 A-B 循环边界；传入 null 关闭循环 */
    fun setAbLoop(startMs: Long, endMs: Long) {
        require(endMs > startMs) { "endMs 必须 > startMs" }
        _abLoop.value = AbLoop(startMs, endMs)
    }

    fun clearAbLoop() {
        _abLoop.value = null
    }

    private fun tick() {
        if (lyrics.isEmpty()) return
        val position = positionProvider()

        // A-B 循环边界检测
        _abLoop.value?.let { loop ->
            if (position >= loop.endMs) {
                onLoopBack?.invoke()
                return
            }
        }

        val newIndex = LyricBinarySearch.findActiveIndex(lyrics, position)
        if (newIndex != _activeIndex.value && newIndex >= 0) {
            _activeIndex.value = newIndex
        }
    }

    /** 单次强制刷新（暂停状态下也可用） */
    fun refresh() {
        tick()
    }

    data class AbLoop(val startMs: Long, val endMs: Long)

    companion object {
        /** 30ms 进度回调频率（PRD §模块二） */
        const val TICK_INTERVAL_MS = 30L
    }
}
