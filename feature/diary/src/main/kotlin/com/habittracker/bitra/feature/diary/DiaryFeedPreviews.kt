package com.habittracker.bitra.feature.diary

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme

@Preview
@Composable
internal fun DiaryFeedPreview() {
    HabitTrackerTheme {
        DiaryFeedScreen(
            state = DiaryFeedState(
                isLoading = false,
                entries = PreviewEntries,
                memory = DiaryMemory(DiaryMemory.Since.Month, PreviewEntries.last()),
            ),
            onIntent = {},
            onBack = {},
        )
    }
}

/** "걸었"을 찾았다. */
@Preview
@Composable
internal fun DiaryFeedSearchPreview() {
    HabitTrackerTheme {
        DiaryFeedScreen(
            state = DiaryFeedState(
                isLoading = false,
                isSearchOpen = true,
                query = "걸었",
                entries = PreviewEntries.filter { "걸었" in it.body },
            ),
            onIntent = {},
            onBack = {},
        )
    }
}
