package com.habittracker.bitra.feature.habitlist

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
 * 화면 캡처 테스트 (TEST-05). 프리뷰를 그대로 그려 `src/test/screenshots/` 의 기준 이미지와 비교한다.
 * 애니메이션이 있는 화면도 같은 그림이 나오도록 시계를 멈추고 정해진 만큼만 흘린다.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = RobolectricDeviceQualifiers.Pixel7)
class HabitListScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun habitList() = captureWithJars("habit_list") { HabitListScreenPreview() }

    @Test
    fun habitListEmpty() = capture("habit_list_empty") { HabitListScreenEmptyPreview() }

    @Test
    fun habitListOliveShelf() = capture("habit_list_olive_shelf") { HabitListScreenOliveShelfPreview() }

    @Test
    fun habitListOliveFloor() = capture("habit_list_olive_floor") { HabitListScreenOliveFloorPreview() }

    @Test
    fun habitListOliveGrew() = capture("habit_list_olive_grew") { HabitListScreenOliveGrewPreview() }

    private fun capture(name: String, content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        compose.setContent { HabitTrackerTheme(content = content) }
        compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    /**
     * 병이 실제로 그려진 뒤의 모습까지 찍는다. 100알 병의 구슬 더미는 백그라운드에서 미리 계산하므로
     * 멈춘 시계만 흘려서는 준비되지 않는다 — 실제 시간을 조금씩 기다리며 시계를 흘린다.
     */
    private fun captureWithJars(name: String, content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        compose.setContent { HabitTrackerTheme(content = content) }
        repeat(JAR_WAIT_ROUNDS) {
            Thread.sleep(JAR_WAIT_MILLIS)
            compose.mainClock.advanceTimeBy(JAR_STEP_MILLIS)
        }
        compose.mainClock.advanceTimeBy(JAR_FADE_MILLIS)
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    private companion object {
        const val JAR_WAIT_ROUNDS = 40
        const val JAR_WAIT_MILLIS = 200L
        const val JAR_STEP_MILLIS = 100L
        const val JAR_FADE_MILLIS = 1500L
        // 병이 나타난 뒤 끈·이름표·벽 그림자가 0.3초 더 뜬다: 구슬 더미가 늦게 준비되어도 다 뜬 뒤에 찍도록 넉넉히 기다린다
        const val SETTLE_MILLIS = 1500L
    }
}
