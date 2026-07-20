package com.lyrecho.app.core.audio

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.RandomAccessFile

/**
 * 麦克风录音器：直接写入 WAV 文件
 * 迁移自 RN 工程 react-native-audio-recorder-player 的录音功能
 *
 * 配置：
 * - 44.1kHz 采样率
 * - 16-bit PCM
 * - 单声道
 *
 * 用法：
 * ```
 * val recorder = AudioRecordWav()
 * recorder.start(File(filesDir, "recordings/rec_xxx.wav"))
 * // ... 录音中 ...
 * val durationMs = recorder.stop()
 * ```
 */
class AudioRecordWav {

    private var audioRecord: AudioRecord? = null
    private var outputFile: File? = null
    private var outputRaf: RandomAccessFile? = null
    private var recordJob: Job? = null
    private var startTimeMs: Long = 0L
    private var totalBytes: Long = 0L

    private val sampleRate = SAMPLE_RATE
    private val channelConfig = AudioFormat.CHANNEL_IN_MONO
    private val audioFormat = AudioFormat.ENCODING_PCM_16BIT

    /** 录音状态 */
    @Volatile
    var isRecording: Boolean = false
        private set

    /**
     * 启动录音
     * @param output 输出 WAV 文件路径
     * @return true 启动成功
     */
    fun start(output: File): Boolean {
        if (isRecording) {
            Log.w(TAG, "已经在录音中，忽略重复 start")
            return false
        }

        // 确保目录存在
        output.parentFile?.mkdirs()

        val minBuf = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
        if (minBuf <= 0) {
            Log.e(TAG, "getMinBufferSize 失败: $minBuf")
            return false
        }
        val bufferSize = minBuf * 2

        @Suppress("MissingPermission")
        val record = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            channelConfig,
            audioFormat,
            bufferSize
        )

        if (record.state != AudioRecord.STATE_INITIALIZED) {
            Log.e(TAG, "AudioRecord 初始化失败")
            record.release()
            return false
        }

        audioRecord = record
        outputFile = output
        totalBytes = 0L
        startTimeMs = System.currentTimeMillis()

        // 先写入占位 WAV 头，录音结束后回填长度
        outputRaf = RandomAccessFile(output, "rw").apply {
            write(WavHeader.create(sampleRate, 1, 16, 0).toBytes())
        }

        record.startRecording()
        isRecording = true
        return true
    }

    /**
     * 在指定协程作用域中轮询读取麦克风数据
     * 使用 16-bit PCM 缓冲，每次读 1024 帧 = 2048 字节
     */
    fun startPolling(scope: CoroutineScope) {
        val record = audioRecord ?: return
        val raf = outputRaf ?: return
        val buffer = ShortArray(1024)

        recordJob = scope.launch {
            while (isActive && isRecording) {
                val read = record.read(buffer, 0, buffer.size)
                if (read > 0) {
                    // ShortArray -> ByteArray（小端序）
                    val bytes = ByteArray(read * 2)
                    for (i in 0 until read) {
                        val v = buffer[i]
                        bytes[i * 2] = (v.toInt() and 0xFF).toByte()
                        bytes[i * 2 + 1] = ((v.toInt() shr 8) and 0xFF).toByte()
                    }
                    raf.write(bytes)
                    totalBytes += bytes.size
                }
            }
        }
    }

    /**
     * 停止录音并回填 WAV 头长度字段
     * @return 录音时长（毫秒）
     */
    fun stop(): Long {
        if (!isRecording) return 0L

        isRecording = false
        recordJob?.cancel()
        recordJob = null

        val durationMs = System.currentTimeMillis() - startTimeMs

        try {
            audioRecord?.stop()
        } catch (e: IllegalStateException) {
            Log.w(TAG, "AudioRecord.stop 异常", e)
        }

        // 回填 data size 与 riff size
        try {
            val raf = outputRaf
            if (raf != null) {
                val dataSize = totalBytes
                raf.seek(4)
                raf.writeInt(Integer.reverseBytes(36 + dataSize.toInt()))
                raf.seek(40)
                raf.writeInt(Integer.reverseBytes(dataSize.toInt()))
                raf.close()
            }
        } catch (e: Exception) {
            Log.e(TAG, "回填 WAV 头失败", e)
        }

        audioRecord?.release()
        audioRecord = null
        outputRaf = null
        outputFile = null
        totalBytes = 0L
        return durationMs
    }

    fun cancel() {
        if (!isRecording) return
        stop()
        // 删除未完成文件
        outputFile?.takeIf { it.exists() }?.delete()
    }

    companion object {
        private const val TAG = "AudioRecordWav"
        const val SAMPLE_RATE = 44_100
    }
}
