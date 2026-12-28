package com.habittracker.bitra.feature.diary

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.designsystem.theme.MaruBuri
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.time.format.TextStyle as DayStyle

/**
 * 종이의 첫 줄 오른쪽 위에 고정된 날짜. 본문과 헷갈리지 않게 작은 세리프 숫자를 자간을 넓혀 적고, 요일은 더 작고 옅은 갈색으로
 * 곁들인다 (2026-12-22 요청: 작게, 날짜임이 분명하게). 화면 낭독기는 긴 날짜로 읽는다.
 */
@Composable
internal fun PageDate(date: LocalDate) {
    val spoken = rememberLongDate(date)
    val line = with(LocalDensity.current) { PageText.lineHeight.toDp() }
    Box(contentAlignment = Alignment.BottomEnd, modifier = Modifier.fillMaxWidth().height(line)) {
        Text(
            text = rememberStampedDate(date),
            style = DateStyle,
            maxLines = 1,
            modifier = Modifier.padding(bottom = AboveRule).semantics { contentDescription = spoken },
        )
    }
}

/** "2026. 12. 12.  토" / "12/12/2026  SAT". 순서와 구분 기호는 기기 언어를 따른다. */
@Composable
private fun rememberStampedDate(date: LocalDate) = remember(date, Locale.getDefault()) {
    val locale = Locale.getDefault()
    val numbers = date.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "yMMdd"), locale))
    buildAnnotatedString {
        append(numbers.trimEnd('.'))
        withStyle(SpanStyle(color = DayInk, fontSize = DaySize)) {
            append("   " + date.dayOfWeek.getDisplayName(DayStyle.SHORT, locale).uppercase(locale))
        }
    }
}

private val DateStyle = TextStyle(
    fontFamily = MaruBuri,
    fontSize = 12.textDp,
    lineHeight = 16.textDp,
    letterSpacing = 1.4.textDp,
    color = PressSoft,
)
private val DayInk = Color(0xFFA98B72)
private val DaySize = 10.textDp
private val AboveRule = 5.dp
