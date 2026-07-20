package com.lyrecho.app.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lyrecho.app.LyrEchoApp
import com.lyrecho.app.data.db.entity.SongEntity
import com.lyrecho.app.data.repo.SongRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 曲库列表 ViewModel
 *
 * 职责：
 * 1. 订阅数据库 songs 表，暴露 [songs] 状态流
 * 2. 触发本地歌曲包扫描（F02 流程）
 * 3. 维护扫描状态 [isScanning] 用于 UI 反馈
 */
class LibraryViewModel(
    private val repo: SongRepository,
) : ViewModel() {

    val songs: StateFlow<List<SongEntity>> = repo.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    /** 触发本地歌曲包扫描（F02 流程） */
    fun scanLocalPackages() {
        if (_isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            try {
                repo.scanLocalPackages()
            } finally {
                _isScanning.value = false
            }
        }
    }

    companion object {
        val Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val app = LyrEchoApp.get()
                return LibraryViewModel(SongRepository(app.database.songDao(), app)) as T
            }
        }
    }
}
