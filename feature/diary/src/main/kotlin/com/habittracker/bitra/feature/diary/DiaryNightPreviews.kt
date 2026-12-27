package com.habittracker.bitra.feature.diary

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.designsystem.component.rememberCloseUpLight
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.DayPart

/** 밤: 달력과 노트 사이에 등 하나 (2026-12-28). */
@Preview
@Composable
internal fun DiaryListNightPreview() {
    HabitTrackerTheme {
        DiaryListScreen(
            state = listState(PreviewEntries),
            onIntent = {},
            onBack = {},
            light = rememberCloseUpLight(DayPart.NIGHT),
        )
    }
}

/** 밤에 읽는 한 쪽. */
@Preview
@Composable
internal fun DiaryEditorNightPreview() {
    HabitTrackerTheme {
        DiaryEditorScreen(
            state = DiaryEditorState(
                date = PreviewToday,
                isLoading = false,
                text = SAMPLE_TODAY,
                canEdit = true,
                older = PreviewToday.minusDays(1),
            ),
            onIntent = {},
            light = rememberCloseUpLight(DayPart.NIGHT),
        )
    }
}

/** 밤의 모아보기. */
@Preview
@Composable
internal fun DiaryFeedNightPreview() {
    HabitTrackerTheme {
        DiaryFeedScreen(
            state = DiaryFeedState(
                isLoading = false,
                entries = PreviewEntries,
                memory = DiaryMemory(DiaryMemory.Since.Month, PreviewEntries.last()),
            ),
            onIntent = {},
            onBack = {},
            light = rememberCloseUpLight(DayPart.NIGHT),
        )
    }
}

/** 밤에 잠긴 다이어리. */
@Preview
@Composable
internal fun DiaryLockedNightPreview() {
    HabitTrackerTheme { DiaryLockedScreen(onUnlock = {}, onBack = {}, light = rememberCloseUpLight(DayPart.NIGHT)) }
}
