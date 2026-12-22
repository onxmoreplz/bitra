package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.DiaryEntry
import com.habittracker.bitra.core.model.DiaryGoals
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

private val Today: LocalDate = LocalDate.parse("2026-12-12")
private val Created: Instant = Instant.parse("2026-12-12T09:00:00Z")

private fun entry(date: LocalDate, body: String) = DiaryEntry(date = date, body = body, createdAt = Created)

private const val SAMPLE_TODAY = "아침에 일어나 스트레칭을 하고 책을 조금 읽었다.\n저녁에는 와이프와 근처 공원을 걸었다."
private const val LONG_GOAL = "매일 아침 스트레칭하고 물 한 잔 마신 다음 책 열 쪽 읽기"
private const val SAMPLE_PAST = "조축 리그 마지막 날이었다. 4주간 정말 열심히 몰두해서 매경기를 임했다."

private val Entries = listOf(
    entry(Today, SAMPLE_TODAY),
    entry(Today.minusDays(1), SAMPLE_PAST),
    entry(Today.minusDays(3), "점심에 오래 걸었다. 날씨가 좋았다."),
    entry(Today.minusDays(20), "11월의 마지막 주말, 집 정리를 했다."),
)

private fun listState(entries: List<DiaryEntry>, selected: LocalDate = Today) = DiaryListState(
    isLoading = false,
    today = Today,
    entries = entries,
    month = YearMonth.from(selected),
    selected = selected,
    goals = DiaryGoals(
        monthly = mapOf(YearMonth.from(Today) to "한 달 동안 하루도 빠짐없이 일기 쓰기"),
    ),
)

/** 시안 Case 3: 오늘 글이 있다. */
@Preview
@Composable
internal fun DiaryListPreview() {
    HabitTrackerTheme { DiaryListScreen(state = listState(Entries), onIntent = {}, onBack = {}) }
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
        DiaryListScreen(state = listState(Entries, selected = Today.minusDays(1)), onIntent = {}, onBack = {})
    }
}

@Preview
@Composable
internal fun DiaryEditorPreview() {
    HabitTrackerTheme {
        DiaryEditorScreen(
            state = DiaryEditorState(date = Today, isLoading = false, text = SAMPLE_TODAY, canEdit = true),
            onIntent = {},
            onBack = {},
        )
    }
}

@Preview
@Composable
internal fun DiaryEditorEmptyPreview() {
    HabitTrackerTheme {
        DiaryEditorScreen(
            state = DiaryEditorState(date = Today, isLoading = false, canEdit = true),
            onIntent = {},
            onBack = {},
        )
    }
}

@Preview
@Composable
internal fun DiaryReadOnlyPreview() {
    HabitTrackerTheme {
        DiaryEditorScreen(
            state = DiaryEditorState(date = Today.minusDays(1), isLoading = false, text = SAMPLE_PAST),
            onIntent = {},
            onBack = {},
        )
    }
}

/** 좁은 폰(360dp)에서 여섯 주가 되는 달과 한 줄을 넘는 목표. */
@Preview
@Composable
internal fun DiaryListSixWeeksPreview() {
    val august = LocalDate.parse("2026-08-15")
    HabitTrackerTheme {
        DiaryListScreen(
            state = listState(Entries, selected = august).copy(
                goals = DiaryGoals(monthly = mapOf(YearMonth.from(august) to LONG_GOAL)),
            ),
            onIntent = {},
            onBack = {},
            modifier = Modifier.size(width = 360.dp, height = 740.dp),
        )
    }
}

/** 키보드가 올라와 남은 높이가 낮다: 달력을 치우고 노트만 둔다. */
@Preview
@Composable
internal fun DiaryEditorKeyboardPreview() {
    HabitTrackerTheme {
        DiaryEditorScreen(
            state = DiaryEditorState(
                date = Today,
                isLoading = false,
                text = SAMPLE_TODAY,
                canEdit = true,
                saved = false,
            ),
            onIntent = {},
            onBack = {},
            modifier = Modifier.size(width = 411.dp, height = 500.dp),
        )
    }
}
