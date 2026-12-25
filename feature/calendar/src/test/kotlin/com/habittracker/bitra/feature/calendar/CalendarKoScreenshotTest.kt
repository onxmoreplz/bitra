package com.habittracker.bitra.feature.calendar

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 달력 화면 캡처 테스트 (TEST-05). 프리뷰를 그려 `src/test/screenshots/ko/` 의 기준 이미지와 비교한다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ko-${RobolectricDeviceQualifiers.Pixel7}")
class CalendarKoScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun calendar() = capture("calendar") { CalendarPreview() }

    @Test
    fun calendarEmpty() = capture("calendar_empty") { CalendarEmptyPreview() }

    @Test
    fun calendarSixWeeks() = capture("calendar_six_weeks") { CalendarSixWeeksPreview() }

    @Test
    fun calendarHolidays() = capture("calendar_holidays") { CalendarHolidaysPreview() }

    @Test
    fun formBirthday() = capture("schedule_sheet_birthday") { ScheduleSheetBirthdayPreview() }

    @Test
    fun formTrip() = capture("schedule_sheet_trip") { ScheduleSheetTripPreview() }

    @Test
    fun formEdit() = capture("schedule_sheet_edit") { ScheduleSheetEditPreview() }

    @Test
    fun formNew() = capture("schedule_sheet_new") { ScheduleSheetNewPreview() }

    @Test
    fun icons() = capture("icon_sheet") { IconSheetPreview() }

    @Test
    fun iconsLocked() = capture("icon_sheet_locked") { IconSheetLockedPreview() }

    @Test
    fun holidayMenu() = capture("holiday_menu") { HolidayMenuPreview() }

    private fun capture(name: String, content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        compose.setContent { HabitTrackerTheme(content = content) }
        compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
        compose.onRoot().captureRoboImage("src/test/screenshots/ko/$name.png")
    }

    private companion object {
        const val SETTLE_MILLIS = 700L
    }
}
