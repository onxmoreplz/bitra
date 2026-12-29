package com.habittracker.bitra.feature.onboarding

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.testing.LanguageRule
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 스페인어·일본어·중국어 화면 캡처 테스트 (TEST-05, 2026-12-29). 한국어·영어 말고 앱이 지원하는 언어로 주요 화면을 그려
 * 넘치거나 잘리는 글, 그려지지 않는 글자를 본다. 언어가 여럿이라 기준 이미지는 절반 크기로 둔다.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = RobolectricDeviceQualifiers.Pixel7)
class OnboardingLanguagesScreenshotTest(private val language: String) {

    private val compose = createComposeRule()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(LanguageRule(language)).around(compose)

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
        compose.onRoot().captureRoboImage("src/test/screenshots/$language/$name.png", roborazziOptions = HalfSize)
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun languages() = LanguageRule.Translated

        /** 목록([languages])은 Robolectric 밖에서 먼저 읽힌다. 그때 만들면 실패하므로 쓸 때 만든다. */
        private val HalfSize by lazy {
            RoborazziOptions(recordOptions = RoborazziOptions.RecordOptions(resizeScale = 0.5))
        }

        private const val SETTLE_MILLIS = 700L
        private const val WAIT_STEPS = 60
        private const val WAIT_STEP_MILLIS = 100L
        private const val FRAME_MILLIS = 50L
    }
}
