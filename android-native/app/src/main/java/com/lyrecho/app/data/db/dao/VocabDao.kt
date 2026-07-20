package com.lyrecho.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.lyrecho.app.data.db.entity.VocabEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VocabDao {

    @Query("SELECT * FROM vocabulary ORDER BY add_time DESC")
    fun observeAll(): Flow<List<VocabEntity>>

    @Query("SELECT * FROM vocabulary WHERE word = :word LIMIT 1")
    suspend fun findByWord(word: String): VocabEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(item: VocabEntity): Long

    @Query("DELETE FROM vocabulary WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM vocabulary WHERE word = :word")
    suspend fun deleteByWord(word: String): Int

    @Query("SELECT COUNT(*) FROM vocabulary")
    fun observeCount(): Flow<Int>
}
