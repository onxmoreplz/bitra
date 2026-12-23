package com.habittracker.bitra.feature.onboarding

import android.provider.Settings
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
import org.robolectric.RuntimeEnvironment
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
class OnboardingKoScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun onboarding() = capture("onboarding") { OnboardingScreenPreview() }

    @Test
    fun onboardingBeadPage() = capture("onboarding_page1") {
        OnboardingScreen(state = OnboardingState(page = 0), onIntent = {})
    }

    @Test
    fun onboardingJarPage() = capture("onboarding_page2") {
        OnboardingScreen(state = OnboardingState(page = 1), onIntent = {})
    }

    @Test
    @Config(sdk = [34], qualifiers = FOLD_OPEN)
    fun onboardingFoldOpen() = capture("onboarding_foldopen") { OnboardingScreenPreview() }

    private fun capture(name: String, content: @Composable () -> Unit) {
        // 구슬 연출은 끈 상태(끝 장면 한 장)로 그린다. 그래야 같은 그림이 나온다
        Settings.Global.putFloat(
            RuntimeEnvironment.getApplication().contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            0f,
        )
        compose.mainClock.autoAdvance = false
        compose.setContent { HabitTrackerTheme(content = content) }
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
