package com.habittracker.bitra.feature.diary

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** 기기 언어에 맞는 긴 날짜: "12월 12일 토요일" / "Saturday, December 12". */
@Composable
internal fun rememberLongDate(date: LocalDate): String {
    val locale = Locale.getDefault()
    return remember(date, locale) {
        val pattern = DateFormat.getBestDateTimePattern(locale, "MMMMdEEEE")
        date.format(DateTimeFormatter.ofPattern(pattern, locale))
    }
}

/** 글 목록의 짧은 날짜: "12/23 (수)". 모아보기와 펼친 노트의 왼쪽 쪽이 같이 쓴다. */
@Composable
internal fun shortDate(date: LocalDate): String = stringResource(
    R.string.diary_feed_day,
    date.monthValue,
    date.dayOfMonth,
    date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
)
