package com.habittracker.bitra.feature.calendar

import androidx.compose.runtime.Immutable
import com.habittracker.bitra.core.model.DayMarks
import java.time.LocalDate

/** 날짜 하나를 어떻게 보일지 정하는 것. */
@Immutable
internal class DayLook(
    val day: LocalDate,
    val marks: DayMarks,
    val content: DayContent,
    val isSelected: Boolean,
    today: LocalDate,
) {
    val isToday = day == today
    val isPast = day < today
}
