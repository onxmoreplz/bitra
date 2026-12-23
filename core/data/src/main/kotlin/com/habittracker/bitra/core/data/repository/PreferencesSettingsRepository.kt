package com.habittracker.bitra.core.data.repository

import android.content.Context
import com.habittracker.bitra.core.model.FeedbackSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** SharedPreferences 세 칸. 바꾸면 같은 앱 안의 모든 화면에 바로 퍼지도록 메모리 상태를 함께 갖는다 (싱글턴). */
internal class PreferencesSettingsRepository @Inject constructor(
    @ApplicationContext context: Context,
) : SettingsRepository {
    private val preferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    private val state = MutableStateFlow(
        FeedbackSettings(
            soundsEnabled = preferences.getBoolean(KEY_SOUNDS, true),
            hapticsEnabled = preferences.getBoolean(KEY_HAPTICS, true),
        ),
    )

    override val feedback: Flow<FeedbackSettings> = state.asStateFlow()

    override suspend fun setSoundsEnabled(enabled: Boolean) {
        state.update { it.copy(soundsEnabled = enabled) }
        withContext(Dispatchers.IO) { preferences.edit().putBoolean(KEY_SOUNDS, enabled).apply() }
    }

    override suspend fun setHapticsEnabled(enabled: Boolean) {
        state.update { it.copy(hapticsEnabled = enabled) }
        withContext(Dispatchers.IO) { preferences.edit().putBoolean(KEY_HAPTICS, enabled).apply() }
    }

    private val lock = MutableStateFlow(preferences.getBoolean(KEY_DIARY_LOCK, false))

    override val diaryLock: Flow<Boolean> = lock.asStateFlow()

    override suspend fun setDiaryLock(enabled: Boolean) {
        lock.value = enabled
        withContext(Dispatchers.IO) { preferences.edit().putBoolean(KEY_DIARY_LOCK, enabled).apply() }
    }

    private companion object {
        const val FILE = "bitra_app"
        const val KEY_SOUNDS = "feedback_sounds"
        const val KEY_HAPTICS = "feedback_haptics"
        const val KEY_DIARY_LOCK = "diary_lock"
    }
}
