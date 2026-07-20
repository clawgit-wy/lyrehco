package com.lyrecho.app.data.fs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * [SongPackageScanner] 集成测试
 *
 * 使用临时目录模拟 Download/LyrEcho/ 结构，验证三种扫描模式。
 * 通过 [SongPackageScanner.scanRoot] 直接调用，绕过 Android Environment API。
 *
 * 覆盖：
 * - 模式 A：歌曲包目录（含 meta.json + original.mp3 + lyrics.lrc）
 * - 模式 A 变体：歌曲包目录 + instrumental.mp3
 * - 模式 B：散文件 mp3 + 同名 lrc
 * - 模式 C：嵌套子目录（artist/song.mp3）
 * - 无 mp3 的目录被忽略
 * - 隐藏目录被忽略
 * - 同名文件去重
 * - 与 LrcLoader 端到端集成
 */
class SongPackageScannerTest {

    @get:Rule
    val tmpFolder = TemporaryFolder()

    private lateinit var root: File

    @Before
    fun setup() {
        root = tmpFolder.newFolder("LyrEcho")
    }

    @Test
    fun `mode A scans package folder with meta json`() {
        val pkgDir = File(root, "lemon_tree").apply { mkdirs() }
        File(pkgDir, "meta.json").writeText("""
            {"title":"Lemon Tree","artist":"Fool's Garden","album":"Dish of the Day","year":1995}
        """.trimIndent())
        File(pkgDir, "original.mp3").writeText("fake audio")
        File(pkgDir, "lyrics.lrc").writeText("[00:00.00]Hello\n[00:04.00]World")

        val scanner = SongPackageScanner()
        val packages = scanner.scanRoot(root)

        assertEquals(1, packages.size)
        val pkg = packages[0]
        assertEquals("lemon_tree", pkg.folderName)
        assertEquals("Lemon Tree", pkg.meta?.title)
        assertEquals("Fool's Garden", pkg.meta?.artist)
        assertEquals(1995, pkg.meta?.year)
        assertTrue(pkg.hasOriginal)
        assertTrue(pkg.hasLyrics)
        assertNotNull(pkg.originalPath)
        assertTrue(pkg.originalPath!!.endsWith("original.mp3"))
        assertTrue(pkg.lyricsPath!!.endsWith("lyrics.lrc"))
    }

    @Test
    fun `mode A with instrumental track`() {
        val pkgDir = File(root, "song_with_inst").apply { mkdirs() }
        File(pkgDir, "original.mp3").writeText("orig")
        File(pkgDir, "instrumental.mp3").writeText("inst")
        File(pkgDir, "lyrics.lrc").writeText("[00:00.00]lyrics")

        val packages = SongPackageScanner().scanRoot(root)

        assertEquals(1, packages.size)
        val pkg = packages[0]
        assertTrue(pkg.hasOriginal)
        assertTrue(pkg.hasInstrumental)
        assertTrue(pkg.hasLyrics)
        assertTrue(pkg.instrumentalPath!!.endsWith("instrumental.mp3"))
    }

    @Test
    fun `mode B scans loose mp3 with matching lrc`() {
        File(root, "lemon_tree.mp3").writeText("audio")
        File(root, "lemon_tree.lrc").writeText("[00:00.00]lyrics")

        val packages = SongPackageScanner().scanRoot(root)

        assertEquals(1, packages.size)
        val pkg = packages[0]
        assertEquals("lemon_tree", pkg.folderName)
        assertTrue(pkg.hasOriginal)
        assertTrue(pkg.hasLyrics)
        assertTrue(pkg.originalPath!!.endsWith("lemon_tree.mp3"))
        assertTrue(pkg.lyricsPath!!.endsWith("lemon_tree.lrc"))
    }

    @Test
    fun `mode B loose mp3 without lrc still included`() {
        File(root, "song.mp3").writeText("audio")

        val packages = SongPackageScanner().scanRoot(root)

        assertEquals(1, packages.size)
        assertTrue(packages[0].hasOriginal)
        assertEquals(false, packages[0].hasLyrics)
        assertNull(packages[0].lyricsPath)
    }

    @Test
    fun `mode C scans nested subdirectory with multiple mp3s`() {
        // 多 mp3 子目录（无 meta.json、无 original.mp3 命名约定）
        // 模式 A 应跳过此目录，由模式 C 逐文件处理
        val artistDir = File(root, "Beatles").apply { mkdirs() }
        File(artistDir, "hey_jude.mp3").writeText("audio1")
        File(artistDir, "hey_jude.lrc").writeText("[00:00.00]hey jude")
        File(artistDir, "let_it_be.mp3").writeText("audio2")
        File(artistDir, "let_it_be.lrc").writeText("[00:00.00]let it be")

        val packages = SongPackageScanner().scanRoot(root)

        assertEquals(2, packages.size)
        val folderNames = packages.map { it.folderName }.toSet()
        assertTrue("hey_jude" in folderNames)
        assertTrue("let_it_be" in folderNames)
        packages.forEach { pkg ->
            assertTrue(pkg.hasOriginal)
            assertTrue(pkg.hasLyrics)
        }
    }

    @Test
    fun `single mp3 subdirectory uses folder name as package id`() {
        // 单 mp3 子目录由模式 A 处理，folderName = 目录名
        val artistDir = File(root, "Beatles").apply { mkdirs() }
        File(artistDir, "hey_jude.mp3").writeText("audio")
        File(artistDir, "hey_jude.lrc").writeText("[00:00.00]lyrics")

        val packages = SongPackageScanner().scanRoot(root)

        assertEquals(1, packages.size)
        val pkg = packages[0]
        assertEquals("Beatles", pkg.folderName)
        assertTrue(pkg.hasOriginal)
        assertTrue(pkg.hasLyrics)
    }

    @Test
    fun `directory without mp3 is ignored`() {
        val pkgDir = File(root, "empty_pkg").apply { mkdirs() }
        File(pkgDir, "meta.json").writeText("""{"title":"Empty"}""")
        File(pkgDir, "lyrics.lrc").writeText("[00:00.00]lyrics")

        val packages = SongPackageScanner().scanRoot(root)
        assertTrue(packages.isEmpty())
    }

    @Test
    fun `hidden directories are skipped`() {
        val hiddenDir = File(root, ".hidden").apply { mkdirs() }
        File(hiddenDir, "song.mp3").writeText("audio")

        val packages = SongPackageScanner().scanRoot(root)
        assertTrue(packages.isEmpty())
    }

    @Test
    fun `multiple packages scanned in one call`() {
        // 包 1：完整包
        val pkg1 = File(root, "song_a").apply { mkdirs() }
        File(pkg1, "meta.json").writeText("""{"title":"Song A","artist":"Artist A"}""")
        File(pkg1, "original.mp3").writeText("a")
        File(pkg1, "lyrics.lrc").writeText("[00:00.00]a")

        // 包 2：散文件
        File(root, "song_b.mp3").writeText("b")
        File(root, "song_b.lrc").writeText("[00:00.00]b")

        val packages = SongPackageScanner().scanRoot(root)

        assertEquals(2, packages.size)
        val titles = packages.map { it.meta?.title ?: it.folderName }.toSet()
        assertTrue("Song A" in titles)
        assertTrue("song_b" in titles)
    }

    @Test
    fun `nonexistent root returns empty`() {
        val scanner = SongPackageScanner()
        val packages = scanner.scanRoot(File("/tmp/__nonexistent_root__"))
        assertTrue(packages.isEmpty())
    }

    @Test
    fun `file as root returns empty`() {
        val file = tmpFolder.newFile("not_a_dir.txt")
        val packages = SongPackageScanner().scanRoot(file)
        assertTrue(packages.isEmpty())
    }

    @Test
    fun `package folder without meta json uses folder name as title`() {
        val pkgDir = File(root, "unknown_song").apply { mkdirs() }
        File(pkgDir, "original.mp3").writeText("audio")

        val packages = SongPackageScanner().scanRoot(root)

        assertEquals(1, packages.size)
        val pkg = packages[0]
        assertEquals("unknown_song", pkg.folderName)
        assertEquals(null, pkg.meta)
    }

    @Test
    fun `multi mp3 folder without naming convention handled by mode C`() {
        // 无 original.mp3 命名约定的多 mp3 文件夹，模式 A 跳过，由模式 C 逐文件处理
        val pkgDir = File(root, "loose_pkg").apply { mkdirs() }
        File(pkgDir, "track1.mp3").writeText("audio1")
        File(pkgDir, "track2.mp3").writeText("audio2")

        val packages = SongPackageScanner().scanRoot(root)

        // 模式 C 应返回 2 个包（每个 mp3 一个包），folderName 取 mp3 文件名
        assertEquals(2, packages.size)
        val folderNames = packages.map { it.folderName }.toSet()
        assertTrue("track1" in folderNames)
        assertTrue("track2" in folderNames)
        packages.forEach { pkg ->
            assertTrue(pkg.hasOriginal)
        }
    }

    @Test
    fun `deduplication when same mp3 found via multiple paths`() {
        // 在子目录中放 original.mp3，模式 A 和模式 C 都会扫描到
        val pkgDir = File(root, "song_pkg").apply { mkdirs() }
        File(pkgDir, "original.mp3").writeText("audio")
        File(pkgDir, "lyrics.lrc").writeText("[00:00.00]a")

        // 模式 A 扫描 song_pkg/，模式 C 也扫描 song_pkg/ 下的 mp3
        // 但模式 A 已识别为包目录，模式 C 不应重复添加（因为 deduplication by originalPath）
        val packages = SongPackageScanner().scanRoot(root)

        assertEquals(1, packages.size)
    }

    @Test
    fun `integration with LrcLoader parses lyrics`() {
        val pkgDir = File(root, "lemon_tree").apply { mkdirs() }
        File(pkgDir, "original.mp3").writeText("audio")
        val lrcFile = File(pkgDir, "lyrics.lrc")
        lrcFile.writeText("""
            [ti:Lemon Tree]
            [00:00.00]Hello
            [00:04.00]World
        """.trimIndent())

        val packages = SongPackageScanner().scanRoot(root)
        val pkg = packages[0]

        // 通过 LrcLoader 加载扫描到的 lrc 文件
        val parsed = com.lyrecho.app.core.lyric.LrcLoader.load(pkg.lyricsPath)
        assertEquals("Lemon Tree", parsed.meta.title)
        assertEquals(2, parsed.lines.size)
        assertEquals(0L, parsed.lines[0].timeMs)
        assertEquals("Hello", parsed.lines[0].text)
        assertEquals(4_000L, parsed.lines[1].timeMs)
    }

    @Test
    fun `end to end scan link parse pipeline`() {
        // 端到端：扫描器 → 文件关联 → LRC 解析 → 二分查找
        val pkgDir = File(root, "lemon_tree").apply { mkdirs() }
        File(pkgDir, "meta.json").writeText("""{"title":"Lemon Tree","artist":"Fool's Garden"}""")
        File(pkgDir, "original.mp3").writeText("audio")
        File(pkgDir, "lyrics.lrc").writeText("""
            [ti:Lemon Tree]
            [00:00.00]First line
            [00:04.00]Second line
            [00:08.00]Third line
        """.trimIndent())

        // 1. 扫描
        val packages = SongPackageScanner().scanRoot(root)
        assertEquals(1, packages.size)

        // 2. 加载歌词
        val pkg = packages[0]
        val parsed = com.lyrecho.app.core.lyric.LrcLoader.load(pkg.lyricsPath)
        assertEquals(3, parsed.lines.size)

        // 3. 二分查找当前行
        val index = com.lyrecho.app.core.lyric.LyricBinarySearch.findActiveIndex(parsed.lines, 5_000L)
        assertEquals(1, index)
        assertEquals("Second line", parsed.lines[index].text)

        // 4. 验证 0ms 处于第一行
        val index0 = com.lyrecho.app.core.lyric.LyricBinarySearch.findActiveIndex(parsed.lines, 0L)
        assertEquals(0, index0)
        assertEquals("First line", parsed.lines[index0].text)
    }
}
