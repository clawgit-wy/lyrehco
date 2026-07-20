package com.lyrecho.app.data.fs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * [SongFileLinker] 单元测试
 *
 * 覆盖：
 * - 同名匹配（foo.mp3 ↔ foo.lrc）
 * - 唯一 lrc 匹配（目录中只有一个 lrc）
 * - 前缀匹配（lemon_tree.mp3 ↔ lemon.lrc）
 * - 无匹配场景
 * - 伴奏匹配规则
 */
class SongFileLinkerTest {

    @get:Rule
    val tmpFolder = TemporaryFolder()

    @Test
    fun `same name matches lrc`() {
        val dir = tmpFolder.newFolder("lemon_tree")
        val mp3 = File(dir, "lemon_tree.mp3").apply { createNewFile() }
        val lrc = File(dir, "lemon_tree.lrc").apply { createNewFile() }

        val matched = SongFileLinker.findMatchingLrc(mp3, dir)
        assertEquals(lrc.absolutePath, matched?.absolutePath)
    }

    @Test
    fun `same name matches case insensitive`() {
        val dir = tmpFolder.newFolder("case")
        val mp3 = File(dir, "Song.MP3").apply { createNewFile() }
        val expectedLrc = File(dir, "song.LRC").apply { createNewFile() }

        val matched = SongFileLinker.findMatchingLrc(mp3, dir)
        assertNotNull(matched)
        assertEquals(expectedLrc.name, matched!!.name)
    }

    @Test
    fun `single lrc in directory matches any mp3`() {
        val dir = tmpFolder.newFolder("single_lrc")
        val mp3 = File(dir, "track.mp3").apply { createNewFile() }
        val lrc = File(dir, "lyrics.lrc").apply { createNewFile() }

        val matched = SongFileLinker.findMatchingLrc(mp3, dir)
        assertEquals(lrc.absolutePath, matched?.absolutePath)
    }

    @Test
    fun `multiple lrc with different names no match`() {
        val dir = tmpFolder.newFolder("multi_lrc")
        val mp3 = File(dir, "alpha.mp3").apply { createNewFile() }
        File(dir, "beta.lrc").apply { createNewFile() }
        File(dir, "gamma.lrc").apply { createNewFile() }

        val matched = SongFileLinker.findMatchingLrc(mp3, dir)
        assertNull(matched)
    }

    @Test
    fun `prefix token matches`() {
        val dir = tmpFolder.newFolder("prefix")
        // 文件名首单词匹配：lemon_tree ↔ lemon
        val mp3 = File(dir, "lemon_tree.mp3").apply { createNewFile() }
        val lrc = File(dir, "lemon.lrc").apply { createNewFile() }
        File(dir, "other.lrc").apply { createNewFile() }

        val matched = SongFileLinker.findMatchingLrc(mp3, dir)
        assertEquals(lrc.absolutePath, matched?.absolutePath)
    }

    @Test
    fun `no lrc in directory returns null`() {
        val dir = tmpFolder.newFolder("empty")
        val mp3 = File(dir, "song.mp3").apply { createNewFile() }

        val matched = SongFileLinker.findMatchingLrc(mp3, dir)
        assertNull(matched)
    }

    @Test
    fun `nonexistent search dir returns null`() {
        val mp3 = File("/tmp/nonexistent.mp3")
        val dir = File("/tmp/nonexistent_dir")
        assertNull(SongFileLinker.findMatchingLrc(mp3, dir))
    }

    @Test
    fun `instrumental matches by suffix underscore`() {
        val dir = tmpFolder.newFolder("inst")
        val mp3 = File(dir, "lemon_tree.mp3").apply { createNewFile() }
        val inst = File(dir, "lemon_tree_instrumental.mp3").apply { createNewFile() }

        val matched = SongFileLinker.findMatchingInstrumental(mp3, dir)
        assertEquals(inst.absolutePath, matched?.absolutePath)
    }

    @Test
    fun `instrumental matches by suffix dash`() {
        val dir = tmpFolder.newFolder("inst2")
        val mp3 = File(dir, "lemon_tree.mp3").apply { createNewFile() }
        val inst = File(dir, "lemon_tree-instrumental.mp3").apply { createNewFile() }

        val matched = SongFileLinker.findMatchingInstrumental(mp3, dir)
        assertEquals(inst.absolutePath, matched?.absolutePath)
    }

    @Test
    fun `instrumental matches by bare name`() {
        val dir = tmpFolder.newFolder("inst3")
        val mp3 = File(dir, "lemon_tree.mp3").apply { createNewFile() }
        val inst = File(dir, "instrumental.mp3").apply { createNewFile() }

        val matched = SongFileLinker.findMatchingInstrumental(mp3, dir)
        assertEquals(inst.absolutePath, matched?.absolutePath)
    }

    @Test
    fun `instrumental no match when only original exists`() {
        val dir = tmpFolder.newFolder("inst4")
        val mp3 = File(dir, "lemon_tree.mp3").apply { createNewFile() }

        val matched = SongFileLinker.findMatchingInstrumental(mp3, dir)
        assertNull(matched)
    }

    @Test
    fun `instrumental skips self`() {
        val dir = tmpFolder.newFolder("inst5")
        val mp3 = File(dir, "instrumental.mp3").apply { createNewFile() }

        // 不应该把自身识别为伴奏
        val matched = SongFileLinker.findMatchingInstrumental(mp3, dir)
        assertNull(matched)
    }
}
