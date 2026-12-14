package com.habittracker.bitra.feature.reminder

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 예약해 두고 아직 울리지 않은 알림의 원래 시각 (습관 id → 시각). 이 기기에만 둔다.
 * 알람이 늦어진 사이 계획을 다시 세워도 오늘 알림을 잃지 않으려는 기록이다 ([ReminderPlan]).
 */
@Singleton
internal class ReminderPending @Inject constructor(@ApplicationContext context: Context) {
    private val preferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun all(): Map<String, Instant> = preferences.all.mapNotNull { (id, value) ->
        (value as? Long)?.let { id to Instant.ofEpochMilli(it) }
    }.toMap()

    fun put(habitId: String, target: Instant) {
        preferences.edit().putLong(habitId, target.toEpochMilli()).apply()
    }

    fun remove(habitId: String) {
        preferences.edit().remove(habitId).apply()
    }

    private companion object {
        const val FILE = "bitra_reminder_pending"
    }
}
