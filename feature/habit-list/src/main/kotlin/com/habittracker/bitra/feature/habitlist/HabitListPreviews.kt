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
                    HabitCardUi("2", "Reading", null, BeadStyle.WHITE, 7, 1),
                    HabitCardUi(
                        "3",
                        "Walk together",
                        null,
                        BeadStyle.WOOD,
                        76,
                        0,
                        shared = SharedCardUi(
                            woodShare = 41f / 76,
                            counts = listOf(
                                MemberBeads(BeadColor.WOOD, 41, "Me"),
                                MemberBeads(BeadColor.WHITE, 35, "Mina"),
                            ),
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

/** 선반 위에 설 수 있는 가장 큰 올리브나무 (마지막 선반 단계). */
@Preview
@Composable
internal fun HabitListScreenOliveShelfPreview() {
    HabitTrackerTheme {
        HabitListScreen(
            state = HabitListState(isLoading = false, activeHours = SHELF_PREVIEW_HOURS),
            onIntent = {},
        )
    }
}

/** 선반에 못 올라가 목록 끝 바닥에 서는 마지막 단계의 올리브나무. */
@Preview
@Composable
internal fun HabitListScreenOliveFloorPreview() {
    HabitTrackerTheme {
        HabitListScreen(
            state = HabitListState(isLoading = false, activeHours = OliveGrowth.MAX_HOURS),
            onIntent = {},
        )
    }
}

/** 앱을 열었더니 올리브나무가 자라 알림이 뜬 모습 (2026-12-17). */
@Preview
@Composable
internal fun HabitListScreenOliveGrewPreview() {
    HabitTrackerTheme {
        HabitListScreen(
            state = HabitListState(isLoading = false, activeHours = GREW_PREVIEW_HOURS, oliveGrewTo = 3),
            onIntent = {},
        )
    }
}

private const val SHELF_PREVIEW_HOURS = 500
private const val GREW_PREVIEW_HOURS = 100
