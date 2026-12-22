package com.habittracker.bitra.feature.calendar

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.data.repository.HolidayCalendar
import com.habittracker.bitra.core.designsystem.component.rememberCalendarDayArt
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.Holiday
import com.habittracker.bitra.core.model.HolidayName
import com.habittracker.bitra.core.model.HolidayRegion
import com.habittracker.bitra.core.model.HolidayType
import com.habittracker.bitra.core.model.Schedule
import com.habittracker.bitra.core.model.ScheduleKind
import com.habittracker.bitra.core.model.ScheduleReminder
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

private val FormDay = LocalDate.of(2026, 12, 24)
private val Today = LocalDate.of(2026, 12, 22)
private val DinnerTime = LocalTime.of(19, 0)
private val Christmas = LocalDate.of(2026, 12, 25)

/** 크리스마스에 생일이 겹친 날: 내 아이콘은 위, 명절 조각은 아래에 붙는다. 이미 적은 일정도 보인다. */
@Preview(widthDp = 390)
@Composable
internal fun DaySheetBirthdayPreview() = SheetFrame(
    ScheduleForm(
        id = null,
        date = Christmas,
        title = "Mom",
        kind = ScheduleKind.BIRTHDAY,
        yearly = true,
        reminder = ScheduleReminder.DAY_BEFORE,
    ),
)

/** 시각까지 정한 일정을 고치는 중. */
@Preview(widthDp = 390)
@Composable
internal fun DaySheetEditPreview() = SheetFrame(ScheduleForm("s2", FormDay, DinnerTime, "Dinner with Mina"))

/** 아무것도 없는 날을 눌렀을 때. */
@Preview(widthDp = 390)
@Composable
internal fun DaySheetNewPreview() = SheetFrame(ScheduleForm(id = null, date = LocalDate.of(2026, 12, 9)))

@Composable
private fun SheetFrame(form: ScheduleForm) {
    HabitTrackerTheme {
        Surface(color = Color.White) {
            DaySheetContent(
                state = CalendarState(
                    today = Today,
                    schedules = listOf(
                        Schedule("s1", Christmas, null, "Bake cookies", Instant.EPOCH),
                        Schedule("s2", FormDay, DinnerTime, "Dinner with Mina", Instant.EPOCH),
                    ),
                    holidays = HolidayCalendar(
                        HolidayRegion.KR,
                        listOf(Holiday(Christmas, HolidayName.CHRISTMAS, HolidayType.DAY_OFF)),
                    ),
                    form = form,
                ),
                form = form,
                art = rememberCalendarDayArt(),
                onIntent = {},
                modifier = Modifier.padding(top = 24.dp),
            )
        }
    }
}
