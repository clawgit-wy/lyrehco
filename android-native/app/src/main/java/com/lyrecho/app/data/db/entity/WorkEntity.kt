package com.lyrecho.app.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

/**
 * 混音作品表（对应 design-spec.md §7.2）
 *
 * 用户每次成功混音后归档一条记录
 */
@Entity(
    tableName = "works",
    foreignKeys = [
        ForeignKey(
            entity = SongEntity::class,
            parentColumns = ["id"],
            childColumns = ["song_id"],
            onDelete = ForeignKey.CASCADE,
        )
    ]
)
data class WorkEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "song_id")
    val songId: String,
    @ColumnInfo(name = "output_path")
    val outputPath: String,
    @ColumnInfo(name = "delay_ms")
    val delayMs: Float = 0f,
    @ColumnInfo(name = "duration_ms")
    val durationMs: Long? = null,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
)
