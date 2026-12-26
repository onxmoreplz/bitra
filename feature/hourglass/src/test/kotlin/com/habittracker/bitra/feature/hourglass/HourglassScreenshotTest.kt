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

/** 모래시계 화면 캡처 테스트 (TEST-05). 프리뷰를 그려 `src/test/screenshots/` 의 기준 이미지와 비교한다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = RobolectricDeviceQualifiers.Pixel7)
class HourglassScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun setting() = capture("hourglass") { HourglassSettingPreview() }

    @Test
    fun running() = capture("hourglass_running") { HourglassRunningPreview() }

    @Test
    fun done() = capture("hourglass_done") { HourglassDonePreview() }


    private fun capture(name: String, content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        compose.setContent(content)
        compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    private companion object {
        const val SETTLE_MILLIS = 700L
    }
}
