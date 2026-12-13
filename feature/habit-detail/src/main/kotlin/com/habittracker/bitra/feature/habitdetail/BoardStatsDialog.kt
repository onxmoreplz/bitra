package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

/**
 * 기록 요약 네 칸(구슬·담은 날·지금 연속·가장 긴 연속). 연 보기·월 보기의 ⋯ 메뉴에서 연다 (2026-12-11).
 * 연 보기를 보고 있으면 그 해, 월 보기를 보고 있으면 그 달의 값이다 (`HabitDetailState.boardStats`).
 */
@Composable
internal fun BoardStatsDialog(stats: YearStats, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .background(Color.White, RoundedCornerShape(CARD_CORNER))
                .padding(vertical = 20.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.habit_detail_stats_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 16.dp),
            )
            Row(modifier = Modifier.fillMaxWidth()) {
                StatCell(stats.beads, stringResource(R.string.habit_detail_stat_beads), Modifier.weight(1f))
                StatCell(stats.days, stringResource(R.string.habit_detail_stat_days), Modifier.weight(1f))
                StatCell(stats.currentStreak, stringResource(R.string.habit_detail_stat_current), Modifier.weight(1f))
                StatCell(stats.bestStreak, stringResource(R.string.habit_detail_stat_best), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StatCell(value: Int, label: String, modifier: Modifier = Modifier) {
    // TalkBack이 숫자와 이름을 한 번에 읽도록 묶는다
    Column(
        modifier = modifier.semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = value.toString(), style = MaterialTheme.typography.headlineSmall)
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

internal val CARD_CORNER = 20.dp
internal val CardFill = Color(0xFFFFFFFF)
