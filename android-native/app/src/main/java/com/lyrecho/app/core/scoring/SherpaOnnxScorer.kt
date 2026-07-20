package com.lyrecho.app.core.scoring

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

/**
 * Sherpa-ONNX 离线口语评测
 * 迁移自 RN 工程 SherpaOnnxModule.kt
 *
 * 设计要点（对应 design-spec.md §8.2）：
 * 1. 模型放 android/app/src/main/assets/sherpa_onnx_models/
 * 2. 首次调用时从 assets 复制到 cacheDir，并加载到 ONNX Runtime
 * 3. 支持 NNAPI 硬件加速（设备支持时开启，否则 CPU 降级）
 * 4. 超时降级（10s 未返回 -> 抛出 ScoringTimeoutException，UI 层走 mock）
 *
 * 现状（M0 阶段）：AAR 未集成，使用 mock 评分保证 UI 可联调
 * 目标（M5 阶段）：引入 com.k2fsa.sherpa.onnx:sherpa-onnx:1.10.23 AAR
 */
class SherpaOnnxScorer(
    private val context: Context,
    /** 是否启用 NNAPI 加速（设备探针结果决定） */
    private val nnapiEnabled: Boolean = true,
) {

    @Volatile
    private var modelLoaded: Boolean = false

    @Volatile
    private var modelStatus: AiModelStatus = AiModelStatus.UNKNOWN

    /**
     * 评分入口
     *
     * @param audioPath user_voice.wav 的绝对路径
     * @param text      该句英文标准文本
     * @param timeoutMs 超时时间（默认 10s，对齐 user-flows.md F07）
     * @return 评分结果
     */
    suspend fun score(
        audioPath: String,
        text: String,
        timeoutMs: Long = 10_000L,
    ): ScoringResult = withContext(Dispatchers.Default) {
        // 1. 校验音频文件
        val audioFile = File(audioPath)
        if (!audioFile.exists()) {
            throw ScoringException("录音文件不存在: $audioPath")
        }

        // 2. 超时降级：10s 内未返回走 mock
        val result = withTimeoutOrNull(timeoutMs) {
            runScoringInternal(audioPath, text)
        } ?: run {
            Log.w(TAG, "AI 评分超时（${timeoutMs}ms），降级返回 mock")
            buildMockScores(text).copy(isMock = true)
        }

        result
    }

    /**
     * 实际评分逻辑
     *
     * TODO（M5 阶段）：
     * 1. 调用 sherpa-onnx 的 OfflineSpeechLanguageModel 或 PronunciationEvaluation
     * 2. 配置 NNAPI 加速（设备探针支持时）
     * 3. 提取音频特征 + 强制对齐
     * 4. 解析返回的逐词得分 JSON
     */
    private suspend fun runScoringInternal(audioPath: String, text: String): ScoringResult {
        // 尝试加载模型
        if (!modelLoaded) {
            modelLoaded = loadModel()
            modelStatus = if (modelLoaded) AiModelStatus.LOADED else AiModelStatus.FAILED
        }

        if (!modelLoaded) {
            Log.w(TAG, "模型加载失败，降级返回 mock 评分")
            return buildMockScores(text).copy(isMock = true)
        }

        // TODO: 实际调用 sherpa-onnx 强制对齐 API
        // val alignment = sherpaOnnx.align(audioPath, text)
        // return parseScores(alignment)
        return buildMockScores(text)
    }

    /**
     * 模型加载
     *
     * TODO（M5 阶段）：
     * 1. 从 assets 复制模型到 cacheDir/sherpa_onnx_models/
     * 2. 初始化 ONNX Runtime
     * 3. 配置 NNAPI（若启用且设备支持）
     */
    private fun loadModel(): Boolean {
        return try {
            // 当前 AAR 未集成，返回 false 走降级
            false
        } catch (e: Exception) {
            Log.e(TAG, "模型加载失败", e)
            false
        }
    }

    /**
     * Mock 评分：将文本按空格切分，返回稳定但随机的得分
     * 与 RN 工程 SherpaOnnxModule.kt 的 buildMockJson 算法一致
     */
    private fun buildMockScores(text: String): ScoringResult {
        val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
        val wordScores = mutableListOf<WordScore>()
        var t = 0L
        for (w in words) {
            val seed = (w.hashCode() and 0x7FFFFFFF)
            val score = 50f + (seed % 50)
            val dur = 200L + (seed % 300)
            wordScores.add(
                WordScore(
                    word = w,
                    startMs = t,
                    endMs = t + dur,
                    score = score,
                )
            )
            t += dur + 50
        }
        val total = if (wordScores.isEmpty()) 0f else wordScores.map { it.score }.average().toFloat()
        return ScoringResult(totalScore = total, words = wordScores, isMock = false)
    }

    /** 获取模型状态 */
    fun getModelStatus(): AiModelStatus = modelStatus

    companion object {
        private const val TAG = "SherpaOnnxScorer"
        private const val MODEL_DIR = "sherpa_onnx_models"
    }
}

/** 评分异常 */
class ScoringException(message: String) : RuntimeException(message)
