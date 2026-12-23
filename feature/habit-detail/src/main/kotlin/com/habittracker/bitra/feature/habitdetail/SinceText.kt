package com.habittracker.bitra.feature.habitdetail

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** 시작한 날 글줄 (영어 "Since December 2", 한국어 "12월 2일부터"). 올해가 아니면 해도 적는다. */
@Composable
internal fun sinceText(startDate: LocalDate, today: LocalDate?): String {
    val locale = LocalConfiguration.current.locales[0]
    val skeleton = if (today == null || startDate.year == today.year) "MMMMd" else "yMMMMd"
    val format = remember(locale, skeleton) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
    }
    return stringResource(R.string.habit_detail_since, format.format(startDate))
}
