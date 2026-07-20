package com.lyrecho.app.core.lyric

/**
 * 单行歌词
 * @param timeMs 该行起始时间戳（毫秒）
 * @param text   歌词文本
 * @param index  在解析结果数组中的索引
 */
data class LyricLine(
    val timeMs: Long,
    val text: String,
    val index: Int,
)

/**
 * LRC 元数据
 */
data class LrcMeta(
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val by: String? = null,
    /** 全局偏移（毫秒），正值延后、负值提前 */
    val offset: Long = 0L,
)

/**
 * LRC 解析结果
 */
data class ParsedLrc(
    val meta: LrcMeta,
    val lines: List<LyricLine>,
)
