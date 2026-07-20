package com.lyrecho.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.lyrecho.app.data.db.entity.WorkEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkDao {

    @Query("SELECT * FROM works ORDER BY created_at DESC")
    fun observeAll(): Flow<List<WorkEntity>>

    @Query("SELECT * FROM works WHERE song_id = :songId ORDER BY created_at DESC")
    fun observeBySong(songId: String): Flow<List<WorkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(work: WorkEntity)

    @Query("DELETE FROM works WHERE id = :id")
    suspend fun delete(id: String)
}
