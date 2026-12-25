package com.habittracker.bitra.core.model

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

/**
 * 달력에 적은 일정 하나 (2026-12-22). 생일 같은 특별한 날([kind])도 일정이다. 하루에 여러 개를 둘 수 있고, [time] 이 없으면 하루 종일이다.
 * 여러 날에 걸치면 [moreDays] 가 0 보다 크다 (2026-12-24).
 * 지우면 물리 삭제하지 않고 [deletedAt] 을 찍는다: 다른 기기의 옛 사본과 합칠 때 되살아나지 않게 (ARCH-05 와 같은 이유).
 */
data class Schedule(
    val id: String,
    val date: LocalDate,
    val time: LocalTime?,
    val title: String,
    val createdAt: Instant,
    val updatedAt: Instant = createdAt,
    val deletedAt: Instant? = null,
    val kind: ScheduleKind = ScheduleKind.EVENT,
    /** 매년 같은 날에 되풀이한다. [date] 는 처음 적은 날이고, 그 전 해에는 나타나지 않는다. */
    val yearly: Boolean = false,
    val reminder: ScheduleReminder = ScheduleReminder.NONE,
    /** 시작한 날 뒤로 더 이어지는 날 수. 하루짜리는 0. 마지막 날을 따로 두지 않아 시작일을 옮겨도 길이가 그대로다. */
    val moreDays: Long = 0,
    /** 마지막 날에 끝나는 시각. 하루 종일이거나 2026-12-24 전에 적어 끝을 정하지 않았으면 null. */
    val endTime: LocalTime? = null,
) : Syncable {
    override val syncId: String get() = id
    override val syncUpdatedAt: Instant get() = updatedAt
    val isActive: Boolean get() = deletedAt == null

    /** 이 일정이 [year] 년에 시작하는 날. 2월 29일은 평년에 28일로 본다. 그 해에 오지 않으면 null. */
    fun dayIn(year: Int): LocalDate? = when {
        year == date.year -> date
        yearly && year > date.year -> date.withYear(year)
        else -> null
    }

    /** [day] 에 시작하나. 알림은 이날을 기준으로 한 번만 울린다. */
    fun startsOn(day: LocalDate): Boolean = dayIn(day.year) == day

    /** [day] 에 걸쳐 있는 회차가 시작한 날. 걸쳐 있지 않으면 null. 해를 넘겨 이어질 수 있어 전해에 시작한 것도 본다. */
    fun startCovering(day: LocalDate): LocalDate? =
        listOf(day.year, day.year - 1).mapNotNull(::dayIn).firstOrNull { day >= it && day <= it.plusDays(moreDays) }

    companion object {
        /** 일정 이름의 최대 글자 수. 서버 보안 규칙(`firebase/firestore.rules`)도 같은 값을 쓴다. */
        const val MAX_LENGTH = 60

        /** 한 일정이 걸칠 수 있는 가장 긴 날 수(시작일 빼고). 해마다 되풀이해도 다음 회차와 겹치지 않는다. */
        const val MAX_MORE_DAYS = 364L

        /** 날짜 순, 같은 날은 하루 종일 → 이른 시각 순, 그래도 같으면 먼저 적은 순. */
        val ORDER: Comparator<Schedule> =
            compareBy<Schedule> { it.date }.thenBy(nullsFirst()) { it.time }.thenBy { it.createdAt }

        /** 한 줄로 다듬고 [MAX_LENGTH] 자로 자른다 (이모지를 반만 남기지 않는다). */
        fun normalize(text: String): String = clip(text.replace(LINE_BREAKS, " ").trim()).trimEnd()

        fun clip(text: String): String {
            if (text.length <= MAX_LENGTH) return text
            val end = if (text[MAX_LENGTH - 1].isHighSurrogate()) MAX_LENGTH - 1 else MAX_LENGTH
            return text.substring(0, end)
        }

        private val LINE_BREAKS = Regex("[\\r\\n]+")
    }
}
