package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BeadDot
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.DiaryEntry
import java.time.LocalDate
import java.time.YearMonth

/**
 * 펼친 폴드·태블릿의 다이어리: 화면 전체가 펼친 책이고 골이 접히는 자리에 온다 (2026-12-28).
 * 왼쪽 쪽에는 한 달과 이 달에 쓴 글, 오른쪽 쪽에는 고른 날의 글과 여는 버튼이 있다.
 */
@Composable
internal fun DiarySpread(
    month: YearMonth,
    selected: LocalDate,
    state: DiaryListState,
    onIntent: (DiaryListIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.weight(1f).fillMaxHeight().padding(start = GridOuter, end = GridInner)) {
            DiaryMonth(month = month, state = state, onIntent = onIntent, dayHeight = SpreadDayHeight)
            PaperLine(modifier = Modifier.padding(horizontal = GridInset).padding(top = LineTop, bottom = LineBottom))
            MonthEntries(state = state, onIntent = onIntent, modifier = Modifier.padding(horizontal = GridInset))
        }
        Column(modifier = Modifier.weight(1f).fillMaxHeight().padding(start = TextInner, end = TextOuter)) {
            BigDate(date = selected, modifier = Modifier.padding(bottom = DateBottom))
            SelectedPreview(state = state, onIntent = onIntent, modifier = Modifier.weight(1f))
            if (state.canOpenSelected) {
                OpenButton(
                    state = state,
                    onIntent = onIntent,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
        }
    }
}

/** 이 달에 쓴 글. 들어가는 만큼만 보이고 나머지는 "모아보기"에 있다. */
@Composable
private fun MonthEntries(
    state: DiaryListState,
    onIntent: (DiaryListIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val written = remember(state.entries, state.month) { state.monthEntries }
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val room = (maxHeight / EntryHeight).toInt()
        Column {
            if (written.isEmpty() && room > 0) {
                Text(text = stringResource(R.string.diary_month_empty), style = PageSmallText, color = PressSoft)
            }
            written.take(room).forEach { entry ->
                EntryLine(
                    entry = entry,
                    isSelected = entry.date == state.selected,
                    onClick = { onIntent(DiaryListIntent.SelectDate(entry.date)) },
                )
            }
        }
    }
}

/** 글 한 편: 날짜와 그 아래 글의 첫 줄. 누르면 달력에서 그날을 고른 것과 같다. 고른 날에는 구슬이 놓인다. */
@Composable
private fun EntryLine(entry: DiaryEntry, isSelected: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(EntryHeight)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { selected = isSelected },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isSelected) BeadDot(BeadColor.WOOD, size = EntryBead, modifier = Modifier.padding(end = EntryBeadGap))
            Text(text = shortDate(entry.date), style = EntryDateStyle, color = PressSoft)
        }
        Text(
            text = remember(entry.body) { entry.body.lineSequence().first(String::isNotBlank) },
            style = PageSmallText,
            color = PressInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private val EntryDateStyle = PageSmallText.copy(fontSize = 12.textDp, lineHeight = 18.textDp)
private val SpreadDayHeight = 44.dp

/** 화면 끝에서, 그리고 골에서 띄우는 폭. */
private val GridOuter = 18.dp
private val GridInner = 30.dp
private val TextInner = 44.dp
private val TextOuter = 32.dp
private val LineTop = 14.dp
private val LineBottom = 18.dp
private val DateBottom = 20.dp
private val EntryHeight = 58.dp
private val EntryBead = 7.dp
private val EntryBeadGap = 6.dp
