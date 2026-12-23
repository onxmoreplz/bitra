package com.habittracker.bitra.feature.photoframe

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

/** 액자 화면 캡처 테스트 (TEST-05). 프리뷰를 그려 `src/test/screenshots/ko/` 의 기준 이미지와 비교한다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ko-${RobolectricDeviceQualifiers.Pixel7}")
class PhotoFrameKoScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun empty() = capture("photo_frame_empty") { PhotoFrameEmptyPreview() }

    @Test
    fun adjusting() = capture("photo_frame_adjust") { PhotoFrameAdjustPreview() }

    @Test
    fun filled() = capture("photo_frame_filled") { PhotoFrameFilledPreview() }

    private fun capture(name: String, content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        compose.setContent(content)
        compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
        compose.onRoot().captureRoboImage("src/test/screenshots/ko/$name.png")
    }

    private companion object {
        const val SETTLE_MILLIS = 700L
    }
}
