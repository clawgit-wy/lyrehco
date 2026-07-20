package com.lyrecho.app.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lyrecho.app.LyrEchoApp
import com.lyrecho.app.data.db.entity.WorkEntity
import com.lyrecho.app.data.repo.WorksRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class WorksViewModel(
    private val repo: WorksRepository,
) : ViewModel() {

    val works: StateFlow<List<WorkEntity>> = repo.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    companion object {
        val Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val app = LyrEchoApp.get()
                return WorksViewModel(WorksRepository(app.database.workDao())) as T
            }
        }
    }
}
