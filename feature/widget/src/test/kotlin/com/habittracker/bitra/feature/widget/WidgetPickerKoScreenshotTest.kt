package com.habittracker.bitra.feature.widget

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

/** 위젯 병 고르기 화면 캡처 테스트 (TEST-05). 기준 이미지는 `src/test/screenshots/ko/` 에 있다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ko-${RobolectricDeviceQualifiers.Pixel7}")
class WidgetPickerKoScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun habitPicker() {
        compose.setContent { HabitPickerPreview() }
        compose.onRoot().captureRoboImage("src/test/screenshots/ko/widget_habit_picker.png")
    }
}
