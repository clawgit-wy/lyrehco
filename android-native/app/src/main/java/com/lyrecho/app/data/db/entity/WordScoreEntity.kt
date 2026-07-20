package com.lyrecho.app.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 单词评分表（对应 design-spec.md §7.2）
 *
 * sherpa-onnx 返回的逐词得分持久化，用于历史复盘
 */
@Entity(
    tableName = "word_scores",
    foreignKeys = [
        ForeignKey(
            entity = RecordingEntity::class,
            parentColumns = ["id"],
            childColumns = ["recording_id"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index(value = ["recording_id"])]
)
data class WordScoreEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "recording_id")
    val recordingId: String,
    val word: String,
    @ColumnInfo(name = "start_ms")
    val startMs: Long? = null,
    @ColumnInfo(name = "end_ms")
    val endMs: Long? = null,
    val score: Float,
    @ColumnInfo(name = "phoneme_errors")
    val phonemeErrors: String? = null,  // JSON 数组字符串
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
)
