package com.habittracker.bitra.feature.diary

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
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

@Composable
internal fun rememberTimeOfDay(instant: Instant): String {
    val locale = Locale.getDefault()
    return remember(instant, locale) {
        val formatter = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)
        formatter.format(instant.atZone(ZoneId.systemDefault()))
    }
}
