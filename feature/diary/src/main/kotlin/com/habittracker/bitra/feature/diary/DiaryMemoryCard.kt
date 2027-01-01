package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.MaruBuri
import com.habittracker.bitra.core.designsystem.theme.NightTones
import com.habittracker.bitra.core.designsystem.theme.textDp

/** 모아보기 맨 위의 한 토막: 일 년 전(없으면 한 달 전) 오늘 쓴 글의 첫머리. 누르면 그 글이 열린다. */
@Composable
internal fun MemoryCard(memory: DiaryMemory, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val title = when (memory.since) {
        DiaryMemory.Since.Year -> R.string.diary_memory_year
        DiaryMemory.Since.Month -> R.string.diary_memory_month
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .pageSides()
            .padding(vertical = 14.dp),
    ) {
        Text(text = stringResource(title), style = TitleStyle, color = TitleInk.now)
        Text(
            text = memory.entry.body,
            style = PageSmallText,
            color = PressInk,
            maxLines = MEMORY_LINES,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp, bottom = 18.dp),
        )
        PaperLine()
    }
}

private val TitleStyle = TextStyle(
    fontFamily = MaruBuri,
    fontSize = 12.textDp,
    lineHeight = 17.textDp,
)
private val TitleInk = DayNight(day = Color(0xFF8A6A50), night = NightTones.Clay)
private const val MEMORY_LINES = 3
