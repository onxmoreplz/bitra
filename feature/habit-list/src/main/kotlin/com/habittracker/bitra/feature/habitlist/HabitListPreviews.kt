package com.habittracker.bitra.feature.habitlist

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadStyle
import java.time.LocalDate

@Preview
@Composable
internal fun HabitListScreenPreview() {
    HabitTrackerTheme {
        HabitListScreen(
            state = HabitListState(
                isLoading = false,
                today = LocalDate.of(2026, 12, 2),
                habits = listOf(
                    HabitCardUi(
                        "1",
                        "Morning stretch",
                        "Ten minutes to wake up",
                        BeadStyle.ALTERNATING,
                        34,
                        1,
                        todayBeads = 1,
                    ),
                    HabitCardUi("2", "Reading", null, BeadStyle.WHITE, 7, 0),
                    HabitCardUi(
                        "3",
                        "Walk together",
                        null,
                        BeadStyle.WOOD,
                        76,
                        0,
                        shared = SharedCardUi(
                            woodShare = 41f / 76,
                            counts = listOf(MemberBeads(BeadColor.WOOD, 41), MemberBeads(BeadColor.WHITE, 35)),
                            partnerName = "Mina",
                        ),
                    ),
                ),
            ),
            onIntent = {},
        )
    }
}

@Preview
@Composable
internal fun HabitListScreenEmptyPreview() {
    HabitTrackerTheme {
        HabitListScreen(state = HabitListState(isLoading = false), onIntent = {})
    }
}
