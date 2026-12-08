package com.habittracker.bitra.feature.habitdetail

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.BeadDrop
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** 한 해 보기의 월 단위 보기: 11월, 3일을 고른 모습. */
@Preview(widthDp = 390, heightDp = 900)
@Composable
internal fun MonthBoardPagePreview() {
    val today = LocalDate.of(2026, 12, 3)
    val zone = ZoneId.of("Asia/Seoul")
    val picked = LocalDate.of(2026, 11, 3)
    val days = (0 until 337 step 3).map { LocalDate.of(2026, 1, 1).plusDays(it.toLong()) }
    val drops = days.map { it.atTime(7, 12).atZone(zone).toInstant() } + Instant.parse("2026-11-03T12:40:00Z")
    val state = HabitDetailState(
        isLoading = false,
        today = today,
        zone = zone,
        startDate = LocalDate.of(2026, 1, 1),
        boardYear = 2026,
        boardMonth = 11,
        selectedBoardDay = picked,
        beadsByDay = days.associateWith { 1 } + (picked to 2),
        drops = drops.mapIndexed { i, at ->
            BeadDrop("b$i", "h", at, note = if (i == drops.lastIndex) "Read on the subway, 20 pages" else null)
        },
    )
    HabitTrackerTheme {
        YearBoardPage(state = state, beadDays = BeadDays(state.beadsByDay.keys), onIntent = {})
    }
}

/** 월 단위 보기의 이번 달(12월): 2일에 시작해 8일(오늘)까지. 시작 전과 앞으로 올 날은 조각 없이 흐리게 보인다. */
@Preview(widthDp = 390, heightDp = 900)
@Composable
internal fun MonthBoardCurrentPreview() {
    val today = LocalDate.of(2026, 12, 8)
    val zone = ZoneId.of("Asia/Seoul")
    val days = listOf(1, 2, 3, 5, 6, 8).map { LocalDate.of(2026, 12, it) }
    val state = HabitDetailState(
        isLoading = false,
        today = today,
        zone = zone,
        startDate = LocalDate.of(2026, 12, 2),
        boardYear = 2026,
        boardMonth = 12,
        selectedBoardDay = today,
        beadsByDay = days.associateWith { 1 },
        drops = days.mapIndexed { i, day -> BeadDrop("c$i", "h", day.atTime(7, 12).atZone(zone).toInstant()) },
    )
    HabitTrackerTheme {
        YearBoardPage(state = state, beadDays = BeadDays(state.beadsByDay.keys), onIntent = {})
    }
}
