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

    @Test
    @Config(sdk = [34], qualifiers = FOLD_OPEN)
    fun enterCodeFoldOpen() = capture("join_jar_code_foldopen") { JoinJarCodePreview() }

    private fun capture(name: String, content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        compose.setContent(content)
        compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
        // 병 장면은 쌓인 구슬을 백그라운드에서 계산한다. 끝날 때까지 실제 시간으로 기다리며 프레임을 흘린다
        repeat(WAIT_STEPS) {
            Thread.sleep(WAIT_STEP_MILLIS)
            compose.mainClock.advanceTimeBy(FRAME_MILLIS)
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/ko/$name.png")
    }

    private companion object {
        /** 펼친 폴드: 모든 화면이 창을 끝까지 채운다 (2026-12-23). */
        const val FOLD_OPEN = "ko-w673dp-h841dp-xhdpi"
        const val SETTLE_MILLIS = 700L
        const val WAIT_STEPS = 60
        const val WAIT_STEP_MILLIS = 100L
        const val FRAME_MILLIS = 50L
    }
}
