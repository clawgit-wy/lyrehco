package com.lyrecho.app.core.lyric

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * LRC 解析器单元测试
 *
 * 覆盖：
 * - 标准时间戳
 * - 元数据行
 * - 同行多时间戳
 * - 全局 offset
 * - 空字符串
 */
class LrcParserTest {

    @Test
    fun `parse standard timestamps`() {
        val lrc = """
            [00:01.00]Hello
            [00:03.50]World
            [01:00.00]End
        """.trimIndent()

        val parsed = LrcParser.parse(lrc)

        assertEquals(3, parsed.lines.size)
        assertEquals(1_000L, parsed.lines[0].timeMs)
        assertEquals(3_500L, parsed.lines[1].timeMs)
        assertEquals(60_000L, parsed.lines[2].timeMs)
        assertEquals("Hello", parsed.lines[0].text)
        assertEquals(0, parsed.lines[0].index)
        assertEquals(2, parsed.lines[2].index)
    }

    @Test
    fun `parse metadata`() {
        val lrc = """
            [ti:Song Title]
            [ar:Artist]
            [al:Album]
            [offset:500]
            [00:01.00]Hello
        """.trimIndent()

        val parsed = LrcParser.parse(lrc)

        assertEquals("Song Title", parsed.meta.title)
        assertEquals("Artist", parsed.meta.artist)
        assertEquals("Album", parsed.meta.album)
        assertEquals(500L, parsed.meta.offset)
        // offset 应用：1_000 + 500 = 1_500
        assertEquals(1_500L, parsed.lines[0].timeMs)
    }

    @Test
    fun `parse multiple timestamps in one line`() {
        val lrc = "[00:01.00][00:15.00]Same text"

        val parsed = LrcParser.parse(lrc)

        assertEquals(2, parsed.lines.size)
        assertEquals(1_000L, parsed.lines[0].timeMs)
        assertEquals(15_000L, parsed.lines[1].timeMs)
        assertEquals("Same text", parsed.lines[0].text)
        assertEquals("Same text", parsed.lines[1].text)
    }

    @Test
    fun `parse milliseconds with 3 digits`() {
        val lrc = "[00:01.123]Test"

        val parsed = LrcParser.parse(lrc)

        assertEquals(1_123L, parsed.lines[0].timeMs)
    }

    @Test
    fun `parse colon separator for milliseconds`() {
        // [mm:ss:xx] 格式
        val lrc = "[00:01:50]Test"

        val parsed = LrcParser.parse(lrc)

        assertEquals(1_500L, parsed.lines[0].timeMs)
    }

    @Test
    fun `parse empty string returns empty lines`() {
        val parsed = LrcParser.parse("")
        assertTrue(parsed.lines.isEmpty())
        assertNull(parsed.meta.title)
    }

    @Test
    fun `parse blank lines and whitespace are handled`() {
        val lrc = """

            [00:01.00]First

            [00:02.00]Second

        """.trimIndent()

        val parsed = LrcParser.parse(lrc)
        assertEquals(2, parsed.lines.size)
    }

    @Test
    fun `parse lines are sorted by time`() {
        val lrc = """
            [00:05.00]Fifth
            [00:01.00]First
            [00:03.00]Third
        """.trimIndent()

        val parsed = LrcParser.parse(lrc)

        assertEquals(1_000L, parsed.lines[0].timeMs)
        assertEquals(3_000L, parsed.lines[1].timeMs)
        assertEquals(5_000L, parsed.lines[2].timeMs)
    }

    @Test
    fun `generate produces valid format`() {
        val generated = LrcParser.generate(listOf(
            1_500L to "Hello",
            3_000L to "World",
        ))
        assertTrue(generated.contains("[00:01.500]Hello"))
        assertTrue(generated.contains("[00:03.000]World"))
    }

    @Test
    fun `offset negative is applied`() {
        val lrc = """
            [offset:-500]
            [00:01.00]Hello
        """.trimIndent()

        val parsed = LrcParser.parse(lrc)

        // 1_000 + (-500) = 500, 不被 maxOf(0) 截断
        assertEquals(500L, parsed.lines[0].timeMs)
    }

    @Test
    fun `offset clamps to zero when negative exceeds time`() {
        val lrc = """
            [offset:-2000]
            [00:01.00]Hello
        """.trimIndent()

        val parsed = LrcParser.parse(lrc)

        // 1_000 + (-2_000) = -1_000, 截断为 0
        assertEquals(0L, parsed.lines[0].timeMs)
    }
}
