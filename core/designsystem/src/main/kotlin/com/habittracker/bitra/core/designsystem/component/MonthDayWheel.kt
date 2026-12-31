package com.habittracker.bitra.core.designsystem.component

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.Month
import java.time.MonthDay
import java.time.format.TextStyle
import java.util.Locale

/**
 * 돌려서 고르는 월·일 (2026-12-31). [TimeWheel] 과 같은 바퀴이고 월과 일의 차례는 기기 언어를 따른다.
 * 달을 바꾸어 없는 날이 되면 그 달의 마지막 날로 옮긴다. 2월은 29일까지 고를 수 있다.
 */
@Composable
fun MonthDayWheel(
    date: MonthDay,
    onDateChange: (MonthDay) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = Locale.getDefault()
    val monthFirst = remember(locale) {
        val pattern = DateFormat.getBestDateTimePattern(locale, "MMMd")
        pattern.indexOfFirst { it == 'M' || it == 'L' } < pattern.indexOf('d')
    }
    val months = remember(locale) {
        WheelLabels(Month.entries.map { it.getDisplayName(TextStyle.SHORT_STANDALONE, locale) })
    }
    val length = date.month.maxLength()
    val days = remember(length) { WheelLabels((1..length).map(Int::toString)) }
    val current by rememberUpdatedState(date)
    val monthWheel: @Composable () -> Unit = {
        Wheel(
            labels = months,
            selected = date.monthValue - 1,
            cyclic = true,
            // with 은 없는 날을 그 달의 마지막 날로 맞춘다
            onSelect = { onDateChange(current.with(Month.of(it + 1))) },
            width = MONTH_WIDTH,
        )
    }
    Box(contentAlignment = Alignment.Center, modifier = modifier.fillMaxWidth().height(ROW_HEIGHT * VISIBLE_ROWS)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(ROW_HEIGHT)
                .background(WheelBand.now, RoundedCornerShape(BAND_CORNER)),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (monthFirst) {
                monthWheel()
                Spacer(modifier = Modifier.width(WHEEL_GAP))
            }
            // 바퀴는 처음 받은 날의 수로 돌아, 달의 길이가 바뀌면 새로 만든다
            key(length) {
                Wheel(
                    labels = days,
                    selected = date.dayOfMonth - 1,
                    cyclic = true,
                    onSelect = { onDateChange(MonthDay.of(current.month, it + 1)) },
                )
            }
            if (!monthFirst) {
                Spacer(modifier = Modifier.width(WHEEL_GAP))
                monthWheel()
            }
        }
    }
}

private val MONTH_WIDTH = 92.dp
private val WHEEL_GAP = 20.dp
