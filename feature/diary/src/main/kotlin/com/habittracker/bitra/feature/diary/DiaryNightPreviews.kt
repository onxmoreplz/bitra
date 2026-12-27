package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.rememberCloseUpLight
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.DayPart
import java.time.YearMonth

/** 밤: 달력과 노트 사이에 등 하나 (2026-12-28). */
@Preview
@Composable
internal fun DiaryListNightPreview() {
    HabitTrackerTheme(night = true) {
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
    HabitTrackerTheme(night = true) {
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
    HabitTrackerTheme(night = true) {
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
    HabitTrackerTheme(night = true) {
        DiaryLockedScreen(onUnlock = {}, onBack = {}, light = rememberCloseUpLight(DayPart.NIGHT))
    }
}

/** 밤의 목표 창과, 글을 모두 지웠을 때 묻는 창. */
@Preview
@Composable
internal fun DiaryPopupsNightPreview() {
    HabitTrackerTheme(night = true) {
        Column(
            verticalArrangement = Arrangement.spacedBy(24.dp),
            modifier = Modifier.background(MaterialTheme.colorScheme.background).padding(vertical = 24.dp),
        ) {
            DiaryTypography {
                GoalPaper(
                    edit = GoalEdit(month = YearMonth.from(PreviewToday), text = "하루도 빠짐없이 일기 쓰기"),
                    onTextChange = {},
                    onSave = {},
                    onDismiss = {},
                )
            }
            DiaryQuestionCard(
                question = DiaryQuestion.Revert,
                onIntent = {},
                modifier = Modifier.padding(horizontal = 28.dp),
            )
        }
    }
}
