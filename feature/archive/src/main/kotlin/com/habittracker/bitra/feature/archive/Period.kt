package com.habittracker.bitra.feature.archive

import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.time.ZoneId
import java.util.Formatter

/**
 * 병을 채운 기간을 기기 언어의 차례로: "10월 2일 ~ 12월 9일", "Oct 2 – Dec 9, 2026". 하루에 다 채웠으면 그날만.
 * [withYear] 면 해도 적는다. 두 날의 해가 같으면 한 번만 나온다.
 */
@Composable
internal fun rememberPeriod(jar: ArchivedJarUi, zone: ZoneId, withYear: Boolean): String {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    return remember(jar.firstAt, jar.lastAt, zone, withYear, locale) {
        val year = if (withYear) DateUtils.FORMAT_SHOW_YEAR else DateUtils.FORMAT_NO_YEAR
        DateUtils.formatDateRange(
            context,
            Formatter(StringBuilder(), locale),
            jar.firstAt.toEpochMilli(),
            jar.lastAt.toEpochMilli(),
            DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH or year,
            zone.id,
        ).toString()
    }
}
