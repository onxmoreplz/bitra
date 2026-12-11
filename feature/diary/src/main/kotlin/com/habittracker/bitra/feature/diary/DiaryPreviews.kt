package com.habittracker.bitra.feature.diary

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.DiaryEntry
import java.time.Instant
import java.time.LocalDate

private val Today: LocalDate = LocalDate.parse("2026-12-12")
private val Created: Instant = Instant.parse("2026-12-12T09:00:00Z")

private fun entry(date: LocalDate, body: String) = DiaryEntry(date = date, body = body, createdAt = Created)

private const val SAMPLE_TODAY = "아침에 일어나 스트레칭을 하고 책을 조금 읽었다.\n저녁에는 와이프와 근처 공원을 걸었다."
private const val SAMPLE_PAST = "조축 리그 마지막 날이었다. 4주간 정말 열심히 몰두해서 매경기를 임했다."

@Preview
@Composable
internal fun DiaryListPreview() {
    HabitTrackerTheme {
        DiaryListScreen(
            state = DiaryListState(
                isLoading = false,
                today = Today,
                entries = listOf(
                    entry(Today, SAMPLE_TODAY),
                    entry(Today.minusDays(1), SAMPLE_PAST),
                    entry(Today.minusDays(3), "점심에 오래 걸었다. 날씨가 좋았다."),
                    entry(Today.minusDays(20), "11월의 마지막 주말, 집 정리를 했다."),
                ),
            ),
            onIntent = {},
            onBack = {},
        )
    }
}

@Preview
@Composable
internal fun DiaryListEmptyPreview() {
    HabitTrackerTheme {
        DiaryListScreen(state = DiaryListState(isLoading = false, today = Today), onIntent = {}, onBack = {})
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
