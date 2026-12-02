package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraRoundButton
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * 기록판의 해에 구슬을 담은 날짜·시간 내역. 최근 것부터 [HabitDetailState.HISTORY_PAGE_SIZE]개씩 쪽으로 나눠 보여준다.
 * 고정 줄 수만큼 자리를 잡아, 쪽을 넘겨도 대화상자 높이가 변하지 않는다.
 */
@Composable
internal fun BeadHistory(
    state: HabitDetailState,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    // 기기 언어에 맞는 날짜·시간 표기 (영어 "Dec 2, 2026, 9:41 PM", 한국어 "2026. 12. 2. 오후 9:41")
    val format = remember(state.zone) {
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withZone(state.zone)
    }
    val items = state.historyPageItems
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.habit_detail_history_title),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (items.isEmpty()) {
            Text(
                text = stringResource(R.string.habit_detail_history_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        }
        repeat(HabitDetailState.HISTORY_PAGE_SIZE) { row ->
            HistoryRow(entry = items.getOrNull(row), format = format)
        }
        HistoryPager(state = state, onIntent = onIntent)
    }
}

/** 내역 한 줄. [entry]가 없으면 높이만 차지해 쪽마다 대화상자 높이가 같게 한다. */
@Composable
private fun HistoryRow(
    entry: BeadHistoryEntry?,
    format: DateTimeFormatter,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .height(HISTORY_ROW_HEIGHT),
    ) {
        if (entry != null) {
            Text(text = format.format(entry.droppedAt), style = MaterialTheme.typography.bodyMedium)
            Text(
                text = stringResource(R.string.habit_detail_history_number, entry.number),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HistoryPager(
    state: HabitDetailState,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BitraRoundButton(
            symbol = "‹",
            contentDescription = stringResource(R.string.habit_detail_history_previous),
            onClick = { onIntent(HabitDetailIntent.ShowPreviousHistoryPage) },
            enabled = state.historyPage > 0,
        )
        Text(
            text = stringResource(
                R.string.habit_detail_history_page,
                state.historyPage + 1,
                state.historyPageCount,
            ),
            style = MaterialTheme.typography.labelMedium,
        )
        BitraRoundButton(
            symbol = "›",
            contentDescription = stringResource(R.string.habit_detail_history_next),
            onClick = { onIntent(HabitDetailIntent.ShowNextHistoryPage) },
            enabled = state.historyPage < state.historyPageCount - 1,
        )
    }
}

private val HISTORY_ROW_HEIGHT = 32.dp
