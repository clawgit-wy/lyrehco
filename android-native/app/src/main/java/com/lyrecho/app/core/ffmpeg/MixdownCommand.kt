package com.lyrecho.app.core.ffmpeg

/**
 * FFmpeg 混音命令构建器
 * 迁移自 RN 工程 src/utils/ffmpeg.ts
 *
 * 命令模板（对应 PRD §模块四）：
 *   ffmpeg -y -i instrumental.mp3 -itsoffset [sec] -i user_voice.wav \
 *     -filter_complex "amix=inputs=2:duration=first" output_work.mp3
 *
 * 说明：
 * - delayMs > 0：人声延后；< 0：人声提前
 * - -itsoffset 接受秒（支持小数）
 */
data class MixdownOptions(
    val instrumentalPath: String,
    val vocalPath: String,
    val outputPath: String,
    /** 延迟补偿（毫秒） */
    val delayMs: Float,
)

object MixdownCommand {

    /**
     * 构建单条 FFmpeg 命令的参数列表
     *
     * 注意：返回数组形式而非空格分隔的字符串，
     * 避免 JNI 侧需要再次处理路径空格转义
     */
    fun buildArgs(opts: MixdownOptions): List<String> {
        val offsetSec = "%.3f".format(opts.delayMs / 1000f)
        return listOf(
            "-y",
            "-i", opts.instrumentalPath,
            "-itsoffset", offsetSec,
            "-i", opts.vocalPath,
            "-filter_complex", "amix=inputs=2:duration=first",
            opts.outputPath,
        )
    }

    /** 生成作品文件名 */
    fun generateWorkFilename(): Pair<String, String> {
        val id = "work_${System.currentTimeMillis()}"
        return id to "$id.mp3"
    }

    /** 生成录音文件名 */
    fun generateRecordingFilename(songId: String, lineIndex: Int): Pair<String, String> {
        val id = "rec_${songId}_${lineIndex}_${System.currentTimeMillis()}"
        return id to "$id.wav"
    }
}
