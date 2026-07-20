package com.lyrecho.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.lyrecho.app.data.db.entity.RecordingEntity
import com.lyrecho.app.data.db.entity.WordScoreEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RecordingDao {

    @Query("SELECT * FROM recordings WHERE song_id = :songId ORDER BY created_at DESC")
    fun observeBySong(songId: String): Flow<List<RecordingEntity>>

    @Query("SELECT * FROM recordings WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): RecordingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(recording: RecordingEntity)

    @Query("DELETE FROM recordings WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface WordScoreDao {

    @Query("SELECT * FROM word_scores WHERE recording_id = :recordingId ORDER BY start_ms ASC")
    fun observeByRecording(recordingId: String): Flow<List<WordScoreEntity>>

    @Query("SELECT * FROM word_scores WHERE recording_id = :recordingId ORDER BY start_ms ASC")
    suspend fun getByRecording(recordingId: String): List<WordScoreEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(scores: List<WordScoreEntity>)

    /**
     * 事务：批量插入评分并返回录音所属的歌曲 id
     * 用于 AI 评分完成后的原子化持久化
     */
    @Transaction
    suspend fun saveScores(recordingId: String, scores: List<WordScoreEntity>) {
        insertAll(scores)
    }

    @Query("DELETE FROM word_scores WHERE recording_id = :recordingId")
    suspend fun deleteByRecording(recordingId: String)
}
