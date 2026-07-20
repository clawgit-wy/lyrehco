package com.lyrecho.app.core.scoring

/**
 * 单词评分（来自 sherpa-onnx）
 * 迁移自 RN 工程 src/types/index.ts 的 WordScore
 */
data class WordScore(
    val word: String,
    val startMs: Long,
    val endMs: Long,
    val score: Float,
    val phonemeErrors: List<String> = emptyList(),
)

/** 评分结果：包含整句总分与逐词评分 */
data class ScoringResult(
    val totalScore: Float,
    val words: List<WordScore>,
    /** 是否为降级 mock 结果 */
    val isMock: Boolean,
)

/** AI 模型状态 */
enum class AiModelStatus { UNKNOWN, LOADED, FAILED }
