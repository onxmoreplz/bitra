package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.designsystem.component.BitraSheetHandle
import com.habittracker.bitra.core.designsystem.component.rememberCloseUpLight
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.DayPart
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

/* 기록 화면의 프리뷰. 캡처 테스트(TEST-05)도 이 프리뷰를 그린다. */

private val Today: LocalDate = LocalDate.of(2026, 12, 24)
private val Zone: ZoneId = ZoneId.of("Asia/Seoul")

private val PreviewNotes = mapOf(
    0 to "Merry Christmas Eve. Still did it.",
    8 to "Almost forgot. Glad I didn\u2019t.",
    33 to "Finished the chapter I kept skipping",
    58 to "Rainy day, did it anyway",
    90 to "Read on the subway, 20 pages",
)

private const val SCATTER = 7919
private const val ODDS = 101
private const val STREAK = 6
private const val SKIP_WEEKDAY = 24
private const val SKIP_WEEKEND = 52
private const val FIRST_HOUR = 6
private const val HOURS_APART = 5
private const val MINUTES = 60

/** [start] 부터 오늘까지의 기록. 어쩌다 빠지고 주말은 더 자주 빠지되, 늘 같은 그림이 나온다. */
private fun previewHistory(start: LocalDate, limit: Int = 3): HabitDetailState {
    val days = generateSequence(start) { it.plusDays(1) }.takeWhile { it <= Today }.toList()
    val drops = days.flatMap { day ->
        val ago = (Today.toEpochDay() - day.toEpochDay()).toInt()
        val chance = (day.toEpochDay() * SCATTER % ODDS).toInt()
        val weekend = day.dayOfWeek >= DayOfWeek.SATURDAY
        val count = when {
            ago < STREAK || ago in PreviewNotes -> 1 + chance % limit
            chance < (if (weekend) SKIP_WEEKEND else SKIP_WEEKDAY) -> 0
            else -> 1 + chance % limit
        }
        List(count) { nth ->
            val at = day.atTime(FIRST_HOUR + nth * HOURS_APART + chance % 2, chance % MINUTES).atZone(Zone).toInstant()
            BeadDrop("$day-$nth", "h", at, note = PreviewNotes[ago].takeIf { nth == 0 })
        }
    }
    return HabitDetailState(
        isLoading = false,
        title = "Morning stretch",
        dailyLimit = limit,
        startDate = start,
        today = Today,
        zone = Zone,
        boardYear = Today.year,
        beadsByDay = drops.groupingBy { it.droppedAt.atZone(Zone).toLocalDate() }.eachCount(),
        drops = drops,
        totalBeads = drops.size,
    )
}

@Preview(widthDp = 411, heightDp = 2400)
@Composable
internal fun HistoryPagePreview() {
    HabitTrackerTheme { HistoryPage(state = previewHistory(LocalDate.of(2026, 3, 9)), onIntent = {}) }
}

/** 밤과 땅거미에 보는 기록: 상세 화면의 벽이 이어진다 (2026-12-28). */
@Preview(widthDp = 411, heightDp = 2400)
@Composable
internal fun HistoryNightPreview() = HistoryAt(DayPart.NIGHT, previewHistory(LocalDate.of(2026, 3, 9)))

@Preview(widthDp = 411, heightDp = 2400)
@Composable
internal fun HistoryDuskPreview() = HistoryAt(DayPart.DUSK, previewHistory(LocalDate.of(2026, 3, 9)))

@Composable
private fun HistoryAt(dayPart: DayPart, state: HabitDetailState) {
    HabitTrackerTheme(night = dayPart == DayPart.NIGHT) {
        HistoryPage(state = state, onIntent = {}, light = rememberCloseUpLight(dayPart))
    }
}

/** 시작한 지 이틀: 가장 비기 쉬운 화면이다. */
@Preview(widthDp = 411, heightDp = 1000)
@Composable
internal fun HistorySecondDayPreview() {
    HabitTrackerTheme { HistoryPage(state = previewHistory(Today.minusDays(1)), onIntent = {}) }
}

/** 이달에 막 시작한 사람: 달력 하나만 있다. */
@Preview(widthDp = 411, heightDp = 1400)
@Composable
internal fun HistoryFirstMonthPreview() {
    HabitTrackerTheme { HistoryPage(state = previewHistory(LocalDate.of(2026, 12, 9), limit = 1), onIntent = {}) }
}

/** 아직 한 알도 담지 않았다. */
@Preview
@Composable
internal fun HistoryEmptyPreview() {
    val state = previewHistory(Today).copy(drops = emptyList(), beadsByDay = emptyMap(), totalBeads = 0)
    HabitTrackerTheme { HistoryPage(state = state, onIntent = {}) }
}

/** 구슬을 눌러 연 하루. */
@Preview
@Composable
internal fun HistoryDayPreview() {
    val state = previewHistory(LocalDate.of(2026, 12, 9)).copy(selectedBoardDay = Today)
    HabitTrackerTheme {
        Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
            BitraSheetHandle(modifier = Modifier.align(Alignment.CenterHorizontally))
            HistoryDayContent(state = state, onIntent = {})
        }
    }
}
