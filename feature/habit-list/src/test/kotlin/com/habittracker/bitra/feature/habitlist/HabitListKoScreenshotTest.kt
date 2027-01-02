package com.habittracker.bitra.feature.habitlist

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.DayPart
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
class HabitListKoScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun habitList() = capture("habit_list") { HabitListScreenPreview() }

    @Test
    fun habitListMorning() = capture("habit_list_morning") { HabitListScreenPreview(DayPart.MORNING) }

    @Test
    fun habitListNoon() = capture("habit_list_noon") { HabitListScreenPreview(DayPart.NOON) }

    @Test
    fun habitListEvening() = capture("habit_list_evening") { HabitListScreenPreview(DayPart.EVENING) }

    @Test
    fun habitListDusk() = capture("habit_list_dusk") { HabitListScreenPreview(DayPart.DUSK) }

    @Test
    fun habitListNight() = capture("habit_list_night") { HabitListScreenPreview(DayPart.NIGHT) }

    @Test
    fun habitListMany() = capture("habit_list_many") { HabitListScreenManyPreview() }

    @Test
    fun habitListEmpty() = capture("habit_list_empty") { HabitListScreenEmptyPreview() }

    @Test
    fun habitListOliveFloor() = capture("habit_list_olive_floor") { HabitListScreenOliveFloorPreview() }

    @Test
    fun habitListOliveGrew() = capture("habit_list_olive_grew") { HabitListScreenOliveGrewPreview() }

    private fun capture(name: String, content: @Composable () -> Unit) {
        warmPiles()
        compose.mainClock.autoAdvance = false
        compose.setContent { HabitTrackerTheme(content = content) }
        compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
        compose.onRoot().captureRoboImage("src/test/screenshots/ko/$name.png")
    }

    private companion object {
        // 병이 나타난 뒤 끈·이름표·벽 그림자가 0.3초 더 뜬다: 구슬 더미가 늦게 준비되어도 다 뜬 뒤에 찍도록 넉넉히 기다린다
        const val SETTLE_MILLIS = 1500L
    }
}
