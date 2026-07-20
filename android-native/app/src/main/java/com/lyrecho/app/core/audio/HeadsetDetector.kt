package com.lyrecho.app.core.audio

import android.bluetooth.BluetoothManager
import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build

/**
 * 耳机检测器
 * 迁移自 RN 工程 HeadsetDetectModule.kt
 *
 * 检测有线耳机 / 蓝牙耳机 / USB 耳机
 * 用于录音前强制校验（PRD §模块三）
 */
class HeadsetDetector(private val context: Context) {

    enum class ConnectionType { BLUETOOTH, WIRED, USB, SPEAKER }

    /** 当前是否有耳机连接 */
    fun isConnected(): Boolean = connectionType() != ConnectionType.SPEAKER

    /** 耳机连接类型 */
    fun connectionType(): ConnectionType {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return ConnectionType.SPEAKER

        val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)

        // 蓝牙 A2DP / SCO
        if (devices.any {
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
            }) {
            return ConnectionType.BLUETOOTH
        }

        // 有线
        if (devices.any {
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES
            }) {
            return ConnectionType.WIRED
        }

        // USB
        if (devices.any { it.type == AudioDeviceInfo.TYPE_USB_HEADSET }) {
            return ConnectionType.USB
        }

        return ConnectionType.SPEAKER
    }

    /**
     * 辅助校验：通过 BluetoothManager 检查蓝牙耳机连接状态
     * 注意：Android 12+ 需要 BLUETOOTH_CONNECT 权限
     */
    @Suppress("DEPRECATION")
    fun isBluetoothHeadsetConnected(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Android 12+ 需运行时权限；缺失时降级返回 false
            val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
                ?: return false
            val adapter = bm.adapter ?: return false
            return try {
                adapter.isEnabled &&
                    adapter.getProfileConnectionState(android.bluetooth.BluetoothProfile.HEADSET) ==
                        android.bluetooth.BluetoothProfile.STATE_CONNECTED
            } catch (_: SecurityException) {
                false
            }
        } else {
            // 旧版本通过 AudioDeviceInfo 即可
            return connectionType() == ConnectionType.BLUETOOTH
        }
    }
}
