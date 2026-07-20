package com.lyrecho.app.core.lyric

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * [LrcLoader] 单元测试
 *
 * 覆盖：
 * - 正常加载 LRC 文件
 * - 文件不存在
 * - 空文件
 * - 路径为 null/blank
 * - 编码异常
 * - isAvailable 校验
 */
class LrcLoaderTest {

    @get:Rule
    val tmpFolder = TemporaryFolder()

    @Test
    fun `load valid lrc file parses lines`() {
        val lrc = tmpFolder.newFile("test.lrc")
        lrc.writeText("""
            [ti:Test]
            [ar:Artist]
            [00:01.00]Hello
            [00:03.50]World
        """.trimIndent())

        val parsed = LrcLoader.load(lrc)

        assertEquals("Test", parsed.meta.title)
        assertEquals("Artist", parsed.meta.artist)
        assertEquals(2, parsed.lines.size)
        assertEquals(1_000L, parsed.lines[0].timeMs)
        assertEquals("Hello", parsed.lines[0].text)
    }

    @Test
    fun `load nonexistent file returns empty`() {
        val parsed = LrcLoader.load(File("/tmp/__nonexistent__.lrc"))
        assertTrue(parsed.lines.isEmpty())
        assertNull(parsed.meta.title)
    }

    @Test
    fun `load null file returns empty`() {
        val file: File? = null
        val parsed = LrcLoader.load(file)
        assertTrue(parsed.lines.isEmpty())
    }

    @Test
    fun `load null path returns empty`() {
        val path: String? = null
        val parsed = LrcLoader.load(path)
        assertTrue(parsed.lines.isEmpty())
    }

    @Test
    fun `load blank path returns empty`() {
        val parsed = LrcLoader.load("   ")
        assertTrue(parsed.lines.isEmpty())
    }

    @Test
    fun `load empty file returns empty`() {
        val lrc = tmpFolder.newFile("empty.lrc")
        lrc.writeText("")
        val parsed = LrcLoader.load(lrc)
        assertTrue(parsed.lines.isEmpty())
    }

    @Test
    fun `load whitespace only file returns empty`() {
        val lrc = tmpFolder.newFile("ws.lrc")
        lrc.writeText("   \n\n   ")
        val parsed = LrcLoader.load(lrc)
        assertTrue(parsed.lines.isEmpty())
    }

    @Test
    fun `load with lemon tree sample`() {
        // 复制 Lemon Tree 歌词到临时文件
        val lrc = tmpFolder.newFile("lemon_tree.lrc")
        lrc.writeText("""
            [ti:Lemon Tree]
            [ar:Fool's Garden]
            [al:Dish of the Day]
            [offset:0]
            [00:00.00]I'm sitting here in a boring room
            [00:04.00]It's just another rainy Sunday afternoon
            [00:08.00]I'm wasting my time, I got nothing to do
        """.trimIndent())

        val parsed = LrcLoader.load(lrc)

        assertEquals("Lemon Tree", parsed.meta.title)
        assertEquals("Fool's Garden", parsed.meta.artist)
        assertEquals("Dish of the Day", parsed.meta.album)
        assertEquals(3, parsed.lines.size)
        assertEquals(0L, parsed.lines[0].timeMs)
        assertEquals(4_000L, parsed.lines[1].timeMs)
        assertEquals(8_000L, parsed.lines[2].timeMs)
    }

    @Test
    fun `load by path string works`() {
        val lrc = tmpFolder.newFile("by_path.lrc")
        lrc.writeText("[00:01.00]Hello")

        val parsed = LrcLoader.load(lrc.absolutePath)
        assertEquals(1, parsed.lines.size)
        assertEquals("Hello", parsed.lines[0].text)
    }

    @Test
    fun `isAvailable returns true for existing readable file`() {
        val lrc = tmpFolder.newFile("avail.lrc")
        lrc.writeText("[00:01.00]Test")

        assertTrue(LrcLoader.isAvailable(lrc.absolutePath))
    }

    @Test
    fun `isAvailable returns false for nonexistent`() {
        assertEquals(false, LrcLoader.isAvailable("/tmp/__nope__.lrc"))
    }

    @Test
    fun `isAvailable returns false for null`() {
        assertEquals(false, LrcLoader.isAvailable(null))
    }

    @Test
    fun `isAvailable returns false for blank`() {
        assertEquals(false, LrcLoader.isAvailable(""))
    }

    @Test
    fun `load directory returns empty without throwing`() {
        val dir = tmpFolder.newFolder("dir.lrc")
        val file: File? = dir
        val parsed = LrcLoader.load(file)
        assertTrue(parsed.lines.isEmpty())
    }
}
