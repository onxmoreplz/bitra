package com.habittracker.bitra.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habittracker.bitra.core.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val mutableState = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = mutableState.asStateFlow()

    init {
        settingsRepository.feedback
            .onEach { feedback -> mutableState.update { SettingsReducer.withFeedback(it, feedback) } }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: SettingsIntent) {
        mutableState.update { SettingsReducer.reduce(it, intent) }
        viewModelScope.launch {
            when (intent) {
                is SettingsIntent.TurnSounds -> settingsRepository.setSoundsEnabled(intent.on)
                is SettingsIntent.TurnHaptics -> settingsRepository.setHapticsEnabled(intent.on)
            }
        }
    }
}
