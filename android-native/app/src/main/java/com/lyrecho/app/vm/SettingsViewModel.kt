package com.lyrecho.app.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lyrecho.app.LyrEchoApp
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class SettingsViewModel(
    private val app: LyrEchoApp,
) : ViewModel() {

    val audioSourcePath: StateFlow<String> = app.settings.audioSourcePath
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    val defaultDelayMs: StateFlow<Float> = app.settings.defaultDelayMs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0f)

    val dynamicColorEnabled: StateFlow<Boolean> = app.settings.dynamicColorEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val aiModelStatus: StateFlow<String> = app.settings.aiModelStatus
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "unknown")

    companion object {
        val Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SettingsViewModel(LyrEchoApp.get()) as T
            }
        }
    }
}
