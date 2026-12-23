package com.habittracker.bitra.feature.reminder

import com.habittracker.bitra.core.model.DiaryEntry
import com.habittracker.bitra.core.model.ReminderSettings
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime

/** 저녁 일기 알림의 시각 계산 (2026-12-23). 매일 같은 시각에 깨어나, 그날 글이 없을 때만 알린다. */
internal object DiaryReminderPlan {
    /**
     * [now] 뒤에 울릴 시각. 꺼져 있으면 null. [pending] 은 예약해 두고 아직 울리지 않은 시각이다: 절전으로 늦어진 사이 계획을
     * 다시 세워도, 시각 설정이 그대로이고 [LATE_HOURS] 시간 안이면 그 알림을 잃지 않고 지금 울린다.
     */
    fun next(reminder: ReminderSettings, now: ZonedDateTime, pending: Instant? = null): Instant? {
        val late = pending?.atZone(now.zone)?.takeIf { planned ->
            planned.toLocalTime() == reminder.time &&
                !planned.isAfter(now) &&
                planned.plusHours(LATE_HOURS).isAfter(now)
        }
        return if (late != null && reminder.isActive) now.toInstant() else reminder.nextAfter(now)?.toInstant()
    }

    /** [at] 에 울린 알림이 묻는 날. 자정을 넘겨 맞춰 둔 알림은 어제 글을 묻는다. */
    fun dayAt(at: ZonedDateTime): LocalDate = DiaryEntry.nightDay(at.toLocalDate(), at.toLocalTime())

    private const val LATE_HOURS = 2L
}
