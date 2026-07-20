package com.lyrecho.app.data.repo

import com.lyrecho.app.data.db.dao.VocabDao
import com.lyrecho.app.data.db.entity.VocabEntity
import kotlinx.coroutines.flow.Flow

class VocabularyRepository(private val dao: VocabDao) {

    fun observeAll(): Flow<List<VocabEntity>> = dao.observeAll()

    suspend fun insert(item: VocabEntity): Long = dao.insert(item)

    suspend fun delete(id: Long) = dao.delete(id)

    suspend fun deleteByWord(word: String) = dao.deleteByWord(word)
}
