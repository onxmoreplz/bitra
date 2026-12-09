package com.habittracker.bitra.feature.paywall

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

/** 화면 캡처 테스트 (TEST-05): 결제 시트의 구독 가능·구독 중·불러오기 실패. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ko-${RobolectricDeviceQualifiers.Pixel7}")
class PaywallKoScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun offers() = capture("paywall_offers") { PaywallSheetPreview() }

    @Test
    fun subscribed() = capture("paywall_subscribed") { PaywallSubscribedPreview() }

    @Test
    fun unavailable() = capture("paywall_unavailable") { PaywallUnavailablePreview() }

    private fun capture(name: String, content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        compose.setContent { HabitTrackerTheme(content = content) }
        compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
        compose.onRoot().captureRoboImage("src/test/screenshots/ko/$name.png")
    }

    private companion object {
        const val SETTLE_MILLIS = 700L
    }
}
