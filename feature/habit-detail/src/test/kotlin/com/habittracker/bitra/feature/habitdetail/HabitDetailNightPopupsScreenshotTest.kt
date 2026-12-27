package com.habittracker.bitra.feature.habitdetail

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

/**
 * 밤 화면 캡처 (TEST-05, 2026-12-28). 기기를 다크 모드로 두면 미리 보기가 밤 테마로 그려진다.
 * 하얗게 남은 자리와 안 읽히는 글이 없는지 본다.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ko-${RobolectricDeviceQualifiers.Pixel7} +night")
class HabitDetailNightPopupsScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun editHabitReminder() = capture("edit_habit_reminder") { EditHabitPageReminderPreview() }

    @Test
    fun editHabitNameMissing() = capture("edit_habit_name_missing") { EditHabitPageNameMissingPreview() }

    @Test
    fun beadNote() = capture("bead_note_long") { BeadNoteLongPreview() }

    @Test
    fun beadNoteEmpty() = capture("bead_note_empty") { BeadNoteEmptyPreview() }

    @Test
    fun habitMenu() = capture("habit_menu_shared") { HabitMenuSharedPreview() }

    @Test
    fun historyDay() = capture("history_day") { HistoryDayPreview() }

    @Test
    fun fortuneSlips() = capture("fortune_slips") { FortuneSlipsPreview() }

    @Test
    fun beadAddedSnackbar() = capture("bead_added_snackbar") { BeadAddedSnackbarPreview() }

    @Test
    fun resurfacedNoteSlip() = capture("resurfaced_note_slip") { ResurfacedNoteSlipPreview() }

    private fun capture(name: String, content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        compose.setContent { HabitTrackerTheme(content = content) }
        compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
        compose.onRoot().captureRoboImage("src/test/screenshots/ko/${name}_night.png")
    }

    private companion object {
        const val SETTLE_MILLIS = 700L
    }
}
