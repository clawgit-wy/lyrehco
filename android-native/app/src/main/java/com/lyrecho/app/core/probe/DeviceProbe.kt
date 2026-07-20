package com.lyrecho.app.core.probe

import android.content.Context
import android.media.AudioManager
import android.media.MediaCodecList
import android.media.MediaFormat
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * 设备探针
 *
 * 对应方案 A 实施路径的"阶段 0：设备摸底"
 * 输出 device-profile.json，作为后续 ABI/NNAPI/编译参数决策依据
 *
 * 采集项：
 * 1. ABI / API / 厂商型号
 * 2. NNAPI 可用性（ sherpa-onnx 加速决策）
 * 3. MediaCodec 编解码器清单（FFmpeg 是否可硬解）
 * 4. 蓝牙 SCO 支持（录音延迟补偿策略）
 * 5. SELinux 状态（定制 ROM 严格度）
 * 6. Download/LyrEcho/ 路径可读写性（歌曲包扫描策略）
 * 7. CPU / 内存 信息
 */
class DeviceProbe(private val context: Context) {

    /**
     * 采集完整设备画像
     * @return JSON 字符串，可写入 device-profile.json
     */
    fun probe(): String {
        val json = JSONObject()
        json.put("schema_version", 1)
        json.put("probe_time", System.currentTimeMillis())

        // 1. 系统基本信息
        val system = JSONObject().apply {
            put("manufacturer", Build.MANUFACTURER)
            put("model", Build.MODEL)
            put("device", Build.DEVICE)
            put("brand", Build.BRAND)
            put("product", Build.PRODUCT)
            put("android_version", Build.VERSION.RELEASE)
            put("sdk_int", Build.VERSION.SDK_INT)
            put("supported_abis", JSONArray(Build.SUPPORTED_ABIS.toList()))
            put("supported_32bit_abis", JSONArray(Build.SUPPORTED_32_BIT_ABIS.toList()))
            put("supported_64bit_abis", JSONArray(Build.SUPPORTED_64_BIT_ABIS.toList()))
        }
        json.put("system", system)

        // 2. ABI 兼容性分析
        val abi = JSONObject().apply {
            val abis = Build.SUPPORTED_ABIS.toList()
            put("all", JSONArray(abis))
            put("has_arm64_v8a", abis.contains("arm64-v8a"))
            put("has_armeabi_v7a", abis.contains("armeabi-v7a"))
            put("has_x86_64", abis.contains("x86_64"))
            put("is_32bit_only", abis.none { it == "arm64-v8a" || it == "x86_64" })
            put("recommend_abi_filters", JSONArray(recommendAbiFilters(abis)))
        }
        json.put("abi", abi)

        // 3. NNAPI / 硬件加速
        val nnapi = JSONObject().apply {
            put("supported", isNnapiAvailable())
            put("devices", JSONArray(getNnapiDevices()))
        }
        json.put("nnapi", nnapi)

        // 4. MediaCodec 编解码器
        val codecs = JSONObject().apply {
            val list = MediaCodecList(MediaCodecList.ALL_CODECS)
            val decoders = JSONArray()
            val encoders = JSONArray()
            for (info in list.codecInfos) {
                val item = JSONObject().apply {
                    put("name", info.name)
                    put("is_encoder", info.isEncoder)
                    put("mime_types", JSONArray(info.supportedTypes.toList()))
                }
                if (info.isEncoder) encoders.put(item) else decoders.put(item)
            }
            put("decoders", decoders)
            put("encoders", encoders)
            put("has_mp3_decoder", hasCodec("audio/mpeg", false))
            put("has_aac_encoder", hasCodec("audio/mp4a-latm", true))
        }
        json.put("codecs", codecs)

        // 5. 音频与蓝牙
        val audio = JSONObject().apply {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            put("bluetooth_sco_supported", am?.isBluetoothScoAvailableOffCall ?: false)
            put("bluetooth_a2dp_supported", am?.isBluetoothA2dpOn ?: false)
            put("microphone_present", context.packageManager
                .hasSystemFeature(android.content.pm.PackageManager.FEATURE_MICROPHONE))
            put("output_devices", JSONArray(getAudioOutputDevices()))
        }
        json.put("audio", audio)

        // 6. 路径权限
        val paths = JSONObject().apply {
            put("download_lyrecho", checkPath("/storage/emulated/0/Download/LyrEcho/"))
            put("external_files", checkPath(context.getExternalFilesDir(null)?.absolutePath ?: ""))
            put("files_dir", checkPath(context.filesDir.absolutePath))
        }
        json.put("paths", paths)

        // 7. 硬件资源
        val hardware = JSONObject().apply {
            put("cpu_info", readCpuInfo())
            put("mem_total_kb", readMemTotal())
            put("available_processors", Runtime.getRuntime().availableProcessors())
        }
        json.put("hardware", hardware)

        // 8. SELinux 状态
        val selinux = JSONObject().apply {
            put("enforcing", getSelinuxStatus())
        }
        json.put("selinux", selinux)

        return json.toString(2)
    }

    /** 根据设备 ABI 推荐 abiFilters 配置 */
    private fun recommendAbiFilters(abis: List<String>): List<String> {
        return when {
            abis.contains("arm64-v8a") && abis.contains("armeabi-v7a") ->
                listOf("arm64-v8a", "armeabi-v7a")
            abis.contains("arm64-v8a") -> listOf("arm64-v8a")
            abis.contains("armeabi-v7a") -> listOf("armeabi-v7a")
            else -> abis
        }
    }

    private fun isNnapiAvailable(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1

    private fun getNnapiDevices(): List<String> {
        // Android 12+ 才有 NnApi.getAvailableDevices，需反射调用
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val clazz = Class.forName("android.nn.NnApi")
                val method = clazz.getMethod("getAvailableDevices")
                val devices = method.invoke(null) as? List<*>
                devices?.map { it.toString() } ?: emptyList()
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun hasCodec(mimeType: String, isEncoder: Boolean): Boolean {
        val list = MediaCodecList(MediaCodecList.ALL_CODECS)
        for (info in list.codecInfos) {
            if (info.isEncoder != isEncoder) continue
            if (mimeType in info.supportedTypes) return true
        }
        return false
    }

    private fun getAudioOutputDevices(): List<String> {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return emptyList()
        return am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            .map { it.type.toString() }
    }

    private fun checkPath(path: String): JSONObject {
        val file = File(path)
        return JSONObject().apply {
            put("path", path)
            put("exists", file.exists())
            put("can_read", file.canRead())
            put("can_write", file.canWrite())
            put("is_directory", file.isDirectory)
        }
    }

    private fun readCpuInfo(): String =
        try {
            File("/proc/cpuinfo").readText().take(2000)
        } catch (e: Exception) {
            "read failed: ${e.message}"
        }

    private fun readMemTotal(): Long =
        try {
            File("/proc/meminfo").readLines()
                .firstOrNull { it.startsWith("MemTotal:") }
                ?.split(Regex("\\s+"))
                ?.getOrNull(1)
                ?.toLongOrNull()
                ?: -1L
        } catch (e: Exception) {
            -1L
        }

    private fun getSelinuxStatus(): String =
        try {
            val p = ProcessBuilder("getenforce").redirectErrorStream(true).start()
            p.waitFor()
            p.inputStream.bufferedReader().readText().trim()
        } catch (e: Exception) {
            "unknown"
        }
}
