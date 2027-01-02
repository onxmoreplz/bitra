package com.habittracker.bitra.feature.habitlist

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import com.habittracker.bitra.core.model.DayPart
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 기념일의 메인 화면 (TEST-05). 구슬 그림을 다른 스레드에서 읽은 뒤에야 떨어지므로 실제 시간을 나눠 기다린다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ko-${RobolectricDeviceQualifiers.Pixel7}")
class EventDayScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun eventDay() = capture("habit_list_event") { HabitListScreenEventPreview() }

    @Test
    fun eventNight() = capture("habit_list_event_night") { HabitListScreenEventPreview(DayPart.NIGHT) }

    @Test
    fun eventEarned() = capture("habit_list_event_earned") { HabitListScreenEventPreview(earned = true) }

    private fun capture(name: String, content: @Composable () -> Unit) {
        warmPiles()
        compose.mainClock.autoAdvance = false
        compose.setContent(content)
        repeat(WAITS) {
            Thread.sleep(WAIT_MILLIS)
            compose.mainClock.advanceTimeBy(WAIT_MILLIS * 2)
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/ko/$name.png")
    }

    private companion object {
        const val WAITS = 15
        const val WAIT_MILLIS = 150L
    }
}
