package com.habittracker.bitra.feature.calendar

import androidx.compose.runtime.Immutable

/** 달력 아래 목록의 한 줄에 적을 글. [until] 은 [lead] 아래에 옅게 적는 끝나는 시각이다. */
@Immutable
internal class DayLines(val lead: String, val title: String, val until: String? = null, val detail: String? = null)
