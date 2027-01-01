package com.habittracker.bitra.feature.habitdetail

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 한글 화면 캡처 테스트 (TEST-05). 영어 정본과 같은 화면을 한국어 언어팩으로 그린다.
 * 화면 캡처 테스트 (TEST-05). 프리뷰를 그대로 그려 `src/test/screenshots/` 의 기준 이미지와 비교한다.
 * 애니메이션이 있는 화면도 같은 그림이 나오도록 시계를 멈추고 정해진 만큼만 흘린다.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ko-${RobolectricDeviceQualifiers.Pixel7}")
class HabitDetailKoScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun historyPage() = capture("year_board_page") { HistoryPagePreview() }

    @Test
    fun historyFirstMonth() = capture("history_first_month") { HistoryFirstMonthPreview() }

    @Test
    fun historySecondDay() = capture("history_second_day") { HistorySecondDayPreview() }

    @Test
    fun historyEmpty() = capture("history_empty") { HistoryEmptyPreview() }

    @Test
    fun historyDay() = capture("history_day") { HistoryDayPreview() }

    @Test
    fun habitDetailEvent() = capture("habit_detail_event") { HabitDetailEventPreview() }

    @Test
    fun habitDetailEventThree() = capture("habit_detail_event_three") { HabitDetailEventPreview(dailyLimit = 3) }

    @Test
    fun habitDetailEventTen() = capture("habit_detail_event_ten") { HabitDetailEventPreview(dailyLimit = 10) }

    @Test
    fun habitDetail() = capture("habit_detail") { HabitDetailScreenPreview() }

    @Test
    fun habitDetailSmallJar() = capture("habit_detail_small_jar") { HabitDetailSmallJarPreview() }

    @Test
    fun habitDetailTinyJarFull() = capture("habit_detail_tiny_jar_full") { HabitDetailTinyJarFullPreview() }

    @Test
    fun beadAddedSnackbar() = capture("bead_added_snackbar") { BeadAddedSnackbarPreview() }

    @Test
    fun gainedBead() = capture("habit_detail_gained_bead") { GainedBeadPreview() }

    @Test
    fun jarCaption() = capture("jar_caption") { JarCaptionPreview() }

    @Test
    fun habitDetailLocked() = capture("habit_detail_locked") { HabitDetailLockedPreview() }

    @Test
    fun habitDetailDone() = capture("habit_detail_done") { HabitDetailDonePreview() }

    @Test
    fun habitDetailLongTitle() = capture("habit_detail_long_title") { HabitDetailLongTitlePreview() }

    @Test
    fun habitDetailFirstDay() = capture("habit_detail_first_day") { HabitDetailFirstDayPreview() }

    @Test
    fun jarCaptionFirstJar() = capture("jar_caption_first_jar") { JarCaptionFirstJarPreview() }

    @Test
    fun sharedHabitDetail() = capture("habit_detail_shared") { SharedHabitDetailPreview() }

    @Test
    fun sharedHabitDetailWaiting() = capture("habit_detail_shared_waiting") { SharedHabitDetailWaitingPreview() }

    @Test
    fun sharedHistoryPage() = capture("shared_year_board_page") { SharedHistoryPagePreview() }

    @Test
    fun partnerArrivalToast() = capture("partner_arrival_toast") { PartnerArrivalToastPreview() }

    // 시트와 대화상자는 따로 창을 띄우므로 화면 전체(모든 창)를 찍는다
    @Test
    fun inviteSheet() = captureScreen("invite_sheet") { InviteSheetPreview() }

    @Test
    fun leaveJarDialog() = captureScreen("leave_jar_dialog") { LeaveJarDialogPreview() }

    @Test
    fun fortuneSlips() = capture("fortune_slips") { FortuneSlipsPreview() }

    @Test
    fun fortuneSlipsEmpty() = capture("fortune_slips_empty") { FortuneSlipsEmptyPreview() }

    @Test
    fun editHabit() = capture("edit_habit") { EditHabitPagePreview() }

    @Test
    fun editHabitReminder() = capture("edit_habit_reminder") { EditHabitPageReminderPreview() }

    @Test
    fun editHabitNameMissing() = capture("edit_habit_name_missing") { EditHabitPageNameMissingPreview() }

    @Test
    fun beadNoteEmpty() = capture("bead_note_empty") { BeadNoteEmptyPreview() }

    @Test
    fun beadNoteLong() = capture("bead_note_long") { BeadNoteLongPreview() }

    @Test
    fun habitMenu() = capture("habit_menu") { HabitMenuPreview() }

    @Test
    fun habitMenuShared() = capture("habit_menu_shared") { HabitMenuSharedPreview() }

    @Test
    @Config(sdk = [34], qualifiers = FOLD_OPEN)
    fun habitDetailSmallJarFoldOpen() = capture("habit_detail_small_jar_foldopen") { HabitDetailSmallJarPreview() }

    private fun capture(name: String, content: @Composable () -> Unit) {
        warmPiles()
        compose.mainClock.autoAdvance = false
        compose.setContent { HabitTrackerTheme(content = content) }
        compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
        // 병 속 구슬은 다른 스레드에서 쌓는다. 실제 시간을 나눠 기다려야 병이 빠진 채 찍히지 않는다
        repeat(if (name.startsWith(JAR_SCREEN)) JAR_WAITS else PILE_WAITS) {
            Thread.sleep(PILE_MILLIS)
            compose.mainClock.advanceTimeBy(PILE_MILLIS)
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/ko/$name.png")
    }

    @OptIn(ExperimentalRoborazziApi::class)
    private fun captureScreen(name: String, content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        compose.setContent { HabitTrackerTheme(content = content) }
        compose.mainClock.advanceTimeBy(WINDOW_SETTLE_MILLIS)
        captureScreenRoboImage("src/test/screenshots/ko/$name.png")
    }

    private companion object {
        /** 시트가 아래에서 다 올라올 때까지. */
        const val WINDOW_SETTLE_MILLIS = 2_000L

        /** 펼친 폴드: 모든 화면이 창을 끝까지 채운다 (2026-12-23). */
        const val FOLD_OPEN = "ko-w673dp-h841dp-xhdpi"
        const val SETTLE_MILLIS = 700L
        const val PILE_MILLIS = 300L
        const val PILE_WAITS = 5

        /** 큰 병이 있는 상세 화면. CI 가 느리면 1.5초 안에 구슬이 다 쌓이지 않아 이따금 실패했다 (2026-12-24). */
        const val JAR_SCREEN = "habit_detail"
        const val JAR_WAITS = 14
    }
}
