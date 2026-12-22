package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme

@Preview
@Composable
internal fun DiaryEditorPreview() {
    HabitTrackerTheme {
        DiaryEditorScreen(
            state = DiaryEditorState(date = PreviewToday, isLoading = false, text = SAMPLE_TODAY, canEdit = true),
            onIntent = {},
        )
    }
}

@Preview
@Composable
internal fun DiaryEditorEmptyPreview() {
    HabitTrackerTheme {
        DiaryEditorScreen(
            state = DiaryEditorState(date = PreviewToday, isLoading = false, canEdit = true, isEditing = true),
            onIntent = {},
        )
    }
}

@Preview
@Composable
internal fun DiaryReadOnlyPreview() {
    HabitTrackerTheme {
        DiaryEditorScreen(
            state = DiaryEditorState(date = PreviewToday.minusDays(1), isLoading = false, text = SAMPLE_PAST),
            onIntent = {},
        )
    }
}

/** 편집 모드, 낮은 화면. */
@Preview
@Composable
internal fun DiaryEditorKeyboardPreview() {
    HabitTrackerTheme {
        DiaryEditorScreen(
            state = DiaryEditorState(
                date = PreviewToday,
                isLoading = false,
                text = SAMPLE_TODAY,
                canEdit = true,
                isEditing = true,
                saved = false,
            ),
            onIntent = {},
            modifier = Modifier.size(width = 411.dp, height = 500.dp),
        )
    }
}

@Preview
@Composable
internal fun DiaryFinishPreview() {
    HabitTrackerTheme { DiaryFinishCard(onConfirm = {}, onDismiss = {}) }
}
