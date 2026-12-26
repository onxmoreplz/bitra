package com.habittracker.bitra.core.data.repository

import android.content.Context
import com.habittracker.bitra.core.model.FeedbackSettings
import com.habittracker.bitra.core.model.ReminderSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.time.LocalTime
import javax.inject.Inject

/** SharedPreferences 에 둔다. 바꾸면 같은 앱 안의 모든 화면에 바로 퍼지도록 메모리 상태를 함께 갖는다 (싱글턴). */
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

    private val light = MutableStateFlow(preferences.getBoolean(KEY_DAYLIGHT, true))

    override val daylight: StateFlow<Boolean> = light.asStateFlow()

    override suspend fun setDaylight(enabled: Boolean) {
        light.value = enabled
        withContext(Dispatchers.IO) { preferences.edit().putBoolean(KEY_DAYLIGHT, enabled).apply() }
    }

    private val lock = MutableStateFlow(preferences.getBoolean(KEY_DIARY_LOCK, false))

    override val diaryLock: Flow<Boolean> = lock.asStateFlow()

    override suspend fun setDiaryLock(enabled: Boolean) {
        lock.value = enabled
        withContext(Dispatchers.IO) { preferences.edit().putBoolean(KEY_DIARY_LOCK, enabled).apply() }
    }

    private val reminder = MutableStateFlow(readReminder())

    override val diaryReminder: Flow<ReminderSettings> = reminder.asStateFlow()

    override suspend fun setDiaryReminder(reminder: ReminderSettings) {
        this.reminder.value = reminder
        withContext(Dispatchers.IO) {
            preferences.edit()
                .putBoolean(KEY_DIARY_REMINDER, reminder.enabled)
                .putString(KEY_DIARY_REMINDER_TIME, reminder.time.toString())
                .apply()
        }
    }

    private fun readReminder(): ReminderSettings {
        val default = SettingsRepository.DEFAULT_DIARY_REMINDER
        val time = preferences.getString(KEY_DIARY_REMINDER_TIME, null)
            ?.let { runCatching { LocalTime.parse(it) }.getOrNull() }
        return default.copy(enabled = preferences.getBoolean(KEY_DIARY_REMINDER, false), time = time ?: default.time)
    }

    private companion object {
        const val FILE = "bitra_app"
        const val KEY_SOUNDS = "feedback_sounds"
        const val KEY_HAPTICS = "feedback_haptics"
        const val KEY_DAYLIGHT = "daylight"
        const val KEY_DIARY_LOCK = "diary_lock"
        const val KEY_DIARY_REMINDER = "diary_reminder"
        const val KEY_DIARY_REMINDER_TIME = "diary_reminder_time"
    }
}
