package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.habittracker.bitra.core.designsystem.component.LargeScreenFrame
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 화면 크기별 캡처 테스트 (TEST-05, 2026-12-14). 작은 폰·폴드 펼침·태블릿·가로에서 화면이 깨지지 않는지 본다.
 * 앱과 같게 [LargeScreenFrame] 안에 그린다.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HabitDetailSizesScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    @Config(sdk = [34], qualifiers = SMALL)
    fun jarCaptionSmall() = capture("jar_caption_small") { JarCaptionPreview() }

    @Test
    @Config(sdk = [34], qualifiers = FOLD_OPEN)
    fun jarCaptionFoldOpen() = capture("jar_caption_foldopen") { JarCaptionPreview() }

    @Test
    @Config(sdk = [34], qualifiers = TABLET)
    fun jarCaptionTablet() = capture("jar_caption_tablet") { JarCaptionPreview() }

    @Test
    @Config(sdk = [34], qualifiers = LANDSCAPE)
    fun jarCaptionLandscape() = capture("jar_caption_landscape") { JarCaptionPreview() }

    @Test
    @Config(sdk = [34], qualifiers = MID)
    fun habitDetailMid() = capture("habit_detail_mid") { HabitDetailScreenPreview() }

    @Test
    @Config(sdk = [34], qualifiers = SMALL)
    fun sharedHabitDetailSmall() = capture("habit_detail_shared_small") { SharedHabitDetailPreview() }

    @Test
    @Config(sdk = [34], qualifiers = "ko-$SMALL")
    fun habitDetailLongTitleSmall() = capture("habit_detail_long_title_small") { HabitDetailLongTitlePreview() }

    @Test
    @Config(sdk = [34], qualifiers = SMALL)
    fun habitDetailSmall() = capture("habit_detail_small") { HabitDetailScreenPreview() }

    @Test
    @Config(sdk = [34], qualifiers = FOLD_OPEN)
    fun habitDetailFoldOpen() = capture("habit_detail_foldopen") { HabitDetailScreenPreview() }

    @Test
    @Config(sdk = [34], qualifiers = TABLET)
    fun habitDetailTablet() = capture("habit_detail_tablet") { HabitDetailScreenPreview() }

    @Test
    @Config(sdk = [34], qualifiers = LANDSCAPE)
    fun habitDetailLandscape() = capture("habit_detail_landscape") { HabitDetailScreenPreview() }

    @Test
    @Config(sdk = [34], qualifiers = SMALL)
    fun historySmall() = capture("year_board_page_small") { HistoryPagePreview() }

    @Test
    @Config(sdk = [34], qualifiers = FOLD_OPEN)
    fun historyFoldOpen() = capture("year_board_page_foldopen") { HistoryPagePreview() }

    @Test
    @Config(sdk = [34], qualifiers = TABLET)
    fun historyTablet() = capture("year_board_page_tablet") { HistoryPagePreview() }

    @Test
    @Config(sdk = [34], qualifiers = LANDSCAPE)
    fun historyLandscape() = capture("year_board_page_landscape") { HistoryPagePreview() }

    @Test
    @Config(sdk = [34], qualifiers = SMALL)
    fun editHabitSmall() = capture("edit_habit_small") { EditHabitPagePreview() }

    @Test
    @Config(sdk = [34], qualifiers = SMALL_TALL)
    fun editHabitReminderSmall() = capture("edit_habit_reminder_small") { EditHabitPageReminderPreview() }

    @Test
    @Config(sdk = [34], qualifiers = FOLD_OPEN)
    fun editHabitFoldOpen() = capture("edit_habit_foldopen") { EditHabitPagePreview() }

    @Test
    @Config(sdk = [34], qualifiers = FOLD_ROTATED)
    fun habitDetailFoldRotated() = capture("habit_detail_foldrotated") { HabitDetailScreenPreview() }

    @Test
    @Config(sdk = [34], qualifiers = FOLD_ROTATED)
    fun historyFoldRotated() = capture("year_board_page_foldrotated") { HistoryPagePreview() }

    // 기록 화면은 길다. 처음부터 끝까지 한 장에 담아 본다
    @Test
    @Config(sdk = [34], qualifiers = LONG_PAGE)
    fun historyWhole() = capture("year_board_page_whole") { HistoryPagePreview() }

    @Test
    @Config(sdk = [34], qualifiers = "ko-$LONG_PAGE")
    fun historyWholeKo() = capture("year_board_page_whole_ko") { HistoryPagePreview() }

    @Test
    @Config(sdk = [34], qualifiers = LONG_PAGE)
    fun sharedHistoryWhole() = capture("shared_year_board_page_whole") { SharedHistoryPagePreview() }

    private fun capture(name: String, content: @Composable () -> Unit) {
        warmPiles()
        compose.mainClock.autoAdvance = false
        compose.setContent { HabitTrackerTheme { LargeScreenFrame { frame -> Box(frame) { content() } } } }
        compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
        // 병 속 구슬은 다른 스레드에서 쌓는다. 실제 시간을 나눠 기다려야 병이 빠진 채 찍히지 않는다
        repeat(if (name.startsWith(JAR_SCREEN)) JAR_WAITS else PILE_WAITS) {
            Thread.sleep(PILE_MILLIS)
            compose.mainClock.advanceTimeBy(PILE_MILLIS)
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/sizes/$name.png")
    }

    private companion object {
        const val SETTLE_MILLIS = 700L
        const val PILE_MILLIS = 300L
        const val PILE_WAITS = 5

        /** 큰 병이 있는 상세 화면. CI 가 느리면 1.5초 안에 구슬이 다 쌓이지 않아 이따금 실패했다 (2026-12-24). */
        const val JAR_SCREEN = "habit_detail"
        const val JAR_WAITS = 14
        const val SMALL = "w320dp-h568dp-xhdpi"

        /** 흔한 작은 폰 (360×740dp). 벽감과 위 여백이 함께 줄어드는 가운데 크기다. */
        const val MID = "w360dp-h740dp-xhdpi"

        /** 좁은 폭에서 아래쪽까지 한 장에 담으려고 높이만 늘린 것. */
        const val SMALL_TALL = "w320dp-h1000dp-xhdpi"
        const val LONG_PAGE = "w411dp-h2300dp-xhdpi"
        const val FOLD_OPEN = "w673dp-h841dp-xxhdpi"
        const val TABLET = "w800dp-h1280dp-xhdpi"
        const val FOLD_ROTATED = "w841dp-h673dp-land-xhdpi"
        const val LANDSCAPE = "w915dp-h412dp-land-xxhdpi"
    }
}
