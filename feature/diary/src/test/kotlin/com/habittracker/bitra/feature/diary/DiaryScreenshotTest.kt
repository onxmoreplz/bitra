package com.habittracker.bitra.feature.diary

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

/** 다이어리 화면 캡처 테스트 (TEST-05). 프리뷰를 그려 `src/test/screenshots/` 의 기준 이미지와 비교한다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = RobolectricDeviceQualifiers.Pixel7)
class DiaryScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun list() = capture("diary_list") { DiaryListPreview() }

    @Test
    fun listEmpty() = capture("diary_list_empty") { DiaryListEmptyPreview() }

    @Test
    fun listPast() = capture("diary_list_past") { DiaryListPastPreview() }

    @Test
    fun listShelved() = capture("diary_list_shelved") { DiaryListShelvedPreview() }

    @Test
    fun editor() = capture("diary_editor") { DiaryEditorPreview() }

    @Test
    fun listLongMonth() = capture("diary_list_long_month") { DiaryListLongMonthPreview() }

    @Test
    fun editorEmpty() = capture("diary_editor_empty") { DiaryEditorEmptyPreview() }

    @Test
    fun readOnly() = capture("diary_read_only") { DiaryReadOnlyPreview() }

    @Test
    fun listSixWeeks() = capture("diary_list_six_weeks") { DiaryListSixWeeksPreview() }

    @Test
    fun editorKeyboard() = capture("diary_editor_keyboard") { DiaryEditorKeyboardPreview() }

    @Test
    fun revert() = capture("diary_revert") { DiaryRevertPreview() }

    @Test
    fun editorNarrow() = capture("diary_editor_narrow") { DiaryEditorNarrowPreview() }

    @Test
    fun feed() = capture("diary_feed") { DiaryFeedPreview() }

    @Test
    fun feedSearch() = capture("diary_feed_search") { DiaryFeedSearchPreview() }

    @Test
    fun erase() = capture("diary_erase") { DiaryErasePreview() }

    @Test
    fun locked() = capture("diary_locked") { DiaryLockedPreview() }

    private fun capture(name: String, content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        compose.setContent { HabitTrackerTheme(content = content) }
        compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    private companion object {
        const val SETTLE_MILLIS = 700L
    }
}
