package com.habittracker.bitra.feature.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.data.repository.HolidayCalendar
import com.habittracker.bitra.core.designsystem.component.BitraSheetHandle
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.Holiday
import com.habittracker.bitra.core.model.HolidayName
import com.habittracker.bitra.core.model.HolidayRegion
import com.habittracker.bitra.core.model.HolidayType
import com.habittracker.bitra.core.model.ScheduleKind
import com.habittracker.bitra.core.model.ScheduleReminder
import java.time.LocalDate
import java.time.LocalTime

private val FormDay = LocalDate.of(2026, 12, 24)
private val Today = LocalDate.of(2026, 12, 22)
private val DinnerTime = LocalTime.of(19, 0)
private val Christmas = LocalDate.of(2026, 12, 25)

/** 매년 오는 생일. */
@Preview(widthDp = 390)
@Composable
internal fun ScheduleSheetBirthdayPreview() = SheetFrame(
    ScheduleForm(
        id = null,
        date = Christmas,
        title = "Mom",
        kind = ScheduleKind.BIRTHDAY,
        yearly = true,
        reminder = ScheduleReminder.DAY_BEFORE,
    ),
)

/** 나흘짜리 여행의 종료일을 고르는 중. */
@Preview(widthDp = 390)
@Composable
internal fun ScheduleSheetTripPreview() = SheetFrame(
    ScheduleForm(
        id = null,
        date = LocalDate.of(2026, 12, 12),
        endDate = LocalDate.of(2026, 12, 15),
        title = "Jeju",
        kind = ScheduleKind.TRIP,
    ),
    open = WhenPart.END_DATE,
)

/** 아이콘 고르기. */
@Preview(widthDp = 390)
@Composable
internal fun IconSheetPreview() =
    SheetPaper { IconSheetContent(selected = ScheduleKind.HOSPITAL, unlocked = true, onChoose = {}) }

/** 구독하지 않은 사람: 조각은 보이지만 누르면 결제 시트가 열린다. */
@Preview(widthDp = 390)
@Composable
internal fun IconSheetLockedPreview() =
    SheetPaper { IconSheetContent(selected = ScheduleKind.EVENT, unlocked = false, onChoose = {}) }

/** ⋯ 시트. */
@Preview(widthDp = 390)
@Composable
internal fun HolidayMenuPreview() = SheetPaper { HolidayMenuContent(region = HolidayRegion.KR, onChoose = {}) }

/** 시각까지 정한 일정을 고치는 중. */
@Preview(widthDp = 390)
@Composable
internal fun ScheduleSheetEditPreview() = SheetFrame(
    ScheduleForm(
        id = "s2",
        date = FormDay,
        time = DinnerTime,
        endTime = DinnerTime.plusHours(2),
        title = "Dinner with Mina",
        kind = ScheduleKind.DINNER,
    ),
)

/** 처음 열었을 때. */
@Preview(widthDp = 390)
@Composable
internal fun ScheduleSheetNewPreview() = SheetFrame(ScheduleForm(id = null, date = LocalDate.of(2026, 12, 9)))

@Composable
private fun SheetPaper(content: @Composable () -> Unit) {
    HabitTrackerTheme {
        Column(modifier = Modifier.background(Color.White)) {
            BitraSheetHandle(modifier = Modifier.align(Alignment.CenterHorizontally))
            content()
        }
    }
}

@Composable
private fun SheetFrame(form: ScheduleForm, open: WhenPart? = null) = SheetPaper {
    ScheduleSheetContent(
        state = CalendarState(
            today = Today,
            holidays = HolidayCalendar(
                HolidayRegion.KR,
                listOf(Holiday(Christmas, HolidayName.CHRISTMAS, HolidayType.DAY_OFF)),
            ),
            iconsUnlocked = true,
            form = form,
        ),
        form = form,
        onIntent = {},
        onOpenIcons = {},
        initiallyOpen = open,
    )
}
