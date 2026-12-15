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
    fun yearBoardPage() = capture("year_board_page") { YearBoardPagePreview() }

    @Test
    fun monthBoardPage() = capture("month_board_page") { MonthBoardPagePreview() }

    @Test
    fun monthBoardTwoBeads() = capture("month_board_two_beads") { MonthBoardTwoBeadsPreview() }

    @Test
    fun monthBoardCurrent() = capture("month_board_current") { MonthBoardCurrentPreview() }

    @Test
    fun monthBoardManyBeads() = capture("month_board_many_beads") { MonthBoardManyBeadsPreview() }

    @Test
    fun monthBoardSixWeeks() = capture("month_board_six_weeks") { MonthBoardSixWeeksPreview() }

    @Test
    fun habitDetail() = capture("habit_detail") { HabitDetailScreenPreview() }

    @Test
    fun habitSheet() = capture("habit_sheet") { HabitSheetPreview() }

    @Test
    fun habitSheetEmptyShelf() = capture("habit_sheet_empty_shelf") { HabitSheetEmptyShelfPreview() }

    @Test
    fun sharedHabitSheet() = capture("shared_habit_sheet") { SharedHabitSheetPreview() }

    @Test
    fun sharedHabitSheetWaiting() = capture("shared_habit_sheet_waiting") { SharedHabitSheetWaitingPreview() }

    @Test
    fun sharedYearBoardPage() = capture("shared_year_board_page") { SharedYearBoardPagePreview() }

    @Test
    fun partnerArrivalToast() = capture("partner_arrival_toast") { PartnerArrivalToastPreview() }

    // 시트와 대화상자는 따로 창을 띄우므로 화면 전체(모든 창)를 찍는다
    @Test
    fun inviteSheet() = captureScreen("invite_sheet") { InviteSheetPreview() }

    @Test
    fun leaveJarDialog() = captureScreen("leave_jar_dialog") { LeaveJarDialogPreview() }

    @Test
    fun fortuneSlips() {
        compose.mainClock.autoAdvance = false
        compose.setContent { HabitTrackerTheme { FortuneSlipsPreview() } }
        // 맨 위의 병은 구슬 더미를 다른 스레드에서 계산한 뒤 나타난다. 실제 시간을 주고 화면 시계를 돌려 기다린다
        repeat(JAR_WAIT_STEPS) {
            Thread.sleep(JAR_WAIT_MILLIS)
            compose.mainClock.advanceTimeBy(JAR_WAIT_MILLIS)
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/ko/fortune_slips.png")
    }

    private fun capture(name: String, content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        compose.setContent { HabitTrackerTheme(content = content) }
        compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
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

        const val SETTLE_MILLIS = 700L

        const val JAR_WAIT_STEPS = 30
        const val JAR_WAIT_MILLIS = 100L
    }
}
