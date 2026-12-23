package com.habittracker.bitra.feature.diary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habittracker.bitra.core.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject
import javax.inject.Singleton

/** 다이어리가 지금 풀려 있는지. 목록·글·모아보기가 함께 보며, 앱을 끄면 사라져 다시 잠긴다. */
@Singleton
class DiaryLockSession @Inject constructor() {
    private val mutableUnlocked = MutableStateFlow(false)
    val unlocked: StateFlow<Boolean> = mutableUnlocked.asStateFlow()

    fun unlock() {
        mutableUnlocked.value = true
    }

    fun lock() {
        mutableUnlocked.value = false
    }
}

@HiltViewModel
class DiaryLockViewModel @Inject constructor(
    settings: SettingsRepository,
    private val session: DiaryLockSession,
) : ViewModel() {

    private val mutableState = MutableStateFlow(DiaryLockState())
    val state: StateFlow<DiaryLockState> = mutableState.asStateFlow()

    init {
        combine(settings.diaryLock, session.unlocked) { enabled, unlocked ->
            DiaryLockState(isReady = true, isEnabled = enabled, isUnlocked = unlocked)
        }
            .onEach { mutableState.value = it }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: DiaryLockIntent) = when (intent) {
        DiaryLockIntent.Unlock -> session.unlock()
        DiaryLockIntent.HideApp -> session.lock()
    }
}
