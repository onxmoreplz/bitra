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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDivider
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
import com.habittracker.bitra.core.designsystem.component.PickedDot
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.model.DiaryEntry
import java.time.LocalDate
import java.time.YearMonth

/**
 * 펼친 폴드·태블릿의 다이어리: 가는 세로선이 접히는 자리에 온다 (2027-01-01, 펼친 책의 그림을 바꿈).
 * 왼쪽에는 한 달과 이 달에 쓴 글, 오른쪽에는 고른 날의 글과 여는 버튼이 있다.
 */
@Composable
internal fun DiarySpread(
    month: YearMonth,
    selected: LocalDate,
    state: DiaryListState,
    onIntent: (DiaryListIntent) -> Unit,
    light: RoomLight,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.weight(1f).fillMaxHeight().padding(start = GridOuter, end = GridInner)) {
            DiaryMonth(
                month = month,
                state = state,
                onIntent = onIntent,
                dayHeight = SpreadDayHeight,
                light = light,
            )
            PaperLine(modifier = Modifier.padding(horizontal = GridInset).padding(top = LineTop, bottom = LineBottom))
            MonthEntries(state = state, onIntent = onIntent, modifier = Modifier.padding(horizontal = GridInset))
        }
        VerticalDivider(
            thickness = FoldLine,
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.padding(vertical = FoldLineInset),
        )
        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = TextSide, end = TextSide, bottom = DateBottom),
            ) {
                BigDate(date = selected, modifier = Modifier.weight(1f))
                OpenButton(state = state, onIntent = onIntent)
            }
            SelectedPreview(
                state = state,
                onIntent = onIntent,
                light = light,
                side = TextSide,
                modifier = Modifier.weight(1f),
            )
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

/** 글 한 편: 날짜와 그 아래 글의 첫 줄. 누르면 달력에서 그날을 고른 것과 같다. 고른 날에는 점을 찍는다. */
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
            if (isSelected) PickedDot(selected = true, modifier = Modifier.padding(end = EntryDotGap))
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
private val SpreadDayHeight = 58.dp

/** 화면 끝에서, 그리고 가운데 선에서 띄우는 폭. */
private val GridOuter = 18.dp
private val GridInner = 18.dp
private val TextSide = 32.dp
private val FoldLine = 0.8.dp
private val FoldLineInset = 24.dp
private val LineTop = 14.dp
private val LineBottom = 18.dp
private val DateBottom = 20.dp
private val EntryHeight = 58.dp
private val EntryDotGap = 6.dp
