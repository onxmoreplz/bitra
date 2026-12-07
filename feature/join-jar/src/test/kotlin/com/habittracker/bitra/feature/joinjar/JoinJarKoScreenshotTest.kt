package com.habittracker.bitra.feature.joinjar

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

/** 화면 캡처 테스트 (TEST-05): 코드 입력, 참여, 문제 카드. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ko-${RobolectricDeviceQualifiers.Pixel7}")
class JoinJarKoScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun enterCode() = capture("join_jar_code") { JoinJarCodePreview() }

    @Test
    fun ready() = capture("join_jar_ready") { JoinJarReadyPreview() }

    @Test
    fun expired() = capture("join_jar_expired") { JoinJarExpiredPreview() }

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
