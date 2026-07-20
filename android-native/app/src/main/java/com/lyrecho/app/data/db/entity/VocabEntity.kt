package com.lyrecho.app.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 生词本表（对应 PRD §3.2）
 *
 * 用户在歌词面板长按单词时触发插入，记录原句上下文以便复习
 */
@Entity(
    tableName = "vocabulary",
    foreignKeys = [
        ForeignKey(
            entity = SongEntity::class,
            parentColumns = ["id"],
            childColumns = ["song_id"],
            onDelete = ForeignKey.SET_NULL,
        )
    ],
    indices = [
        Index(value = ["word"]),
        Index(value = ["song_id"]),
    ]
)
data class VocabEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val word: String,
    @ColumnInfo(name = "context_sentence")
    val contextSentence: String?,
    @ColumnInfo(name = "song_id")
    val songId: String?,
    @ColumnInfo(name = "add_time")
    val addTime: Long = System.currentTimeMillis(),
)
