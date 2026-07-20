package com.lyrecho.app.core.ffmpeg

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * FFmpeg 混音执行器
 *
 * 现状（M0 阶段）：使用命令行 ffmpeg（如果设备有）作为过渡实现
 * 目标（M3 阶段）：JNI 调用自编译的 libavformat/libavcodec/libavfilter 静态库
 *                 对应 build_ffmpeg_android.sh 交叉编译脚本
 *
 * 风险与降级（对应 user-flows.md F09）：
 * - 混音失败时保留原始 user_voice.wav
 * - 返回码非 0 时抛出 [MixdownException]，UI 层提示并引导重试
 */
class FfmpegMixdown {

    /**
     * 执行混音
     * @return 输出文件对象（成功时存在）
     * @throws MixdownException 混音失败
     */
    suspend fun mixdown(opts: MixdownOptions): File = withContext(Dispatchers.IO) {
        val output = File(opts.outputPath)
        output.parentFile?.mkdirs()

        // 删除可能存在的旧输出
        if (output.exists()) output.delete()

        val args = MixdownCommand.buildArgs(opts)
        Log.i(TAG, "FFmpeg 命令: ffmpeg ${args.joinToString(" ")}")

        // 校验输入文件存在
        val instrumental = File(opts.instrumentalPath)
        val vocal = File(opts.vocalPath)
        if (!instrumental.exists()) {
            throw MixdownException("伴奏文件不存在: ${opts.instrumentalPath}", -1)
        }
        if (!vocal.exists()) {
            throw MixdownException("人声文件不存在: ${opts.vocalPath}", -1)
        }

        val exitCode = executeNative(args)
        if (exitCode != 0 || !output.exists()) {
            // 混音失败时保留原始 WAV（对应 user-flows.md F09）
            throw MixdownException(
                "FFmpeg 执行失败，返回码=$exitCode",
                exitCode
            )
        }
        Log.i(TAG, "FFmpeg 混音成功: ${output.absolutePath} (${output.length()} bytes)")
        output
    }

    /**
     * 原生执行入口
     *
     * TODO（M3 阶段）：
     * 1. 通过 JNI 调用自编译的 libav* 静态库
     * 2. 仅暴露 mixdown 一个函数，避免完整 ffmpeg 命令行
     * 3. JNI 签名示例：
     *    external fun nativeMixdown(
     *        instrumental: String,
     *        vocal: String,
     *        offsetSec: Float,
     *        output: String
     *    ): Int
     *
     * 当前实现：调用系统 ffmpeg（若设备存在），用于联调
     */
    private fun executeNative(args: List<String>): Int {
        return try {
            val process = ProcessBuilder()
                .command(buildList {
                    add("ffmpeg")
                    addAll(args)
                })
                .redirectErrorStream(true)
                .start()

            // 读取输出避免管道阻塞
            val output = process.inputStream.bufferedReader().readText()
            if (output.isNotBlank()) {
                Log.d(TAG, "FFmpeg 输出:\n$output")
            }
            process.waitFor()
        } catch (e: Exception) {
            Log.e(TAG, "ffmpeg 命令不存在或执行失败", e)
            // 返回非 0 表示失败，UI 层走降级路径
            -2
        }
    }

    companion object {
        private const val TAG = "FfmpegMixdown"
    }
}

/** 混音失败异常 */
class MixdownException(
    message: String,
    val exitCode: Int,
) : RuntimeException(message)
