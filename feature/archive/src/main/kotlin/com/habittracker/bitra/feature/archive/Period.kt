package com.habittracker.bitra.feature.archive

import android.text.format.DateFormat
import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Formatter
import java.util.Locale

/**
 * 병을 채운 기간을 기기 언어의 차례로: "2026년 10월 2일 ~ 12월 9일", "Oct 2 – Dec 9, 2026". 하루에 다 채웠으면 그날만.
 * 두 날의 해가 같으면 해는 한 번만 나온다.
 */
@Composable
internal fun rememberPeriod(jar: ArchivedJarUi, zone: ZoneId): String {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    return remember(jar.firstAt, jar.lastAt, zone, locale) {
        DateUtils.formatDateRange(
            context,
            Formatter(StringBuilder(), locale),
            jar.firstAt.toEpochMilli(),
            jar.lastAt.toEpochMilli(),
            DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH or DateUtils.FORMAT_SHOW_YEAR,
            zone.id,
        ).toString()
    }
}

/** 작은 병 아래에 들어가는 짧은 기간: "10/2 – 12/9". */
@Composable
internal fun rememberShortPeriod(jar: ArchivedJarUi, zone: ZoneId): String {
    val format = rememberShortDate()
    return remember(jar.firstAt, jar.lastAt, zone, format) {
        listOf(jar.firstAt, jar.lastAt).map { format.format(it.atZone(zone)) }.distinct().joinToString(" – ")
    }
}

/** 달과 날만 짧게: "12/9". */
@Composable
internal fun rememberShortDate(): DateTimeFormatter {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale) {
        // 한국어 기본 짧은 형식은 "12. 6." 이라 "12/6" 으로 정한다. 다른 언어는 월·일 순서가 달라 기기 형식을 따른다
        val korean = locale.language == Locale.KOREAN.language
        val pattern = if (korean) "M/d" else DateFormat.getBestDateTimePattern(locale, "Md")
        DateTimeFormatter.ofPattern(pattern, locale)
    }
}
