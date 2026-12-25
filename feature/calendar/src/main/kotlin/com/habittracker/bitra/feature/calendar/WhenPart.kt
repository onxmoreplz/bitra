package com.habittracker.bitra.feature.calendar

import androidx.compose.runtime.Immutable
import java.time.LocalDate

/** 언제 고르기에서 펼친 곳. 한 번에 하나만 펼친다. */
internal enum class WhenPart { START_DATE, START_TIME, END_DATE, END_TIME }

/** 고른 기간. 하루면 두 날이 같다. */
@Immutable
internal data class PickedRange(val start: LocalDate, val end: LocalDate)
