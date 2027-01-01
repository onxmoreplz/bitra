package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.DiaryEntry
import com.habittracker.bitra.core.model.DiaryGoals
import com.habittracker.bitra.core.model.DiaryHalf
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

internal val PreviewToday: LocalDate = LocalDate.parse("2026-12-12")
private val Created: Instant = Instant.parse("2026-12-12T09:00:00Z")

internal fun entry(date: LocalDate, body: String) = DiaryEntry(date = date, body = body, createdAt = Created)

internal const val SAMPLE_TODAY = "아침에 일어나 스트레칭을 하고 책을 조금 읽었다.\n저녁에는 와이프와 근처 공원을 걸었다."
internal const val SAMPLE_PAST = "조축 리그 마지막 날이었다. 4주간 정말 열심히 몰두해서 매경기를 임했다. " +
    "끝나고 다 같이 국밥을 먹었는데 다들 아쉬워했다. 내년에도 같은 팀으로 나가기로 했다. " +
    "돌아오는 길에 하늘이 맑아서 한 정거장 먼저 내려 걸었다."

internal val PreviewEntries = listOf(
    entry(PreviewToday, SAMPLE_TODAY),
    entry(PreviewToday.minusDays(1), SAMPLE_PAST),
    entry(PreviewToday.minusDays(3), "점심에 오래 걸었다. 날씨가 좋았다."),
    entry(PreviewToday.minusDays(20), "11월의 마지막 주말, 집 정리를 했다."),
)

internal fun listState(entries: List<DiaryEntry>, selected: LocalDate = PreviewToday) = DiaryListState(
    isLoading = false,
    today = PreviewToday,
    book = DiaryHalf.of(PreviewToday),
    entries = entries,
    month = YearMonth.from(selected),
    selected = selected,
    zone = ZoneId.of("Asia/Seoul"),
    goals = DiaryGoals(
        monthly = mapOf(YearMonth.from(PreviewToday) to "한 달 동안 하루도 빠짐없이 일기 쓰기"),
    ),
)

/** 시안 Case 3: 오늘 글이 있다. */
@Preview
@Composable
internal fun DiaryListPreview() {
    HabitTrackerTheme { DiaryListScreen(state = listState(PreviewEntries), onIntent = {}, onBack = {}) }
}

/** 시안 Case 1: 오늘 글이 없다. */
@Preview
@Composable
internal fun DiaryListEmptyPreview() {
    HabitTrackerTheme {
        DiaryListScreen(state = listState(emptyList()).copy(goals = DiaryGoals()), onIntent = {}, onBack = {})
    }
}

/** 지난 날을 골랐다: 읽기 버튼. */
@Preview
@Composable
internal fun DiaryListPastPreview() {
    HabitTrackerTheme {
        DiaryListScreen(
            state = listState(PreviewEntries, selected = PreviewToday.minusDays(1)),
            onIntent = {},
            onBack = {},
        )
    }
}

/** 보관함에서 꺼낸 지난 하반기 다이어리: 12월까지만 넘어간다 (2026-12-25). */
@Preview
@Composable
internal fun DiaryListShelvedPreview() {
    val lastDay = LocalDate.parse("2027-12-31")
    HabitTrackerTheme {
        DiaryListScreen(
            state = listState(listOf(entry(lastDay, SAMPLE_PAST)), selected = lastDay)
                .copy(today = LocalDate.parse("2028-02-03"), book = DiaryHalf.of(lastDay), isShelved = true),
            onIntent = {},
            onBack = {},
        )
    }
}

/** 화면에 다 들어가지 않는 긴 글. */
@Preview
@Composable
internal fun DiaryListLongPreview() {
    val long = listOf(entry(PreviewToday, List(LONG_BODY) { SAMPLE_PAST }.joinToString("\n\n")))
    HabitTrackerTheme { DiaryListScreen(state = listState(long), onIntent = {}, onBack = {}) }
}

private const val LONG_BODY = 6

/** 좁은 폰(360dp)에서 여섯 주가 되는 달. */
@Preview
@Composable
internal fun DiaryListSixWeeksPreview() {
    val august = LocalDate.parse("2026-08-15")
    HabitTrackerTheme {
        DiaryListScreen(
            state = listState(PreviewEntries, selected = august),
            onIntent = {},
            onBack = {},
            modifier = Modifier.size(width = 360.dp, height = 740.dp),
        )
    }
}

/** 좁은 화면과 가장 긴 달 이름: 해가 잘리지 않아야 한다. */
@Preview
@Composable
internal fun DiaryListLongMonthPreview() {
    val september = LocalDate.parse("2026-09-15")
    HabitTrackerTheme {
        DiaryListScreen(
            state = listState(PreviewEntries, selected = september),
            onIntent = {},
            onBack = {},
            modifier = Modifier.size(width = 320.dp, height = 640.dp),
        )
    }
}
