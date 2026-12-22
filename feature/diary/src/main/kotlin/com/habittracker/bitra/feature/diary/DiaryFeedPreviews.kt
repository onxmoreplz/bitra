package com.habittracker.bitra.feature.diary

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme

@Preview
@Composable
internal fun DiaryFeedPreview() {
    HabitTrackerTheme {
        DiaryFeedScreen(
            state = DiaryFeedState(isLoading = false, entries = PreviewEntries),
            onIntent = {},
            onBack = {},
        )
    }
}
