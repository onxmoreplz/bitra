package com.habittracker.bitra.feature.habitdetail

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import java.time.LocalDate

/** 구독이 끝나 잠긴 습관: 기록은 그대로 보이고, 돌의 자리가 비며 아래 버튼이 구독으로 바뀐다. */
@Preview
@Composable
internal fun HabitDetailLockedPreview() {
    HabitTrackerTheme {
        HabitDetailScreen(
            state = HabitDetailState(
                isLoading = false,
                title = "Read 10 pages",
                startDate = LocalDate.of(2026, 12, 2),
                today = LocalDate.of(2026, 12, 23),
                totalBeads = 134,
                isLocked = true,
            ),
            onIntent = {},
            onBack = {},
        )
    }
}
