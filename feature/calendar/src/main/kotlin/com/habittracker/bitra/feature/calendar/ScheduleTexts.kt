package com.habittracker.bitra.feature.calendar

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.habittracker.bitra.core.model.Schedule
import com.habittracker.bitra.core.model.ScheduleReminder
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** 이름 아래 작은 글: 언제(여러 날이면 시작과 끝 날짜), 매년 반복, 알림. */
@Composable
internal fun scheduleDetail(schedule: Schedule, day: LocalDate): String = listOfNotNull(
    if (schedule.moreDays > 0) {
        spanText(schedule, schedule.startCovering(day) ?: schedule.date)
    } else {
        hoursText(schedule)
    },
    if (schedule.yearly) stringResource(R.string.calendar_detail_yearly) else null,
    when (schedule.reminder) {
        ScheduleReminder.NONE -> null
        ScheduleReminder.SAME_DAY -> stringResource(R.string.calendar_detail_same_day)
        ScheduleReminder.DAY_BEFORE -> stringResource(R.string.calendar_detail_day_before)
    },
).joinToString(DETAIL_SEPARATOR)

/** "하루 종일", "오후 7:00", "오후 7:00 – 오후 9:00". */
@Composable
private fun hoursText(schedule: Schedule): String {
    val start = schedule.time?.let { rememberTimeText(it) }
    val end = schedule.endTime?.let { rememberTimeText(it) }
    return when {
        start == null -> stringResource(R.string.calendar_all_day)
        end == null -> start
        else -> stringResource(R.string.calendar_range, start, end)
    }
}

/** "12월 12일 – 12월 15일". 시각이 있으면 날짜 뒤에 붙인다. */
@Composable
private fun spanText(schedule: Schedule, start: LocalDate): String {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) { dayFormatter(locale, SPAN_PATTERN) }
    val from = listOfNotNull(formatter.format(start), schedule.time?.let { rememberTimeText(it) })
    val to = listOfNotNull(
        formatter.format(start.plusDays(schedule.moreDays)),
        schedule.endTime?.let { rememberTimeText(it) },
    )
    return stringResource(R.string.calendar_range, from.joinToString(" "), to.joinToString(" "))
}

/** 기기 언어의 "12월 24일 목요일" / "Thursday, Dec 24". [skeleton] 은 넣을 항목이다. */
internal fun dayFormatter(locale: Locale, skeleton: String): DateTimeFormatter =
    DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)

@Composable
internal fun rememberTimeText(time: LocalTime): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(time, locale) {
        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale).format(time)
    }
}

internal const val DETAIL_SEPARATOR = " · "
private const val SPAN_PATTERN = "MMMd"
