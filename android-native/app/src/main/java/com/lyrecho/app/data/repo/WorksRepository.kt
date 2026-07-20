package com.lyrecho.app.data.repo

import com.lyrecho.app.data.db.dao.WorkDao
import com.lyrecho.app.data.db.entity.WorkEntity
import kotlinx.coroutines.flow.Flow

class WorksRepository(private val dao: WorkDao) {

    fun observeAll(): Flow<List<WorkEntity>> = dao.observeAll()

    fun observeBySong(songId: String): Flow<List<WorkEntity>> = dao.observeBySong(songId)

    suspend fun insert(work: WorkEntity) = dao.insert(work)

    suspend fun delete(id: String) = dao.delete(id)
}
