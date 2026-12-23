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
            state = DiaryEditorState(
                date = PreviewToday,
                isLoading = false,
                text = SAMPLE_TODAY,
                canEdit = true,
                older = PreviewToday.minusDays(1),
            ),
            onIntent = {},
        )
    }
}

@Preview
@Composable
internal fun DiaryEditorEmptyPreview() {
    HabitTrackerTheme {
        DiaryEditorScreen(
            state = DiaryEditorState(
                date = PreviewToday,
                isLoading = false,
                canEdit = true,
                isEditing = true,
                isToday = true,
            ),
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
internal fun DiaryRevertPreview() {
    HabitTrackerTheme { DiaryQuestionCard(question = DiaryQuestion.Revert, onIntent = {}) }
}

/** 이미 쓴 글을 모두 지우고 끝내려 한다. */
@Preview
@Composable
internal fun DiaryErasePreview() {
    HabitTrackerTheme { DiaryQuestionCard(question = DiaryQuestion.EraseAndRead, onIntent = {}) }
}

/** 좁은 폰(360dp)에서 긴 글을 고치는 중: 글자 수와 "되돌리기"·"완료"가 겹치지 않아야 한다. */
@Preview
@Composable
internal fun DiaryEditorNarrowPreview() {
    HabitTrackerTheme {
        DiaryEditorScreen(
            state = DiaryEditorState(
                date = PreviewToday,
                isLoading = false,
                text = SAMPLE_PAST.repeat(LONG_ENTRY),
                canEdit = true,
                isEditing = true,
                startedFrom = SAMPLE_PAST,
            ),
            onIntent = {},
            modifier = Modifier.size(width = 360.dp, height = 640.dp),
        )
    }
}

@Preview
@Composable
internal fun DiaryLockedPreview() {
    HabitTrackerTheme { DiaryLockedScreen(onUnlock = {}, onBack = {}) }
}

/** 글자 수가 네 자리가 될 만큼 되풀이한다. */
private const val LONG_ENTRY = 10
