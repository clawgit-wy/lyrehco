package com.lyrecho.app.data.fs

import android.content.Context
import android.os.Environment
import android.util.Log
import java.io.File

/**
 * 歌曲包扫描器
 *
 * 支持两种扫描模式：
 *
 * 模式 A — 歌曲包目录（PRD §模块一规范）：
 *   Download/LyrEcho/
 *   ├── SongA/
 *   │   ├── meta.json           (可选，标题/艺术家/专辑)
 *   │   ├── original.mp3        (原唱)
 *   │   ├── instrumental.mp3    (伴奏，可选)
 *   │   └── lyrics.lrc          (歌词)
 *   ├── SongB/
 *   └── ...
 *
 * 模式 B — 散文件模式（自动关联）：
 *   Download/LyrEcho/
 *   ├── lemon_tree.mp3          (原唱)
 *   ├── lemon_tree.lrc          (歌词，通过 [SongFileLinker] 同名匹配)
 *   ├── hey_jude.mp3
 *   └── hey_jude.lrc
 *
 * 兼容 dsg spark：
 * - 若 Download/LyrEcho/ 不可读（教育管控），降级到 App 私有目录
 *   external-files-dir/LyrEcho/
 *
 * 扫描策略：
 * - 顶层子目录：每个目录视为一个歌曲包（模式 A）
 * - 顶层 .mp3 文件：通过文件名匹配同目录下的 .lrc 文件（模式 B）
 * - 同时支持递归扫描（最多 2 层深度），避免遗漏嵌套文件
 */
class SongPackageScanner(private val context: Context? = null) {

    /**
     * 扫描结果：一个可识别的歌曲单元
     *
     * @param folderName 用于 SongEntity 主键的标识（folder 名或 mp3 文件名）
     * @param folderPath 歌曲所在目录路径
     * @param meta 元数据（若有 meta.json）
     * @param originalPath 原唱 mp3 路径
     * @param instrumentalPath 伴奏 mp3 路径（可选）
     * @param lyricsPath 歌词 lrc 路径（可选）
     */
    data class SongPackage(
        val folderName: String,
        val folderPath: String,
        val meta: SongMeta? = null,
        val originalPath: String? = null,
        val instrumentalPath: String? = null,
        val lyricsPath: String? = null,
    ) {
        /** 是否含原唱音轨 */
        val hasOriginal: Boolean get() = originalPath != null
        /** 是否含伴奏音轨 */
        val hasInstrumental: Boolean get() = instrumentalPath != null
        /** 是否含歌词 */
        val hasLyrics: Boolean get() = lyricsPath != null
    }

    data class SongMeta(
        val title: String,
        val artist: String? = null,
        val album: String? = null,
        val year: Int? = null,
    )

    /**
     * 扫描默认根目录下的所有歌曲包与散文件
     *
     * @return 歌曲包列表（已过滤掉无原唱且无伴奏的目录）
     */
    fun scan(): List<SongPackage> {
        val root = findReadableRoot() ?: return emptyList()
        return scanRoot(root)
    }

    /**
     * 扫描指定根目录下的所有歌曲包与散文件
     *
     * 抽取为独立公开方法以便单元测试时绕过 Android Environment API。
     *
     * @param root 扫描根目录（必须存在且为目录）
     * @return 歌曲包列表
     */
    fun scanRoot(root: File): List<SongPackage> {
        if (!root.exists() || !root.isDirectory) return emptyList()

        val results = mutableListOf<SongPackage>()
        val processedDirs = mutableSetOf<File>()

        // 模式 A：扫描子目录（识别为歌曲包的目录会被记录，避免模式 C 重复扫描）
        root.listFiles { f -> f.isDirectory && !f.name.startsWith(".") }
            ?.forEach { folder ->
                parsePackage(folder)?.let {
                    results.add(it)
                    processedDirs.add(folder)
                }
            }

        // 模式 B：扫描根目录下的散落 mp3 文件
        root.listFiles { f -> f.isFile && f.extension.equals("mp3", ignoreCase = true) }
            ?.forEach { mp3File -> parseLooseMp3(mp3File, root)?.let(results::add) }

        // 模式 C：递归扫描一层（Download/LyrEcho/artist/song.mp3）
        // 跳过已被模式 A 识别为歌曲包的子目录
        root.listFiles { f -> f.isDirectory && !f.name.startsWith(".") }
            ?.forEach { subDir ->
                if (subDir in processedDirs) return@forEach
                subDir.listFiles { f -> f.isFile && f.extension.equals("mp3", ignoreCase = true) }
                    ?.forEach { mp3File -> parseLooseMp3(mp3File, subDir)?.let(results::add) }
            }

        // 去重：同一 originalPath 只保留第一条
        return results
            .filter { it.hasOriginal || it.hasInstrumental }
            .distinctBy { it.originalPath ?: it.instrumentalPath }
    }

    /** 优先用公共 Download 目录，不可读时降级到 App 私有目录 */
    private fun findReadableRoot(): File? {
        val publicRoot = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "LyrEcho"
        )
        Log.i(
            TAG,
            "findReadableRoot: publicRoot=${publicRoot.absolutePath}, " +
                "exists=${publicRoot.exists()}, canRead=${publicRoot.canRead()}"
        )
        if (publicRoot.exists() && publicRoot.canRead()) return publicRoot

        // 降级到 App 私有外部目录（仅当 context 可用时）
        val ctx = context ?: return null
        val privateRoot = File(ctx.getExternalFilesDir(Environment.DIRECTORY_MUSIC), "LyrEcho")
        if (!privateRoot.exists()) privateRoot.mkdirs()
        Log.i(TAG, "findReadableRoot: fallback to privateRoot=${privateRoot.absolutePath}")
        return privateRoot
    }

    /**
     * 解析歌曲包目录（模式 A）
     *
     * 识别规则（必须满足以下任一条件才视为歌曲包，否则交给模式 C 处理）：
     * - 含 meta.json
     * - 含 `original.mp3` 或 `instrumental.mp3` 命名约定的文件
     * - 目录中只有 1 个 mp3 文件（单曲文件夹）
     *
     * 多 mp3 文件夹（如 `Beatles/` 下有多首歌曲）应交给模式 C 逐文件处理。
     */
    private fun parsePackage(folder: File): SongPackage? {
        val files = folder.listFiles().orEmpty()
        if (files.isEmpty()) return null

        val meta = files.firstOrNull { it.name.equals("meta.json", ignoreCase = true) }
            ?.let { parseMeta(it) }

        val mp3Files = files.filter {
            it.isFile && it.extension.equals("mp3", ignoreCase = true)
        }
        if (mp3Files.isEmpty()) return null

        // 判断是否为歌曲包：含 meta.json 或 含约定命名 或 只有 1 个 mp3
        val hasConvention = mp3Files.any {
            it.nameWithoutExtension.equals("original", ignoreCase = true) ||
                it.nameWithoutExtension.equals("instrumental", ignoreCase = true)
        }
        val isSingleMp3Folder = mp3Files.size == 1
        if (meta == null && !hasConvention && !isSingleMp3Folder) {
            // 多 mp3 文件夹且无元数据：交给模式 C 逐文件处理
            return null
        }

        val originalPath = mp3Files.firstOrNull {
            it.nameWithoutExtension.equals("original", ignoreCase = true)
        }?.absolutePath ?: mp3Files.first().absolutePath

        val instrumentalPath = mp3Files.firstOrNull {
            it.nameWithoutExtension.equals("instrumental", ignoreCase = true)
        }?.absolutePath

        // 若无显式 instrumental.mp3，尝试通过文件名匹配
        val instrumentalFinal = instrumentalPath ?: run {
            val originalFile = File(originalPath)
            SongFileLinker.findMatchingInstrumental(originalFile, folder)?.absolutePath
        }

        val lyricsPath = files.firstOrNull {
            it.isFile && it.extension.equals("lrc", ignoreCase = true)
        }?.absolutePath ?: run {
            val originalFile = File(originalPath)
            SongFileLinker.findMatchingLrc(originalFile, folder)?.absolutePath
        }

        return SongPackage(
            folderName = folder.name,
            folderPath = folder.absolutePath,
            meta = meta,
            originalPath = originalPath,
            instrumentalPath = instrumentalFinal,
            lyricsPath = lyricsPath,
        )
    }

    /**
     * 解析散文件 mp3（模式 B/C）
     * - 通过 [SongFileLinker] 在同目录查找匹配的 lrc
     * - folderName 取 mp3 文件名（去扩展名）
     */
    private fun parseLooseMp3(mp3File: File, searchDir: File): SongPackage? {
        if (!mp3File.isFile) return null

        val lyricsPath = SongFileLinker.findMatchingLrc(mp3File, searchDir)?.absolutePath
        val instrumentalPath = SongFileLinker.findMatchingInstrumental(mp3File, searchDir)?.absolutePath

        return SongPackage(
            folderName = mp3File.nameWithoutExtension,
            folderPath = searchDir.absolutePath,
            meta = null,
            originalPath = mp3File.absolutePath,
            instrumentalPath = instrumentalPath,
            lyricsPath = lyricsPath,
        )
    }

    private fun parseMeta(file: File): SongMeta? {
        return try {
            val text = file.readText()
            // 简易解析（避免引入 org.json）
            val title = extractField(text, "title") ?: file.parentFile?.name ?: return null
            SongMeta(
                title = title,
                artist = extractField(text, "artist"),
                album = extractField(text, "album"),
                year = extractField(text, "year")?.toIntOrNull(),
            )
        } catch (e: Exception) {
            null
        }
    }

    /** 提取 JSON 字段值，支持字符串与数字类型 */
    private fun extractField(json: String, field: String): String? {
        // 匹配 "field": "value" 或 "field": 1234
        val regex = Regex("\"$field\"\\s*:\\s*(?:\"([^\"]+)\"|(-?\\d+))")
        val match = regex.find(json) ?: return null
        return match.groupValues[1].ifEmpty { match.groupValues[2] }
    }

    companion object {
        private const val TAG = "LyrEcho/Scanner"
    }
}
