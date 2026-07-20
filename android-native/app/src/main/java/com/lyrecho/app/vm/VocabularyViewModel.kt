package com.lyrecho.app.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lyrecho.app.LyrEchoApp
import com.lyrecho.app.data.db.entity.VocabEntity
import com.lyrecho.app.data.repo.VocabularyRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class VocabularyViewModel(
    private val repo: VocabularyRepository,
) : ViewModel() {

    val items: StateFlow<List<VocabEntity>> = repo.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun add(word: String, contextSentence: String?, songId: String?) {
        viewModelScope.launch {
            repo.insert(VocabEntity(word = word, contextSentence = contextSentence, songId = songId))
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch { repo.delete(id) }
    }

    companion object {
        val Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val app = LyrEchoApp.get()
                return VocabularyViewModel(VocabularyRepository(app.database.vocabDao())) as T
            }
        }
    }
}
