package com.habittracker.bitra.feature.habitlist

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.domain.OliveGrowth
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.DayPart
import com.habittracker.bitra.core.model.DiaryHalf
import com.habittracker.bitra.core.model.DiaryVolume
import com.habittracker.bitra.core.model.EventBead
import java.time.LocalDate

@Preview
@Composable
internal fun HabitListScreenPreview(dayPart: DayPart? = null) {
    HabitTrackerTheme(night = dayPart == DayPart.NIGHT) {
        HabitListScreen(
            state = HabitListState(
                isLoading = false,
                today = LocalDate.of(2026, 12, 2),
                userName = "Ada",
                dayPart = dayPart,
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
                    HabitCardUi("2", "Reading", null, BeadStyle.WHITE, 7, 1, jarCapacity = 30),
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

/** 기념일: 아직 받지 않은 그날의 구슬이 맨 위 선반에 앉아 있고, 날짜 아래에 오늘이 무슨 날인지 적힌다. */
@Preview
@Composable
internal fun HabitListScreenEventPreview(dayPart: DayPart? = null, earned: Boolean = false) {
    HabitTrackerTheme(night = dayPart == DayPart.NIGHT) {
        HabitListScreen(
            state = HabitListState(
                isLoading = false,
                today = LocalDate.of(2027, 12, 25),
                book = DiaryHalf(2027, 1),
                dayPart = dayPart,
                todayEvent = EventBead.ORNAMENT,
                todayEventEarned = earned,
                habits = listOf(HabitCardUi("1", "Morning stretch", null, BeadStyle.WOOD, WOOD_PREVIEW_BEADS, 0)),
            ),
            onIntent = {},
        )
    }
}

/** 습관이 많은 사람: 막대에 꿴 구슬 열다섯 알 가운데 여덟 알을 채웠다. */
@Preview
@Composable
internal fun HabitListScreenManyPreview() {
    HabitTrackerTheme {
        HabitListScreen(
            state = HabitListState(
                isLoading = false,
                today = LocalDate.parse("2027-01-02"),
                userName = "함도영",
                habits = (1..MANY_HABITS).map {
                    val today = if (it <= MANY_DONE) 1 else 0
                    HabitCardUi("$it", "Habit $it", null, BeadStyle.WOOD, WHITE_PREVIEW_BEADS, 0, todayBeads = today)
                },
            ),
            onIntent = {},
        )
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
                activeHours = activeHours,
                cabinet = CabinetContents(beads = if (secondJar) PreviewBeads else emptyList()),
                habits = listOf(
                    HabitCardUi("1", "Morning stretch", null, BeadStyle.WOOD, WOOD_PREVIEW_BEADS, 1),
                    HabitCardUi("2", "Reading", null, BeadStyle.WHITE, WHITE_PREVIEW_BEADS, if (secondJar) 1 else 0),
                ),
            ),
            onIntent = {},
        )
    }
}

/** 새해 (2026-12-25): 선반에는 2027년 상반기 표지, 봉인한 병이 없어도 지난 다이어리가 있어 보관함이 선다. */
@Preview
@Composable
internal fun HabitListScreenNewYearPreview() {
    HabitTrackerTheme {
        HabitListScreen(
            state = HabitListState(
                isLoading = false,
                today = LocalDate.parse("2027-01-02"),
                book = DiaryHalf(2027, 1),
                shelvedDiaries = 2,
                cabinet = CabinetContents(
                    books = listOf(DiaryHalf(2026, 1), DiaryHalf(2026, 2)),
                    beads = PreviewBeads.take(1),
                ),
                habits = listOf(HabitCardUi("1", "Morning stretch", null, BeadStyle.WOOD, WOOD_PREVIEW_BEADS, 0)),
            ),
            onIntent = {},
        )
    }
}

@Preview
@Composable
internal fun ShelvedDiaryPreview() {
    HabitTrackerTheme {
        ShelvedDiaryContent(
            volume = DiaryVolume(DiaryHalf(2026, 2), entries = 126),
            newBook = DiaryHalf(2027, 1),
            onOpenArchive = {},
            onDismiss = {},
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

private val PreviewBeads = listOf(
    EventBead.NEW_YEAR_SUN,
    EventBead.SNOWMAN,
    EventBead.LUCKY_POUCH,
    EventBead.PENGUIN,
    EventBead.SMILE,
)
private const val GREW_PREVIEW_HOURS = 8
private const val MANY_HABITS = 15
private const val MANY_DONE = 8
internal const val WOOD_PREVIEW_BEADS = 34
internal const val WHITE_PREVIEW_BEADS = 7
