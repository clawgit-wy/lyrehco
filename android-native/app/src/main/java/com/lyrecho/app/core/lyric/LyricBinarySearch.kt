package com.lyrecho.app.core.lyric

/**
 * 二分查找：在 LyricLine 数组中定位当前播放行
 * 迁移自 RN 工程 src/utils/binarySearch.ts
 *
 * 时间复杂度 O(log n)，500 行歌词仅需 9 次比较
 */
object LyricBinarySearch {

    /**
     * 返回时间戳 <= [positionMs] 的最后一行的 index
     * - 若歌词数组为空，返回 -1
     * - 若 positionMs 早于第一行，返回 0（第一行作为当前行）
     */
    fun findActiveIndex(lyrics: List<LyricLine>, positionMs: Long): Int {
        if (lyrics.isEmpty()) return -1
        if (positionMs < lyrics[0].timeMs) return 0

        var lo = 0
        var hi = lyrics.lastIndex
        var ans = 0
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (lyrics[mid].timeMs <= positionMs) {
                ans = mid
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }
        return ans
    }

    /**
     * 获取指定行的结束时间
     * - 最后一行返回 [Long.MAX_VALUE]
     * - 越界返回 [Long.MAX_VALUE]
     */
    fun getLineEndTime(lyrics: List<LyricLine>, index: Int): Long {
        if (index < 0 || index >= lyrics.size) return Long.MAX_VALUE
        if (index == lyrics.lastIndex) return Long.MAX_VALUE
        return lyrics[index + 1].timeMs
    }
}
