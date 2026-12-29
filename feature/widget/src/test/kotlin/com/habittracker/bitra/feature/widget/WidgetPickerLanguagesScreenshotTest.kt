package com.habittracker.bitra.feature.widget

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.habittracker.bitra.core.testing.LanguageRule
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 스페인어·일본어·중국어 화면 캡처 테스트 (TEST-05, 2026-12-29). 한국어·영어 말고 앱이 지원하는 언어로 주요 화면을 그려
 * 넘치거나 잘리는 글, 그려지지 않는 글자를 본다. 언어가 여럿이라 기준 이미지는 절반 크기로 둔다.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = RobolectricDeviceQualifiers.Pixel7)
class WidgetPickerLanguagesScreenshotTest(private val language: String) {

    private val compose = createComposeRule()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(LanguageRule(language)).around(compose)

    @Test
    fun habitPicker() {
        compose.setContent { HabitPickerPreview() }
        compose.onRoot().captureRoboImage(
            "src/test/screenshots/$language/widget_habit_picker.png",
            roborazziOptions = HalfSize,
        )
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun languages() = LanguageRule.Translated

        /** 목록([languages])은 Robolectric 밖에서 먼저 읽힌다. 그때 만들면 실패하므로 쓸 때 만든다. */
        private val HalfSize by lazy {
            RoborazziOptions(recordOptions = RoborazziOptions.RecordOptions(resizeScale = 0.5))
        }
    }
}
