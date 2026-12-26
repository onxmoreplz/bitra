package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.model.FeedbackSettings
import com.habittracker.bitra.core.model.ReminderSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalTime

/** 기기 설정 (소리·진동·시간대 배경·다이어리 잠금과 알림). 기기에만 남기며 동기화하지 않는다. */
interface SettingsRepository {
    val feedback: Flow<FeedbackSettings>

    suspend fun setSoundsEnabled(enabled: Boolean)

    suspend fun setHapticsEnabled(enabled: Boolean)

    /** 메인 화면의 방에 드는 빛과 모래시계를 시간대에 맞춰 바꾸는지 (2026-12-26). 기본은 켬. 첫 화면부터 맞는 빛으로 그리도록 바로 읽을 수 있다. */
    val daylight: StateFlow<Boolean>

    suspend fun setDaylight(enabled: Boolean)

    /** 다이어리를 열 때 휴대폰 잠금(지문·PIN 등)을 확인하는지. 기본은 끔. */
    val diaryLock: Flow<Boolean>

    suspend fun setDiaryLock(enabled: Boolean)

    /** 저녁 일기 알림. 매일이라 요일은 쓰지 않는다. 기본은 끔, 처음 켜면 밤 10시. */
    val diaryReminder: Flow<ReminderSettings>

    suspend fun setDiaryReminder(reminder: ReminderSettings)

    companion object {
        val DEFAULT_DIARY_REMINDER = ReminderSettings(enabled = false, time = LocalTime.of(22, 0))
    }
}
