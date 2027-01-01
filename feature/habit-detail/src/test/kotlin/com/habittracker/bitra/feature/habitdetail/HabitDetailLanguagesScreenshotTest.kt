package com.habittracker.bitra.feature.habitdetail

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.testing.LanguageRule
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 스페인어·일본어·중국어 화면 캡처 테스트 (TEST-05, 2026-12-29). 한국어·영어 말고 앱이 지원하는 언어로 주요 화면을 그려
 * 넘치거나 잘리는 글, 그려지지 않는 글자를 본다. 언어가 여럿이라 기준 이미지는 절반 크기로 둔다.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = RobolectricDeviceQualifiers.Pixel7)
class HabitDetailLanguagesScreenshotTest(private val language: String) {

    private val compose = createComposeRule()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(LanguageRule(language)).around(compose)

    @Test
    fun historyPage() = capture("year_board_page") { HistoryPagePreview() }

    @Test
    fun habitDetail() = capture("habit_detail") { HabitDetailScreenPreview() }

    @Test
    fun sharedHabitDetail() = capture("habit_detail_shared") { SharedHabitDetailPreview() }

    // 시트와 대화상자는 따로 창을 띄우므로 화면 전체(모든 창)를 찍는다
    @Test
    fun inviteSheet() = captureScreen("invite_sheet") { InviteSheetPreview() }

    @Test
    fun editHabitReminder() = capture("edit_habit_reminder") { EditHabitPageReminderPreview() }

    @Test
    fun gainedBead() = capture("habit_detail_gained_bead") { GainedBeadPreview() }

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
        compose.onRoot().captureRoboImage("src/test/screenshots/$language/$name.png", roborazziOptions = HalfSize)
    }

    @OptIn(ExperimentalRoborazziApi::class)
    private fun captureScreen(name: String, content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        compose.setContent { HabitTrackerTheme(content = content) }
        compose.mainClock.advanceTimeBy(WINDOW_SETTLE_MILLIS)
        captureScreenRoboImage("src/test/screenshots/$language/$name.png", roborazziOptions = HalfSize)
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun languages() = LanguageRule.Translated

        /** 목록([languages])은 Robolectric 밖에서 먼저 읽힌다. 그때 만들면 실패하므로 쓸 때 만든다. */
        private val HalfSize by lazy {
            RoborazziOptions(recordOptions = RoborazziOptions.RecordOptions(resizeScale = 0.5))
        }

        /** 시트가 아래에서 다 올라올 때까지. */
        private const val WINDOW_SETTLE_MILLIS = 2_000L
        private const val SETTLE_MILLIS = 700L
        private const val PILE_MILLIS = 300L
        private const val PILE_WAITS = 5
        /** 큰 병이 있는 상세 화면. CI 가 느리면 1.5초 안에 구슬이 다 쌓이지 않아 이따금 실패했다 (2026-12-24). */
        private const val JAR_SCREEN = "habit_detail"
        private const val JAR_WAITS = 14
    }
}
