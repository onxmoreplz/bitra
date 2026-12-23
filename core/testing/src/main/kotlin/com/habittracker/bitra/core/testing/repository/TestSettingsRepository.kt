package com.habittracker.bitra.core.testing.repository

import com.habittracker.bitra.core.data.repository.SettingsRepository
import com.habittracker.bitra.core.model.FeedbackSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** 메모리에만 남기는 기기 설정. */
class TestSettingsRepository : SettingsRepository {
    override val feedback = MutableStateFlow(FeedbackSettings())
    override val diaryLock = MutableStateFlow(false)

    override suspend fun setDiaryLock(enabled: Boolean) {
        diaryLock.value = enabled
    }

    override suspend fun setSoundsEnabled(enabled: Boolean) = feedback.update { it.copy(soundsEnabled = enabled) }

    override suspend fun setHapticsEnabled(enabled: Boolean) = feedback.update { it.copy(hapticsEnabled = enabled) }
}
