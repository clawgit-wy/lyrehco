package com.lyrecho.app.data.fs

import java.io.File

/**
 * 歌曲文件关联器
 *
 * 职责：在 mp3 音频文件与 lrc 歌词文件之间建立匹配关系。
 *
 * 匹配规则（按优先级）：
 * 1. 同名匹配：`foo.mp3` ↔ `foo.lrc`
 * 2. 同目录下唯一 lrc 匹配：若目录中只有一个 lrc 文件，则与该 mp3 关联
 * 3. 元数据匹配：若 mp3 与 lrc 在同一目录且文件名前缀（首单词）相同
 *
 * 设计为无状态纯函数，便于单元测试。
 */
object SongFileLinker {

    /**
     * 在指定目录中为 [mp3File] 查找匹配的 lrc 文件
     *
     * @param mp3File 待关联的 mp3 文件
     * @param searchDir 搜索目录（一般为 mp3 所在目录）
     * @return 匹配到的 lrc 文件，或 null
     */
    fun findMatchingLrc(mp3File: File, searchDir: File): File? {
        if (!searchDir.isDirectory) return null
        val lrcFiles = searchDir.listFiles { f ->
            f.isFile && f.extension.equals("lrc", ignoreCase = true)
        }?.toList() ?: return null
        if (lrcFiles.isEmpty()) return null

        // 规则 1：同名匹配（最严格）
        val mp3Base = mp3File.nameWithoutExtension
        lrcFiles.firstOrNull { lrc ->
            lrc.nameWithoutExtension.equals(mp3Base, ignoreCase = true)
        }?.let { return it }

        // 规则 2：目录中只有 1 个 lrc 时直接关联
        if (lrcFiles.size == 1) return lrcFiles.first()

        // 规则 3：文件名前缀首单词匹配
        val mp3FirstToken = mp3Base.split(Regex("[_\\-\\s.]"))
            .firstOrNull { it.isNotBlank() }
            ?.lowercase()
        if (mp3FirstToken != null && mp3FirstToken.length >= 2) {
            lrcFiles.firstOrNull { lrc ->
                val lrcFirstToken = lrc.nameWithoutExtension
                    .split(Regex("[_\\-\\s.]"))
                    .firstOrNull { it.isNotBlank() }
                    ?.lowercase()
                lrcFirstToken == mp3FirstToken
            }?.let { return it }
        }

        return null
    }

    /**
     * 在指定目录中为 [mp3File] 查找匹配的伴奏 mp3 文件
     *
     * 匹配规则：
     * 1. 同名 + instrumental 后缀：`foo.mp3` ↔ `foo_instrumental.mp3` / `foo.instrumental.mp3`
     * 2. instrumental 前缀：`foo.mp3` ↔ `instrumental.mp3` / `instrumental_foo.mp3`
     *
     * @param mp3File 原唱 mp3 文件
     * @param searchDir 搜索目录
     * @return 匹配到的伴奏文件，或 null
     */
    fun findMatchingInstrumental(mp3File: File, searchDir: File): File? {
        if (!searchDir.isDirectory) return null
        val mp3Base = mp3File.nameWithoutExtension
        val candidates = searchDir.listFiles { f ->
            f.isFile && f.extension.equals("mp3", ignoreCase = true) &&
                !f.name.equals(mp3File.name, ignoreCase = true)
        }?.toList() ?: return null

        // 规则 1：foo + instrumental 后缀（允许分隔符 _ - . 或无分隔符）
        val instrumentalKeywords = listOf(
            "${mp3Base}_instrumental",
            "${mp3Base}.instrumental",
            "${mp3Base}-instrumental",
            "${mp3Base}instrumental",
        )
        candidates.firstOrNull { c ->
            instrumentalKeywords.any { c.nameWithoutExtension.equals(it, ignoreCase = true) }
        }?.let { return it }

        // 规则 2：纯 instrumental.mp3
        candidates.firstOrNull { c ->
            c.nameWithoutExtension.equals("instrumental", ignoreCase = true)
        }?.let { return it }

        // 规则 3：instrumental + foo 前缀
        candidates.firstOrNull { c ->
            c.nameWithoutExtension.lowercase().startsWith("instrumental") &&
                c.nameWithoutExtension.lowercase().contains(mp3Base.lowercase())
        }?.let { return it }

        return null
    }
}
