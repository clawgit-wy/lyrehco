package com.lyrecho.app.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

/**
 * 单句录音片段表（对应 design-spec.md §7.2）
 *
 * 每次录音停止时写入一条，是 AI 评分的输入来源
 */
@Entity(
    tableName = "recordings",
    foreignKeys = [
        ForeignKey(
            entity = SongEntity::class,
            parentColumns = ["id"],
            childColumns = ["song_id"],
            onDelete = ForeignKey.CASCADE,
        )
    ]
)
data class RecordingEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "song_id")
    val songId: String,
    @ColumnInfo(name = "line_index")
    val lineIndex: Int,
    @ColumnInfo(name = "wav_path")
    val wavPath: String,
    @ColumnInfo(name = "duration_ms")
    val durationMs: Long? = null,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
)
