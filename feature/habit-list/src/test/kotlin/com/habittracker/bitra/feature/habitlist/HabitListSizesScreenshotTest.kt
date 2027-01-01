package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.habittracker.bitra.core.designsystem.component.LargeScreenFrame
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.DayPart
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
class HabitListSizesScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    @Config(sdk = [34], qualifiers = SMALL)
    fun habitListSmall() = capture("habit_list_small") { HabitListScreenPreview() }

    @Test
    @Config(sdk = [34], qualifiers = FOLD_OPEN)
    fun habitListFoldOpen() = capture("habit_list_foldopen") { HabitListScreenPreview() }

    @Test
    @Config(sdk = [34], qualifiers = FOLD_OPEN)
    fun habitListNightFoldOpen() = capture("habit_list_night_foldopen") { HabitListScreenPreview(DayPart.NIGHT) }

    @Test
    @Config(sdk = [34], qualifiers = TABLET)
    fun habitListTablet() = capture("habit_list_tablet") { HabitListScreenPreview() }

    @Test
    @Config(sdk = [34], qualifiers = LANDSCAPE)
    fun habitListLandscape() = capture("habit_list_landscape") { HabitListScreenPreview() }

    @Test
    @Config(sdk = [34], qualifiers = SMALL)
    fun habitListEmptySmall() = capture("habit_list_empty_small") { HabitListScreenEmptyPreview() }

    @Test
    @Config(sdk = [34], qualifiers = FOLD_OPEN)
    fun habitListEmptyFoldOpen() = capture("habit_list_empty_foldopen") { HabitListScreenEmptyPreview() }

    @Test
    @Config(sdk = [34], qualifiers = TABLET)
    fun habitListEmptyTablet() = capture("habit_list_empty_tablet") { HabitListScreenEmptyPreview() }

    @Test
    @Config(sdk = [34], qualifiers = LANDSCAPE)
    fun habitListEmptyLandscape() = capture("habit_list_empty_landscape") { HabitListScreenEmptyPreview() }

    @Test
    @Config(sdk = [34], qualifiers = SMALL)
    fun oliveSmall() = capture("habit_list_olive_floor_small") { HabitListScreenOliveFloorPreview() }

    @Test
    @Config(sdk = [34], qualifiers = FOLD_OPEN)
    fun oliveFoldOpen() = capture("habit_list_olive_floor_foldopen") { HabitListScreenOliveFloorPreview() }

    @Test
    @Config(sdk = [34], qualifiers = TABLET)
    fun oliveTablet() = capture("habit_list_olive_floor_tablet") { HabitListScreenOliveFloorPreview() }

    @Test
    @Config(sdk = [34], qualifiers = LANDSCAPE)
    fun oliveLandscape() = capture("habit_list_olive_floor_landscape") { HabitListScreenOliveFloorPreview() }

    // 목록 맨 아래의 방(마루·러그·보관함·나무)이 스크롤 없이 다 보이게 세로로 긴 화면에서 찍는다 (2026-12-22)
    @Test
    @Config(sdk = [34], qualifiers = TALL)
    fun roomWithTree() = capture("habit_list_room_tree") { HabitListScreenRoomPreview() }

    @Test
    @Config(sdk = [34], qualifiers = TALL)
    fun roomWithoutTree() = capture("habit_list_room_cabinet") { HabitListScreenRoomCabinetPreview() }

    /** 새해: 병은 아직 없고 지난 다이어리만 있는 보관함, 선반에는 새 표지. */
    @Test
    @Config(sdk = [34], qualifiers = TALL)
    fun roomNewYear() = capture("habit_list_new_year") { HabitListScreenNewYearPreview() }

    @Test
    @Config(sdk = [34])
    fun shelvedDiary() = capture("shelved_diary") { ShelvedDiaryPreview() }

    private fun capture(name: String, content: @Composable () -> Unit) {
        warmPiles()
        compose.mainClock.autoAdvance = false
        compose.setContent { HabitTrackerTheme { LargeScreenFrame { frame -> Box(frame) { content() } } } }
        // 그릇의 기념일 구슬은 화면이 뜬 뒤 백그라운드에서 읽는다. 한 번에 흘리면 그릇이 빈 채로 찍힐 때가 있었다 (2027-01-01)
        repeat(STEPS) {
            Thread.sleep(STEP_MILLIS)
            compose.mainClock.advanceTimeBy(STEP_MILLIS)
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/sizes/$name.png")
    }

    private companion object {
        // 병이 나타난 뒤 끈·이름표·벽 그림자가 0.3초 더 뜬다: 구슬 더미가 늦게 준비되어도 다 뜬 뒤에 찍도록 넉넉히 기다린다
        const val STEPS = 15
        const val STEP_MILLIS = 100L
        const val TALL = "w411dp-h1400dp-xxhdpi"
        const val SMALL = "w320dp-h568dp-xhdpi"
        const val FOLD_OPEN = "w673dp-h841dp-xxhdpi"
        const val TABLET = "w800dp-h1280dp-xhdpi"
        const val LANDSCAPE = "w915dp-h412dp-land-xxhdpi"
    }
}
