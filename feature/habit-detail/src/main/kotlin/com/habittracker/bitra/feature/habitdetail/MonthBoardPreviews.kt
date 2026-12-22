package com.habittracker.bitra.feature.habitdetail

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.BeadStyle
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private val SeoulZone = ZoneId.of("Asia/Seoul")
private const val PREVIEW_YEAR = 2026
private const val PREVIEW_MONTH = 12
private const val FIRST_BEAD_HOUR = 21
private const val BEAD_MINUTE = 34
private const val LAST_HOUR_STEP = 2

private fun decemberState(today: Int, picked: Int?, beadDays: Map<Int, Int>, startDay: Int = 1): HabitDetailState {
    val drops = beadDays.flatMap { (day, count) ->
        (0 until count).map { i ->
            val hourStep = i.coerceAtMost(LAST_HOUR_STEP) // 밤 12시를 넘기지 않게, 그 뒤 구슬은 분만 늦춘다
            val at = LocalDate.of(PREVIEW_YEAR, PREVIEW_MONTH, day)
                .atTime(FIRST_BEAD_HOUR + hourStep, BEAD_MINUTE + i - hourStep)
                .atZone(SeoulZone)
                .toInstant()
            BeadDrop("d$day-$i", "h", at, note = "Push-ups, 20 reps".takeIf { day == picked && i == 0 })
        }
    }
    return HabitDetailState(
        isLoading = false,
        today = LocalDate.of(PREVIEW_YEAR, PREVIEW_MONTH, today),
        zone = SeoulZone,
        startDate = LocalDate.of(PREVIEW_YEAR, PREVIEW_MONTH, startDay),
        boardYear = PREVIEW_YEAR,
        boardMonth = PREVIEW_MONTH,
        selectedBoardDay = picked?.let { LocalDate.of(PREVIEW_YEAR, PREVIEW_MONTH, it) },
        beadsByDay = beadDays.mapKeys { LocalDate.of(PREVIEW_YEAR, PREVIEW_MONTH, it.key) },
        drops = drops,
        beadStyle = BeadStyle.WOOD,
    )
}

@Composable
private fun MonthPreviewFrame(state: HabitDetailState) {
    HabitTrackerTheme {
        MonthBoardPage(state = state, onIntent = {})
    }
}

/** 월 보기 (2026-12-14 시안): 12월 14일(오늘), 1~8일에 구슬. 8일(메모 있음)을 골라 시트에 구슬 줄이 보인다. */
@Preview(widthDp = 390, heightDp = 805)
@Composable
internal fun MonthBoardPagePreview() {
    MonthPreviewFrame(decemberState(today = 14, picked = 8, beadDays = (1..8).associateWith { 1 }))
}

/** 월 보기: 하루에 구슬 둘(메모 있는 줄과 없는 줄)을 담은 날을 골랐을 때. */
@Preview(widthDp = 390, heightDp = 805)
@Composable
internal fun MonthBoardTwoBeadsPreview() {
    MonthPreviewFrame(decemberState(today = 10, picked = 9, beadDays = mapOf(6 to 1, 9 to 2)).copy(shelfObject = 4))
}

/** 월 보기: 시작한 날(2일) 전은 흐리게, 하루에 한 알만 담은 날을 골랐을 때(메모 없음). */
@Preview(widthDp = 390, heightDp = 780)
@Composable
internal fun MonthBoardCurrentPreview() {
    MonthPreviewFrame(
        decemberState(today = 8, picked = 8, beadDays = mapOf(2 to 1, 3 to 1, 5 to 1, 6 to 1, 8 to 1), startDay = 2),
    )
}

/** 월 보기: 하루에 구슬이 여럿(5알)이라 시트 목록이 한도 높이에서 스크롤되는 모습. */
@Preview(widthDp = 390, heightDp = 780)
@Composable
internal fun MonthBoardManyBeadsPreview() {
    MonthPreviewFrame(decemberState(today = 10, picked = 9, beadDays = mapOf(6 to 1, 9 to 5)).copy(shelfObject = 22))
}

/** 월 보기: 한 달이 6주에 걸치는 달(2026년 8월)과 고른 날이 없는 시트. 마지막 주가 시트에 잘리지 않는지 본다. */
@Preview(widthDp = 390, heightDp = 780)
@Composable
internal fun MonthBoardSixWeeksPreview() {
    val state = HabitDetailState(
        isLoading = false,
        today = LocalDate.of(2026, 8, 29),
        zone = SeoulZone,
        startDate = LocalDate.of(2026, 8, 1),
        boardYear = 2026,
        boardMonth = 8,
        shelfObject = 15,
        beadsByDay = listOf(3, 4, 10, 17, 24, 28).associate { LocalDate.of(2026, 8, it) to 1 },
        drops = listOf(3, 4, 10, 17, 24, 28).map {
            BeadDrop("a$it", "h", Instant.parse("2026-08-%02dT03:00:00Z".format(it)))
        },
    )
    MonthPreviewFrame(state)
}
