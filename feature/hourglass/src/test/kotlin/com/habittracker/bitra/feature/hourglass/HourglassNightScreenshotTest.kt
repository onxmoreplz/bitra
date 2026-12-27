package com.habittracker.bitra.feature.hourglass

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 밤의 화면 (2026-12-28). 어두워진 벽 위의 글과 종이 위의 글이 모두 읽히는지, 빛을 빠뜨려 하얗게 뜬 물건이 없는지 본다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ko-${RobolectricDeviceQualifiers.Pixel7}")
class HourglassNightScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun setting() = capture("hourglass_night") { HourglassNightPreview() }

    @Test
    fun running() = capture("hourglass_night_running") { HourglassNightRunningPreview() }

    @Test
    @Config(sdk = [34], qualifiers = FOLD_OPEN)
    fun runningFoldOpen() = capture("hourglass_night_foldopen") { HourglassNightRunningPreview() }

    private fun capture(name: String, content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        compose.setContent(content)
        compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
        compose.onRoot().captureRoboImage("src/test/screenshots/ko/$name.png")
    }

    private companion object {
        const val FOLD_OPEN = "ko-w673dp-h841dp-xhdpi"
        const val SETTLE_MILLIS = 700L
    }
}
