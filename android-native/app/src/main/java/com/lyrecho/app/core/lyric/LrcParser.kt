package com.lyrecho.app.core.lyric

/**
 * LRC 歌词解析器
 * 迁移自 RN 工程 src/utils/lrcParser.ts
 *
 * 支持：
 * - 标准时间戳 [mm:ss.xx] / [mm:ss.xxx] / [mm:ss:xx]
 * - 元数据行 [ti:xxx] [ar:xxx] [al:xxx] [by:xxx] [offset:xxx]
 * - 同行多时间戳：[00:01.00][00:15.00] 同一句歌词
 * - 全局 offset 偏移修正
 */
object LrcParser {

    /** 匹配单个时间戳 */
    private val TIME_REGEX =
        Regex("""\[(\d{1,2}):(\d{1,2})(?:[.:](\d{1,3}))?\]""")

    /** 匹配元数据行 */
    private val META_REGEX =
        Regex("""\[(ti|ar|al|by|offset|re|ve):(.*)]""", RegexOption.IGNORE_CASE)

    /**
     * 解析 LRC 字符串
     * @param content LRC 原文
     * @return 解析结果（含元数据与歌词行；行已按时间升序排序、index 已重写）
     */
    fun parse(content: String): ParsedLrc {
        val metaBuilder = LrcMetaBuilder()
        val lines = mutableListOf<LyricLine>()

        content.split(Regex("""\r?\n""")).forEach { rawLine ->
            if (rawLine.isBlank()) return@forEach

            // 元数据
            META_REGEX.find(rawLine)?.let { m ->
                val key = m.groupValues[1].lowercase()
                val value = m.groupValues[2].trim()
                metaBuilder.set(key, value)
                return@forEach
            }

            // 同行多时间戳
            val matches = TIME_REGEX.findAll(rawLine).toList()
            if (matches.isEmpty()) return@forEach

            // 取最后一个时间戳 ] 之后的内容作为歌词文本
            val lastMatch = matches.last()
            val text = rawLine.substring(lastMatch.range.last + 1).trim()

            matches.forEach { tm ->
                val min = tm.groupValues[1].toLong()
                val sec = tm.groupValues[2].toLong()
                val msStr = tm.groupValues[3].ifEmpty { "0" }
                val ms = msStr.padEnd(3, '0').toLong()
                val timeMs = min * 60_000L + sec * 1000L + ms
                lines.add(LyricLine(timeMs = timeMs, text = text, index = -1))
            }
        }

        // 排序 + 重写 index
        lines.sortBy { it.timeMs }
        val indexed = lines.mapIndexed { i, l -> l.copy(index = i) }

        // 应用全局偏移
        val offset = metaBuilder.build().offset
        val finalLines = if (offset != 0L) {
            indexed.map { it.copy(timeMs = maxOf(0L, it.timeMs + offset)) }
        } else {
            indexed
        }

        return ParsedLrc(meta = metaBuilder.build(), lines = finalLines)
    }

    /**
     * 生成 LRC 字符串（测试用）
     */
    fun generate(lines: List<Pair<Long, String>>): String =
        lines.joinToString("\n") { (timeMs, text) ->
            val m = timeMs / 60_000
            val s = (timeMs % 60_000) / 1000
            val ms = timeMs % 1000
            "[%02d:%02d.%03d]%s".format(m, s, ms, text)
        }

    private class LrcMetaBuilder {
        private var title: String? = null
        private var artist: String? = null
        private var album: String? = null
        private var by: String? = null
        private var offset: Long = 0L

        fun set(key: String, value: String) {
            when (key) {
                "ti" -> title = value
                "ar" -> artist = value
                "al" -> album = value
                "by" -> by = value
                "offset" -> offset = value.toLongOrNull() ?: 0L
            }
        }

        fun build() = LrcMeta(title, artist, album, by, offset)
    }
}
