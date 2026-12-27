package com.habittracker.bitra.feature.habitdetail

import android.text.format.DateFormat
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.habittracker.bitra.core.designsystem.theme.textDp
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** 담기 시작한 날. 벽 왼쪽 위 빈 자리에 큰 숫자와 마주 보게 작게 적는다 (2026-12-27 사용자 요청, 서랍의 이름 아래에서 옮김). */
@Composable
internal fun SinceLine(startDate: LocalDate, today: LocalDate?, modifier: Modifier = Modifier) {
    Text(
        text = sinceText(startDate, today),
        style = MaterialTheme.typography.titleMedium.copy(fontSize = SinceSize, lineHeight = SinceLineHeight),
        color = SinceInk,
        maxLines = 1,
        modifier = modifier,
    )
}

/** 시작한 날 글줄 (영어 "Since December 2", 한국어 "12월 2일부터"). 올해가 아니면 해도 적는다. */
@Composable
private fun sinceText(startDate: LocalDate, today: LocalDate?): String {
    val locale = LocalConfiguration.current.locales[0]
    val skeleton = if (today == null || startDate.year == today.year) "MMMMd" else "yMMMMd"
    val format = remember(locale, skeleton) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
    }
    return stringResource(R.string.habit_detail_since, format.format(startDate))
}

private val SinceSize = 13.textDp
private val SinceLineHeight = 18.textDp
private val SinceInk = Color(0xFF84705C)
