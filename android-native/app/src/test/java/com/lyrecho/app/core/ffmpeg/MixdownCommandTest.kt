package com.lyrecho.app.core.ffmpeg

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FFmpeg 命令构建器单元测试
 *
 * 覆盖：
 * - 命令模板完整性
 * - 延迟补偿正负值
 * - 文件名生成唯一性
 */
class MixdownCommandTest {

    @Test
    fun `build args with positive delay`() {
        val opts = MixdownOptions(
            instrumentalPath = "/a/instrumental.mp3",
            vocalPath = "/b/vocal.wav",
            outputPath = "/c/output.mp3",
            delayMs = 500f,
        )

        val args = MixdownCommand.buildArgs(opts)

        assertEquals("-y", args[0])
        assertEquals("-i", args[1])
        assertEquals("/a/instrumental.mp3", args[2])
        assertEquals("-itsoffset", args[3])
        assertEquals("0.500", args[4])
        assertEquals("-i", args[5])
        assertEquals("/b/vocal.wav", args[6])
        assertEquals("-filter_complex", args[7])
        assertEquals("amix=inputs=2:duration=first", args[8])
        assertEquals("/c/output.mp3", args[9])
    }

    @Test
    fun `build args with negative delay`() {
        val opts = MixdownOptions(
            instrumentalPath = "/a/inst.mp3",
            vocalPath = "/b/voc.wav",
            outputPath = "/c/out.mp3",
            delayMs = -300f,
        )

        val args = MixdownCommand.buildArgs(opts)

        // -300 / 1000 = -0.300
        assertEquals("-0.300", args[4])
    }

    @Test
    fun `build args with zero delay`() {
        val opts = MixdownOptions(
            instrumentalPath = "/a/inst.mp3",
            vocalPath = "/b/voc.wav",
            outputPath = "/c/out.mp3",
            delayMs = 0f,
        )

        val args = MixdownCommand.buildArgs(opts)
        assertEquals("0.000", args[4])
    }

    @Test
    fun `build args preserves spaces in paths`() {
        val opts = MixdownOptions(
            instrumentalPath = "/a/path with space/inst.mp3",
            vocalPath = "/b/another path/voc.wav",
            outputPath = "/c/out.mp3",
            delayMs = 100f,
        )

        val args = MixdownCommand.buildArgs(opts)

        // 数组形式保留原始路径，不做转义
        assertEquals("/a/path with space/inst.mp3", args[2])
        assertEquals("/b/another path/voc.wav", args[6])
    }

    @Test
    fun `build args has exactly 10 elements`() {
        val opts = MixdownOptions(
            instrumentalPath = "/a/i.mp3",
            vocalPath = "/b/v.wav",
            outputPath = "/c/o.mp3",
            delayMs = 0f,
        )

        val args = MixdownCommand.buildArgs(opts)
        assertEquals(10, args.size)
    }

    @Test
    fun `generate work filename returns id and mp3`() {
        val (id, filename) = MixdownCommand.generateWorkFilename()

        assertTrue(id.startsWith("work_"))
        assertTrue(filename.endsWith(".mp3"))
        assertEquals("$id.mp3", filename)
    }

    @Test
    fun `generate recording filename includes song and line`() {
        val (id, filename) = MixdownCommand.generateRecordingFilename("song_123", 5)

        assertTrue(id.contains("song_123"))
        assertTrue(id.contains("_5_"))
        assertTrue(filename.endsWith(".wav"))
    }

    @Test
    fun `generate recording filename is unique across calls`() {
        val (id1, _) = MixdownCommand.generateRecordingFilename("s", 1)
        // 确保时间戳不同（极少情况下同毫秒，但极少见）
        Thread.sleep(2)
        val (id2, _) = MixdownCommand.generateRecordingFilename("s", 1)

        assertTrue("两次调用 id 不应相同", id1 != id2)
    }
}
