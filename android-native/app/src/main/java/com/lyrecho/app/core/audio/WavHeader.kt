package com.lyrecho.app.core.audio

/**
 * WAV 文件头构造器（PCM 16-bit）
 *
 * 标准格式：44 字节头
 * - RIFF chunk descriptor
 * - fmt sub-chunk
 * - data sub-chunk
 */
data class WavHeader(
    val sampleRate: Int,
    val channels: Int,
    val bitsPerSample: Int,
    val dataSize: Long,
) {
    fun toBytes(): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val buffer = ByteArray(44)
        var p = 0

        // RIFF chunk descriptor
        buffer[p++] = 'R'.code.toByte(); buffer[p++] = 'I'.code.toByte()
        buffer[p++] = 'F'.code.toByte(); buffer[p++] = 'F'.code.toByte()
        writeIntLE(buffer, p, (36 + dataSize).toInt()); p += 4
        buffer[p++] = 'W'.code.toByte(); buffer[p++] = 'A'.code.toByte()
        buffer[p++] = 'V'.code.toByte(); buffer[p++] = 'E'.code.toByte()

        // fmt sub-chunk
        buffer[p++] = 'f'.code.toByte(); buffer[p++] = 'm'.code.toByte()
        buffer[p++] = 't'.code.toByte(); buffer[p++] = ' '.code.toByte()
        writeIntLE(buffer, p, 16); p += 4              // sub-chunk size
        writeShortLE(buffer, p, 1); p += 2             // audio format = 1 (PCM)
        writeShortLE(buffer, p, channels); p += 2
        writeIntLE(buffer, p, sampleRate); p += 4
        writeIntLE(buffer, p, byteRate); p += 4
        writeShortLE(buffer, p, blockAlign); p += 2
        writeShortLE(buffer, p, bitsPerSample); p += 2

        // data sub-chunk
        buffer[p++] = 'd'.code.toByte(); buffer[p++] = 'a'.code.toByte()
        buffer[p++] = 't'.code.toByte(); buffer[p++] = 'a'.code.toByte()
        writeIntLE(buffer, p, dataSize.toInt()); p += 4

        return buffer
    }

    companion object {
        fun create(sampleRate: Int, channels: Int, bitsPerSample: Int, dataSize: Long) =
            WavHeader(sampleRate, channels, bitsPerSample, dataSize)

        private fun writeIntLE(buf: ByteArray, offset: Int, value: Int) {
            buf[offset] = (value and 0xFF).toByte()
            buf[offset + 1] = ((value shr 8) and 0xFF).toByte()
            buf[offset + 2] = ((value shr 16) and 0xFF).toByte()
            buf[offset + 3] = ((value shr 24) and 0xFF).toByte()
        }

        private fun writeShortLE(buf: ByteArray, offset: Int, value: Int) {
            buf[offset] = (value and 0xFF).toByte()
            buf[offset + 1] = ((value shr 8) and 0xFF).toByte()
        }
    }
}
