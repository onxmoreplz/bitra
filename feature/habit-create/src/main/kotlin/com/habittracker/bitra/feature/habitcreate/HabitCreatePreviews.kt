package com.habittracker.bitra.feature.habitcreate

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.ReminderSettings
import java.time.LocalDate
import java.time.LocalTime

@Preview
@Composable
internal fun HabitCreateScreenPreview() {
    HabitTrackerTheme {
        HabitCreateScreen(
            state = HabitCreateState(title = "Morning stretch", startDate = LocalDate.of(2026, 12, 1), dailyLimit = 3),
            onIntent = {},
            onBack = {},
        )
    }
}

/** 이름이 한도에 가까운 모습과, 저장 중인 만들기 버튼. */
@Preview
@Composable
internal fun HabitCreateNearLimitSavingPreview() {
    HabitTrackerTheme {
        HabitCreateScreen(
            state = HabitCreateState(
                title = "Stretch every morning at six",
                startDate = LocalDate.of(2026, 12, 7),
                dailyLimit = 3,
                isSaving = true,
            ),
            onIntent = {},
            onBack = {},
        )
    }
}

/** "Fill together" 를 켠 모습 (시안 25): 내 구슬 색은 원목색·흰색 중 하나, 하루 한도는 사람마다. */
@Preview
@Composable
internal fun HabitCreateFillTogetherPreview() {
    HabitTrackerTheme {
        HabitCreateScreen(
            state = HabitCreateState(
                title = "Run 3 times a week",
                beadStyle = BeadStyle.WOOD,
                startDate = LocalDate.of(2026, 12, 7),
                dailyLimit = 3,
                fillTogether = true,
                signedIn = true,
            ),
            onIntent = {},
            onBack = {},
        )
    }
}

/** 알림을 켠 모습 (2026-12-16 시안): 시각 휠과 저장 중인 만들기 버튼. 캡처 테스트는 화면을 길게 해 찍는다. */
@Preview
@Composable
internal fun HabitCreateReminderPreview() {
    HabitTrackerTheme {
        HabitCreateScreen(
            state = HabitCreateState(
                title = "Stretch every morning at six",
                startDate = LocalDate.of(2026, 12, 7),
                dailyLimit = 3,
                reminder = ReminderSettings(enabled = true, time = LocalTime.of(21, 30)),
                isSaving = true,
            ),
            onIntent = {},
            onBack = {},
        )
    }
}
