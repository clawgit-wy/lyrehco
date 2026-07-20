package com.lyrecho.app.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 歌曲元数据表（对应 PRD §3.1 / design-spec.md §7.2）
 *
 * - 用户通过把"歌曲包"文件夹放入 Download/LyrEcho/ 由扫描器写入此表
 * - high_score 在 AI 评分后更新为历史最高分
 *
 * 文件路径字段：
 * - [originalPath]：原唱 mp3 路径（必填，扫描器写入）
 * - [instrumentalPath]：伴奏 mp3 路径（可选）
 * - [lyricsPath]：lrc 歌词文件路径（可选）
 */
@Entity(tableName = "songs")
data class SongEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val artist: String?,
    @ColumnInfo(name = "folder_path")
    val folderPath: String,
    @ColumnInfo(name = "original_path")
    val originalPath: String? = null,
    @ColumnInfo(name = "instrumental_path")
    val instrumentalPath: String? = null,
    @ColumnInfo(name = "lyrics_path")
    val lyricsPath: String? = null,
    @ColumnInfo(name = "duration_ms")
    val durationMs: Long = 0L,
    @ColumnInfo(name = "high_score")
    val highScore: Float = 0f,
    @ColumnInfo(name = "added_at")
    val addedAt: Long = System.currentTimeMillis(),
)
