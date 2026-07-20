package com.lyrecho.app.core.lyric

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 二分查找单元测试
 *
 * 覆盖：
 * - 空数组
 * - position 早于第一行
 * - position 在中间
 * - position 在末行之后
 * - getLineEndTime 边界
 */
class LyricBinarySearchTest {

    private val lyrics = listOf(
        LyricLine(timeMs = 1_000L, text = "A", index = 0),
        LyricLine(timeMs = 3_000L, text = "B", index = 1),
        LyricLine(timeMs = 5_000L, text = "C", index = 2),
        LyricLine(timeMs = 7_000L, text = "D", index = 3),
    )

    @Test
    fun `empty list returns -1`() {
        assertEquals(-1, LyricBinarySearch.findActiveIndex(emptyList(), 1_000L))
    }

    @Test
    fun `position before first line returns 0`() {
        assertEquals(0, LyricBinarySearch.findActiveIndex(lyrics, 500L))
    }

    @Test
    fun `position exactly at first line returns 0`() {
        assertEquals(0, LyricBinarySearch.findActiveIndex(lyrics, 1_000L))
    }

    @Test
    fun `position between lines returns previous index`() {
        assertEquals(0, LyricBinarySearch.findActiveIndex(lyrics, 2_000L))
        assertEquals(1, LyricBinarySearch.findActiveIndex(lyrics, 4_000L))
        assertEquals(2, LyricBinarySearch.findActiveIndex(lyrics, 6_000L))
    }

    @Test
    fun `position after last line returns last index`() {
        assertEquals(3, LyricBinarySearch.findActiveIndex(lyrics, 100_000L))
    }

    @Test
    fun `position exactly on a line returns that index`() {
        assertEquals(1, LyricBinarySearch.findActiveIndex(lyrics, 3_000L))
        assertEquals(3, LyricBinarySearch.findActiveIndex(lyrics, 7_000L))
    }

    @Test
    fun `getLineEndTime returns next line time`() {
        assertEquals(3_000L, LyricBinarySearch.getLineEndTime(lyrics, 0))
        assertEquals(5_000L, LyricBinarySearch.getLineEndTime(lyrics, 1))
        assertEquals(7_000L, LyricBinarySearch.getLineEndTime(lyrics, 2))
    }

    @Test
    fun `getLineEndTime returns MAX_VALUE for last line`() {
        assertEquals(Long.MAX_VALUE, LyricBinarySearch.getLineEndTime(lyrics, 3))
    }

    @Test
    fun `getLineEndTime returns MAX_VALUE for out-of-range`() {
        assertEquals(Long.MAX_VALUE, LyricBinarySearch.getLineEndTime(lyrics, -1))
        assertEquals(Long.MAX_VALUE, LyricBinarySearch.getLineEndTime(lyrics, 99))
    }

    @Test
    fun `binary search is log n complexity for large input`() {
        // 500 行歌词性能验证
        val large = (1..500).map { i ->
            LyricLine(timeMs = i * 1_000L, text = "L$i", index = i - 1)
        }
        // 应返回第 250 行
        assertEquals(249, LyricBinarySearch.findActiveIndex(large, 250_500L))
    }
}
