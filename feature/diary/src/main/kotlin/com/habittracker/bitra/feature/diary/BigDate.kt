package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.asDateTitle
import com.habittracker.bitra.core.designsystem.theme.Fraunces
import com.habittracker.bitra.core.designsystem.theme.MaruBuri
import com.habittracker.bitra.core.designsystem.theme.textDp
import java.time.LocalDate
import java.time.format.TextStyle as DateNameStyle
import java.util.Locale

/**
 * 한 쪽의 머리에 놓인 날짜 (2026-12-28): 크고 가는 숫자 하나와, 그 옆에 달과 요일 두 줄. 화면 낭독기는 긴 날짜로 읽는다.
 * 글과 같은 종이에 있어 글을 스크롤하면 함께 올라간다.
 */
@Composable
internal fun BigDate(date: LocalDate, modifier: Modifier = Modifier) {
    val spoken = rememberLongDate(date)
    val locale = Locale.getDefault()
    Row(
        modifier = modifier.clearAndSetSemantics {
            contentDescription = spoken
            heading()
        },
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            style = DayStyle,
            color = PressInk,
            softWrap = false,
            modifier = Modifier.alignByBaseline(),
        )
        Column(modifier = Modifier.alignBy(LastBaseline).padding(start = 16.dp)) {
            Text(
                text = date.month.getDisplayName(DateNameStyle.FULL_STANDALONE, locale).asDateTitle(locale),
                style = NameStyle,
                color = PressSoft,
                maxLines = 1,
            )
            Text(
                text = date.dayOfWeek.getDisplayName(DateNameStyle.FULL_STANDALONE, locale).asDateTitle(locale),
                style = NameStyle,
                color = PressSoft,
                maxLines = 1,
            )
        }
    }
}

private val DayStyle = TextStyle(fontFamily = Fraunces, fontSize = 88.textDp, lineHeight = 96.textDp)
private val NameStyle = TextStyle(fontFamily = MaruBuri, fontSize = 16.textDp, lineHeight = 24.textDp)
