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
    fun habitSheetSmall() = capture("habit_sheet_small") { HabitSheetPreview() }

    @Test
    @Config(sdk = [34], qualifiers = FOLD_OPEN)
    fun habitSheetFoldOpen() = capture("habit_sheet_foldopen") { HabitSheetPreview() }

    @Test
    @Config(sdk = [34], qualifiers = TABLET)
    fun habitSheetTablet() = capture("habit_sheet_tablet") { HabitSheetPreview() }

    @Test
    @Config(sdk = [34], qualifiers = LANDSCAPE)
    fun habitSheetLandscape() = capture("habit_sheet_landscape") { HabitSheetPreview() }

    @Test
    @Config(sdk = [34], qualifiers = SMALL)
    fun monthBoardSmall() = capture("month_board_page_small") { MonthBoardPagePreview() }

    @Test
    @Config(sdk = [34], qualifiers = FOLD_OPEN)
    fun monthBoardFoldOpen() = capture("month_board_page_foldopen") { MonthBoardPagePreview() }

    @Test
    @Config(sdk = [34], qualifiers = TABLET)
    fun monthBoardTablet() = capture("month_board_page_tablet") { MonthBoardPagePreview() }

    @Test
    @Config(sdk = [34], qualifiers = LANDSCAPE)
    fun monthBoardLandscape() = capture("month_board_page_landscape") { MonthBoardPagePreview() }

    @Test
    @Config(sdk = [34], qualifiers = SMALL)
    fun yearBoardSmall() = capture("year_board_page_small") { YearBoardPagePreview() }

    @Test
    @Config(sdk = [34], qualifiers = FOLD_OPEN)
    fun yearBoardFoldOpen() = capture("year_board_page_foldopen") { YearBoardPagePreview() }

    @Test
    @Config(sdk = [34], qualifiers = TABLET)
    fun yearBoardTablet() = capture("year_board_page_tablet") { YearBoardPagePreview() }

    @Test
    @Config(sdk = [34], qualifiers = LANDSCAPE)
    fun yearBoardLandscape() = capture("year_board_page_landscape") { YearBoardPagePreview() }

    private fun capture(name: String, content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        compose.setContent { HabitTrackerTheme { LargeScreenFrame { frame -> Box(frame) { content() } } } }
        compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
        compose.onRoot().captureRoboImage("src/test/screenshots/sizes/$name.png")
    }

    private companion object {
        const val SETTLE_MILLIS = 700L

        const val JAR_WAIT_STEPS = 30
        const val JAR_WAIT_MILLIS = 100L
        const val SMALL = "w320dp-h568dp-xhdpi"
        const val FOLD_OPEN = "w673dp-h841dp-xxhdpi"
        const val TABLET = "w800dp-h1280dp-xhdpi"
        const val LANDSCAPE = "w915dp-h412dp-land-xxhdpi"
    }
}
