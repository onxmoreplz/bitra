package com.habittracker.bitra.core.domain

import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.ReminderSettings
import java.time.LocalDate

/** 알림 시각이 되었을 때 정말 보낼지. */
object ReminderRule {

    /**
     * 습관이 살아 있고, 알림이 켜져 있고, 오늘이 고른 요일이고, 오늘 아직 한 알도 담지 않았을 때만 보낸다
     * (2026-12-06 결정: 이미 담은 날에는 보내지 않는다).
     */
    fun shouldRemind(habit: Habit?, settings: ReminderSettings, todayBeads: Int, today: LocalDate): Boolean =
        habit != null && habit.isActive && settings.isActive && today.dayOfWeek in settings.days && todayBeads == 0
}
