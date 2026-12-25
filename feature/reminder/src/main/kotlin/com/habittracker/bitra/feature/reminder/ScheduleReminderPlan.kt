package com.habittracker.bitra.feature.reminder

import com.habittracker.bitra.core.model.Schedule
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

/** 달력 일정 알림의 시각 계산 (2026-12-22). 알림은 당일이나 하루 전 오전 9시에 그날 것을 모아 울린다. */
internal object ScheduleReminderPlan {
    val REMIND_AT: LocalTime = LocalTime.of(9, 0)

    /** 알림이 [day] 에 오는 일정. 여러 날에 걸친 일정도 시작할 때 한 번만 알린다. */
    fun dueOn(schedules: List<Schedule>, day: LocalDate): List<Schedule> = schedules.filter { schedule ->
        schedule.reminder.daysBefore?.let { schedule.startsOn(day.plusDays(it)) } == true
    }

    /**
     * 다음에 울릴 시각. [pending] 은 예약해 두고 아직 울리지 않은 시각이다: 절전으로 늦어진 사이 계획을 다시 세워도
     * 같은 날 안이면 그 알림을 잃지 않고 지금 울린다. 알릴 일정이 없으면 null.
     */
    fun next(schedules: List<Schedule>, now: ZonedDateTime, pending: Instant? = null): Instant? {
        val today = now.toLocalDate()
        val overdue = pending?.takeIf { it <= now.toInstant() && it.atZone(now.zone).toLocalDate() == today }
        if (overdue != null && dueOn(schedules, today).isNotEmpty()) return now.toInstant()
        val first = if (now.toLocalTime() < REMIND_AT) today else today.plusDays(1)
        return schedules.mapNotNull { nextDay(it, first) }.minOrNull()?.atTime(REMIND_AT)?.atZone(now.zone)?.toInstant()
    }

    /** 이 일정의 알림이 [from] 이후 처음 오는 날. */
    private fun nextDay(schedule: Schedule, from: LocalDate): LocalDate? {
        val before = schedule.reminder.daysBefore ?: return null
        // 1월 1일의 하루 전처럼 해를 넘는 알림이 있어 다음 다음 해까지 본다
        return (from.year..from.year + YEARS_AHEAD)
            .mapNotNull { schedule.dayIn(it)?.minusDays(before) }
            .plus(listOfNotNull(schedule.date.minusDays(before)))
            .filter { it >= from }
            .minOrNull()
    }

    private const val YEARS_AHEAD = 2
}
