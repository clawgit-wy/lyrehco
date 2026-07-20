package com.lyrecho.app.core.lyric

import java.io.File

/**
 * LRC 文件加载器
 *
 * 职责：从磁盘读取 .lrc 文件并解析为 [ParsedLrc]。
 *
 * 与 [LrcParser] 分离的原因：
 * - [LrcParser] 只处理字符串解析（纯函数，可单元测试，无 IO 依赖）
 * - [LrcLoader] 处理文件 IO（读取、异常处理、空文件降级）
 *
 * 用法：
 * ```
 * val parsed = LrcLoader.load(File("/sdcard/Download/LyrEcho/lemon_tree/lyrics.lrc"))
 * parsed.lines.forEach { println("${it.timeMs} ${it.text}") }
 * ```
 */
object LrcLoader {

    /**
     * 读取并解析 LRC 文件
     *
     * @param lrcFile lrc 文件，若不存在或为空返回空 [ParsedLrc]
     * @return 解析结果（永不返回 null）
     */
    fun load(lrcFile: File?): ParsedLrc {
        if (lrcFile == null || !lrcFile.exists() || !lrcFile.isFile) return emptyParsed()
        return try {
            val text = lrcFile.readText(Charsets.UTF_8)
            if (text.isBlank()) return emptyParsed()
            LrcParser.parse(text)
        } catch (e: Exception) {
            // IO 异常或编码异常时返回空，避免崩溃
            emptyParsed()
        }
    }

    /**
     * 读取并解析 LRC 文件
     *
     * @param lrcPath lrc 文件路径
     * @return 解析结果
     */
    fun load(lrcPath: String?): ParsedLrc {
        if (lrcPath.isNullOrBlank()) return emptyParsed()
        return load(File(lrcPath))
    }

    /**
     * 校验 lrc 文件是否存在且可读
     */
    fun isAvailable(lrcPath: String?): Boolean {
        if (lrcPath.isNullOrBlank()) return false
        val f = File(lrcPath)
        return f.exists() && f.isFile && f.canRead()
    }

    /** 返回一个空的解析结果 */
    private fun emptyParsed(): ParsedLrc =
        ParsedLrc(meta = LrcMeta(), lines = emptyList())
}
