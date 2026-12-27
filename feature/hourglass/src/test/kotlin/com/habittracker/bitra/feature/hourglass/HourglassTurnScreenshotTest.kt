package com.habittracker.bitra.feature.hourglass

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration
import java.time.Instant

/** 뒤집는 동안과 그 뒤의 순간들 (TEST-05): 모래가 유리 안에 있고 넓이가 이어지는지 본다. 움직임을 보는 그림이라 절반 크기로 둔다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ko-${RobolectricDeviceQualifiers.Pixel7}")
class HourglassTurnScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private var state by mutableStateOf(HourglassState(minutes = 40))

    @Test
    fun turning() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            HabitTrackerTheme { HourglassScreen(state = state, onIntent = {}, onBack = {}, loadedAtOnce = true) }
        }
        compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
        state = state.copy(
            phase = HourglassPhase.Running,
            turnedAt = Instant.parse("2026-12-27T00:53:00Z"),
            left = Duration.ofMinutes(40),
        )
        listOf(420L, 200L, 200L, 340L, 900L).forEachIndexed { i, step ->
            compose.mainClock.advanceTimeBy(step)
            capture("hourglass_turn_${i + 1}")
        }
        // 첫 숨: 벽이 밝아지고 말이 떠오른다. 그 뒤로는 숫자와 글자가 물러나 모래와 빛만 남는다
        compose.mainClock.advanceTimeBy(BREATH_MILLIS)
        capture("hourglass_breath")
        compose.mainClock.advanceTimeBy(QUIET_MILLIS)
        capture("hourglass_quiet")
    }

    @OptIn(ExperimentalRoborazziApi::class)
    private fun capture(name: String) = compose.onRoot().captureRoboImage(
        filePath = "src/test/screenshots/ko/$name.png",
        roborazziOptions = RoborazziOptions(recordOptions = RoborazziOptions.RecordOptions(resizeScale = HALF)),
    )

    private companion object {
        const val SETTLE_MILLIS = 700L
        const val BREATH_MILLIS = 2_200L
        const val QUIET_MILLIS = 34_000L
        const val HALF = 0.5
    }
}
