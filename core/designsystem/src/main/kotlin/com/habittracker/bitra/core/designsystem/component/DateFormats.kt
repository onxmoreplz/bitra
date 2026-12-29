package com.habittracker.bitra.core.designsystem.component

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.time.format.DateTimeFormatter
import java.util.Locale

/** 기기 언어의 차례로 적는 날짜 형식. */
@Composable
fun rememberDateFormat(skeleton: String): DateTimeFormatter {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale, skeleton) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
    }
}

/**
 * 줄 맨 앞에 홀로 놓인 달·요일 이름. 스페인어는 문장 안에서 소문자("diciembre")라 그대로 두면 제목이 소문자로 시작한다.
 * 한국어·영어·일본어·중국어는 바뀌지 않는다 (2026-12-29).
 */
fun String.asDateTitle(locale: Locale): String =
    replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }

/** 기기의 12·24시간 설정을 따르는 시각 "7:12 AM" / "07:12". */
@Composable
fun rememberTimeFormat(): DateTimeFormatter =
    rememberDateFormat(if (DateFormat.is24HourFormat(LocalContext.current)) "Hm" else "hm")
