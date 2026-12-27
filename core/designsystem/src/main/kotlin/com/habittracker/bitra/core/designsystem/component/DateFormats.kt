package com.habittracker.bitra.core.designsystem.component

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.time.format.DateTimeFormatter

/** 기기 언어의 차례로 적는 날짜 형식. */
@Composable
fun rememberDateFormat(skeleton: String): DateTimeFormatter {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale, skeleton) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
    }
}

/** 기기의 12·24시간 설정을 따르는 시각 "7:12 AM" / "07:12". */
@Composable
fun rememberTimeFormat(): DateTimeFormatter =
    rememberDateFormat(if (DateFormat.is24HourFormat(LocalContext.current)) "Hm" else "hm")
