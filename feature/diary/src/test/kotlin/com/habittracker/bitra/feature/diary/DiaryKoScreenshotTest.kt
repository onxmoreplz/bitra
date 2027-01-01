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

/** 다이어리 화면 캡처 테스트 (TEST-05). 프리뷰를 그려 `src/test/screenshots/ko/` 의 기준 이미지와 비교한다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ko-${RobolectricDeviceQualifiers.Pixel7}")
class DiaryKoScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun list() = capture("diary_list") { DiaryListPreview() }

    @Test
    fun listFull() = capture("diary_list_full") { DiaryListFullPreview() }

    @Test
    fun listEmpty() = capture("diary_list_empty") { DiaryListEmptyPreview() }

    @Test
    fun listLong() = capture("diary_list_long") { DiaryListLongPreview() }

    @Test
    fun listPast() = capture("diary_list_past") { DiaryListPastPreview() }

    @Test
    fun editor() = capture("diary_editor") { DiaryEditorPreview() }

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

    @Test
    @Config(sdk = [34], qualifiers = FOLD_OPEN)
    fun listFoldOpen() = capture("diary_list_foldopen") { DiaryListPreview() }

    @Test
    @Config(sdk = [34], qualifiers = FOLD_OPEN)
    fun listEmptyFoldOpen() = capture("diary_list_empty_foldopen") { DiaryListEmptyPreview() }

    @Test
    @Config(sdk = [34], qualifiers = FOLD_ROTATED)
    fun listFoldRotated() = capture("diary_list_foldrotated") { DiaryListPreview() }

    @Test
    @Config(sdk = [34], qualifiers = TABLET)
    fun listTablet() = capture("diary_list_tablet") { DiaryListPreview() }

    @Test
    @Config(sdk = [34], qualifiers = FOLD_OPEN)
    fun editorFoldOpen() = capture("diary_editor_foldopen") { DiaryEditorPreview() }

    @Test
    @Config(sdk = [34], qualifiers = FOLD_OPEN)
    fun feedFoldOpen() = capture("diary_feed_foldopen") { DiaryFeedPreview() }

    private fun capture(name: String, content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        compose.setContent { HabitTrackerTheme(content = content) }
        compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
        compose.onRoot().captureRoboImage("src/test/screenshots/ko/$name.png")
    }

    private companion object {
        /** 펼친 폴드: 모든 화면이 창을 끝까지 채운다 (2026-12-23). */
        const val FOLD_OPEN = "ko-w673dp-h841dp-xhdpi"
        const val FOLD_ROTATED = "ko-w841dp-h673dp-land-xhdpi"
        const val TABLET = "ko-w800dp-h1280dp-xhdpi"
        const val SETTLE_MILLIS = 700L
    }
}
