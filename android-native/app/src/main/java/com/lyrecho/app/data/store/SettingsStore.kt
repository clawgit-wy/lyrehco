package com.lyrecho.app.data.store

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * 应用配置存储（基于 DataStore Preferences）
 * 替代 RN 工程的 MMKV，对齐 design-spec.md §7.3 的 MMKV 键值对配置
 *
 * 文件位置：/data/data/com.lyrecho.app/files/datastore/settings.preferences_pb
 */
private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "settings"
)

class SettingsStore(private val context: Context) {

    private object Keys {
        val AUDIO_SOURCE_PATH = stringPreferencesKey("audio_source_path")
        val DEFAULT_DELAY_MS = floatPreferencesKey("default_delay_ms")
        val LAST_PLAYED_SONG_ID = stringPreferencesKey("last_played_song_id")
        val PLAYBACK_RATE = floatPreferencesKey("playback_rate")
        val SCORING_THRESHOLD_LOW = intPreferencesKey("scoring_threshold_low")
        val SCORING_THRESHOLD_HIGH = intPreferencesKey("scoring_threshold_high")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AI_MODEL_STATUS = stringPreferencesKey("ai_model_status")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val HEADSET_CHECK_ENABLED = booleanPreferencesKey("headset_check_enabled")
        val NNAPI_ENABLED = booleanPreferencesKey("nnapi_enabled")
    }

    val audioSourcePath: Flow<String> = context.settingsDataStore.data
        .map { it[Keys.AUDIO_SOURCE_PATH] ?: DEFAULT_AUDIO_SOURCE_PATH }

    val defaultDelayMs: Flow<Float> = context.settingsDataStore.data
        .map { it[Keys.DEFAULT_DELAY_MS] ?: 0f }

    val lastPlayedSongId: Flow<String?> = context.settingsDataStore.data
        .map { it[Keys.LAST_PLAYED_SONG_ID] }

    val playbackRate: Flow<Float> = context.settingsDataStore.data
        .map { it[Keys.PLAYBACK_RATE] ?: 1.0f }

    val scoringThresholdLow: Flow<Int> = context.settingsDataStore.data
        .map { it[Keys.SCORING_THRESHOLD_LOW] ?: 60 }

    val scoringThresholdHigh: Flow<Int> = context.settingsDataStore.data
        .map { it[Keys.SCORING_THRESHOLD_HIGH] ?: 85 }

    /** 主题模式：light / dark / system */
    val themeMode: Flow<String> = context.settingsDataStore.data
        .map { it[Keys.THEME_MODE] ?: "system" }

    /** AI 模型状态：unknown / loaded / failed */
    val aiModelStatus: Flow<String> = context.settingsDataStore.data
        .map { it[Keys.AI_MODEL_STATUS] ?: "unknown" }

    val dynamicColorEnabled: Flow<Boolean> = context.settingsDataStore.data
        .map { it[Keys.DYNAMIC_COLOR] ?: true }

    val headsetCheckEnabled: Flow<Boolean> = context.settingsDataStore.data
        .map { it[Keys.HEADSET_CHECK_ENABLED] ?: true }

    val nnapiEnabled: Flow<Boolean> = context.settingsDataStore.data
        .map { it[Keys.NNAPI_ENABLED] ?: true }

    suspend fun setAudioSourcePath(path: String) {
        context.settingsDataStore.edit { it[Keys.AUDIO_SOURCE_PATH] = path }
    }

    suspend fun setDefaultDelayMs(ms: Float) {
        context.settingsDataStore.edit { it[Keys.DEFAULT_DELAY_MS] = ms }
    }

    suspend fun setLastPlayedSongId(id: String?) {
        context.settingsDataStore.edit {
            if (id == null) it.remove(Keys.LAST_PLAYED_SONG_ID)
            else it[Keys.LAST_PLAYED_SONG_ID] = id
        }
    }

    suspend fun setPlaybackRate(rate: Float) {
        context.settingsDataStore.edit { it[Keys.PLAYBACK_RATE] = rate }
    }

    suspend fun setScoringThresholds(low: Int, high: Int) {
        context.settingsDataStore.edit {
            it[Keys.SCORING_THRESHOLD_LOW] = low
            it[Keys.SCORING_THRESHOLD_HIGH] = high
        }
    }

    suspend fun setThemeMode(mode: String) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode }
    }

    suspend fun setAiModelStatus(status: String) {
        context.settingsDataStore.edit { it[Keys.AI_MODEL_STATUS] = status }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setHeadsetCheckEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.HEADSET_CHECK_ENABLED] = enabled }
    }

    suspend fun setNnapiEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.NNAPI_ENABLED] = enabled }
    }

    companion object {
        /** 默认歌曲包扫描根目录 */
        const val DEFAULT_AUDIO_SOURCE_PATH =
            "/storage/emulated/0/Download/LyrEcho/"
    }
}
