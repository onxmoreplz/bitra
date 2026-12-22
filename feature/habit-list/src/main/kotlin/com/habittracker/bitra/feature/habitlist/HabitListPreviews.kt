package com.habittracker.bitra.feature.habitlist

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.DayMarks
import com.habittracker.bitra.core.model.Holiday
import com.habittracker.bitra.core.model.HolidayName
import com.habittracker.bitra.core.model.HolidayType
import com.habittracker.bitra.core.model.Schedule
import com.habittracker.bitra.core.model.ScheduleKind
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

@Preview
@Composable
internal fun HabitListScreenPreview() {
    HabitTrackerTheme {
        HabitListScreen(
            state = HabitListState(
                isLoading = false,
                today = LocalDate.of(2026, 12, 2),
                calendar = CalendarSample,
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

/** 목록 끝 바닥에 선 마지막 단계의 올리브나무. */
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

/** 목록 맨 아래의 방: 바닥에 선 나무 왼쪽, 보관함(병 두 개) 오른쪽 (2026-12-22). */
@Preview
@Composable
internal fun HabitListScreenRoomPreview() = RoomPreview(activeHours = OliveGrowth.MAX_HOURS, secondJar = true)

/** 첫 단계의 묘목도 보관함 왼쪽 마루에 선다. 완성한 병이 하나면 오른쪽 칸 가운데. */
@Preview
@Composable
internal fun HabitListScreenRoomCabinetPreview() = RoomPreview(activeHours = 0, secondJar = false)

@Composable
private fun RoomPreview(activeHours: Int, secondJar: Boolean) {
    HabitTrackerTheme {
        HabitListScreen(
            state = HabitListState(
                isLoading = false,
                today = LocalDate.parse("2026-12-02"),
                calendar = CalendarSample,
                activeHours = activeHours,
                habits = listOf(
                    HabitCardUi("1", "Morning stretch", null, BeadStyle.WOOD, WOOD_PREVIEW_BEADS, 1),
                    HabitCardUi("2", "Reading", null, BeadStyle.WHITE, WHITE_PREVIEW_BEADS, if (secondJar) 1 else 0),
                ),
            ),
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

private val CalendarSample = ShelfCalendarUi(
    today = LocalDate.of(2026, 12, 2),
    marks = DayMarks.of(
        YearMonth.of(2026, 12),
        listOf(
            Schedule("1", LocalDate.of(2026, 12, 8), null, "Mom", Instant.EPOCH, kind = ScheduleKind.BIRTHDAY),
            Schedule("2", LocalDate.of(2026, 12, 17), null, "Coco", Instant.EPOCH, kind = ScheduleKind.DOG),
        ),
        listOf(Holiday(LocalDate.of(2026, 12, 25), HolidayName.CHRISTMAS, HolidayType.DAY_OFF)),
    ),
)
private const val GREW_PREVIEW_HOURS = 100
private const val WOOD_PREVIEW_BEADS = 34
private const val WHITE_PREVIEW_BEADS = 7
