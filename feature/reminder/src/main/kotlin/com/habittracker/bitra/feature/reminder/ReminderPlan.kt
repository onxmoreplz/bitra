package com.habittracker.bitra.feature.reminder

import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.ReminderSettings
import java.time.Instant
import java.time.ZonedDateTime

/** 지금 예약해 둘 알림: 습관 id → 다음 알림 시각. 지운 습관과 꺼진 알림은 빠진다. */
internal object ReminderPlan {
    fun next(habits: List<Habit>, reminders: Map<String, ReminderSettings>, now: ZonedDateTime): Map<String, Instant> =
        habits
            .filter { it.isActive }
            .mapNotNull { habit -> reminders[habit.id]?.nextAfter(now)?.let { habit.id to it.toInstant() } }
            .toMap()
}
