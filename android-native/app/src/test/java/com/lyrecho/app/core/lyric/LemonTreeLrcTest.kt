package com.lyrecho.app.core.lyric

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lemon Tree 歌曲测试用例
 *
 * 使用 Fool's Garden - Lemon Tree 的真实 LRC 歌词验证
 * 核心功能：解析、元数据、二分查找、边界条件
 */
class LemonTreeLrcTest {

    /** Lemon Tree 完整 LRC 歌词 */
    private val lemonTreeLrc = """
[ti:Lemon Tree]
[ar:Fool's Garden]
[al:Dish of the Day]
[by:LyrEcho Test]
[offset:0]
[00:00.00]I'm sitting here in a boring room
[00:04.00]It's just another rainy Sunday afternoon
[00:08.00]I'm wasting my time, I got nothing to do
[00:12.00]I'm hanging around, I'm waiting for you
[00:16.00]But nothing ever happens, and I wonder
[00:24.00]I'm driving around in my car
[00:28.00]I'm driving too fast, I'm driving too far
[00:32.00]I'd like to change my point of view
[00:36.00]I feel so lonely, I'm waiting for you
[00:40.00]But nothing ever happens, and I wonder
[00:48.00]I wonder how, I wonder why
[00:52.00]Yesterday you told me 'bout the blue blue sky
[00:56.00]And all that I can see is just a yellow lemon tree
[01:04.00]I'm turning my head up and down
[01:08.00]I'm turning, turning, turning, turning, turning around
[01:12.00]And all that I can see is just another lemon tree
[01:20.00]Sing! Dap-dadada-dadada-dadadap-dadada
[01:28.00]Da-dadada-dadada-dadadap-dadada
[01:36.00]I'm sitting here, I miss the power
[01:40.00]I'd like to go out taking a shower
[01:44.00]But there's a heavy cloud inside my head
[01:48.00]I feel so tired, put myself into bed
[01:52.00]Where nothing ever happens, and I wonder
[02:00.00]Isolation is not good for me
[02:04.00]Isolation, I don't want to sit on a lemon tree
[02:12.00]I'm stepping around in a desert of joy
[02:16.00]Maybe anyhow I'll get another toy
[02:20.00]And everything will happen, and you'll wonder
[02:28.00]I wonder how, I wonder why
[02:32.00]Yesterday you told me 'bout the blue blue sky
[02:36.00]And all that I can see is just a yellow lemon tree
    """.trimIndent()

    private val parsed = LrcParser.parse(lemonTreeLrc)

    @Test
    fun `lemon tree parses all lyric lines`() {
        assertTrue("Should parse at least 26 lines, got ${parsed.lines.size}", parsed.lines.size >= 26)
    }

    @Test
    fun `lemon tree metadata extracted correctly`() {
        assertEquals("Lemon Tree", parsed.meta.title)
        assertEquals("Fool's Garden", parsed.meta.artist)
        assertEquals("Dish of the Day", parsed.meta.album)
        assertEquals("LyrEcho Test", parsed.meta.by)
    }

    @Test
    fun `first line starts at zero milliseconds`() {
        assertEquals(0L, parsed.lines[0].timeMs)
        assertEquals("I'm sitting here in a boring room", parsed.lines[0].text)
    }

    @Test
    fun `second line at four seconds`() {
        assertEquals(4_000L, parsed.lines[1].timeMs)
        assertTrue(parsed.lines[1].text.contains("rainy Sunday"))
    }

    @Test
    fun `lemon tree refrain contains yellow lemon tree`() {
        // "And all that I can see is just a yellow lemon tree" 在 56 秒
        val line = parsed.lines.find { it.timeMs == 56_000L }
        assertNotNull(line)
        assertTrue(line!!.text.contains("yellow lemon tree"))
    }

    @Test
    fun `binary search finds correct line at 56000ms`() {
        val index = LyricBinarySearch.findActiveIndex(parsed.lines, 56_000L)
        // 找到包含 "yellow lemon tree" 的行
        assertTrue(parsed.lines[index].text.contains("yellow lemon tree"))
    }

    @Test
    fun `binary search finds turning head line at 64000ms`() {
        val index = LyricBinarySearch.findActiveIndex(parsed.lines, 64_000L)
        assertTrue("Expected 'turning my head', got: ${parsed.lines[index].text}",
            parsed.lines[index].text.contains("turning my head"))
    }

    @Test
    fun `binary search at gap between lines returns previous`() {
        // 41000ms 在 40s 行和 48s 行之间，应返回 40s 对应的行
        val index = LyricBinarySearch.findActiveIndex(parsed.lines, 41_000L)
        assertTrue(parsed.lines[index].text.contains("nothing ever happens"))
    }

    @Test
    fun `binary search before first line returns zero`() {
        val index = LyricBinarySearch.findActiveIndex(parsed.lines, -100L)
        assertEquals(0, index)
    }

    @Test
    fun `binary search after last line returns last index`() {
        val index = LyricBinarySearch.findActiveIndex(parsed.lines, 999_999L)
        assertEquals(parsed.lines.lastIndex, index)
    }

    @Test
    fun `all lines have valid indices`() {
        parsed.lines.forEachIndexed { i, line ->
            assertEquals(i, line.index)
        }
    }

    @Test
    fun `lines are sorted by time ascending`() {
        for (i in 1 until parsed.lines.size) {
            assertTrue(
                "Line $i time ${parsed.lines[i].timeMs} should be >= line ${i-1} time ${parsed.lines[i-1].timeMs}",
                parsed.lines[i].timeMs >= parsed.lines[i - 1].timeMs
            )
        }
    }

    @Test
    fun `getLineEndTime returns next line time`() {
        // 第 0 行结束时间 = 第 1 行开始时间
        assertEquals(4_000L, LyricBinarySearch.getLineEndTime(parsed.lines, 0))
    }

    @Test
    fun `lemon tree total duration at least 156 seconds`() {
        val lastLine = parsed.lines.last()
        assertTrue("Last line should be >= 156s, got ${lastLine.timeMs}", lastLine.timeMs >= 156_000L)
    }
}
