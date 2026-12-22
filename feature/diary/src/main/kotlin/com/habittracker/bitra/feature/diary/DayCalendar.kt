package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/**
 * 글 화면 위쪽의 작은 하루 달력 (2026-12-22): 목록의 달력과 같은 종이·받침에 쓰고 있는 날 하루만 크게 찍는다.
 * 날짜를 고르는 달력이 아니라서 누를 수 없고, 같은 날짜가 노트에 글로 있어 화면 읽기에서는 건너뛴다.
 */
@Composable
internal fun DayCalendar(date: LocalDate, modifier: Modifier = Modifier) {
    val locale = Locale.getDefault()
    PaperOnStand(
        card = ImageBitmap.imageResource(R.drawable.diary_day_card),
        stand = ImageBitmap.imageResource(R.drawable.diary_day_stand),
        desk = DayDesk,
        modifier = modifier.clearAndSetSemantics {},
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize(),
        ) {
            Text(
                text = date.month.getDisplayName(TextStyle.FULL_STANDALONE, locale),
                style = MaterialTheme.typography.titleSmall.copy(shadow = Pressed),
                color = PressSoft,
            )
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.displaySmall.copy(shadow = Pressed),
                color = PressInk,
            )
            Text(
                text = date.dayOfWeek.getDisplayName(TextStyle.FULL, locale),
                style = MaterialTheme.typography.labelMedium.copy(shadow = Pressed),
                color = PressSoft,
            )
        }
    }
}

private val DayDesk = DeskSize(
    width = 207.dp,
    height = 199.dp,
    standTop = 102.3.dp,
    paperLeft = 31.dp,
    paperTop = 10.dp,
    paperWidth = 145.2.dp,
    paperHeight = 122.dp,
)
