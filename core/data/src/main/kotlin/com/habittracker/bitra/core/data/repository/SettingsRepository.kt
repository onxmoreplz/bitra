package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.model.FeedbackSettings
import kotlinx.coroutines.flow.Flow

/** 기기 설정 (소리·진동). 기기에만 남기며 동기화하지 않는다. */
interface SettingsRepository {
    val feedback: Flow<FeedbackSettings>

    suspend fun setSoundsEnabled(enabled: Boolean)

    suspend fun setHapticsEnabled(enabled: Boolean)
}
