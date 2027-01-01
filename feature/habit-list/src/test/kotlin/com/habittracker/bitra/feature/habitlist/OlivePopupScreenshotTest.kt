package com.habittracker.bitra.feature.habitlist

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

/** 올리브나무 팝업 두 개의 캡처 테스트 (TEST-05). 창(Dialog) 안의 내용만 찍는다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = KOREAN)
class OlivePopupScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun statusOfASapling() = capture("ko/olive_status_first") { OliveStatusPreview(hours = 1) }

    @Test
    fun status() = capture("ko/olive_status") { OliveStatusPreview() }

    @Test
    fun statusOfAGrownTree() = capture("ko/olive_status_full") { OliveStatusPreview(hours = 1000) }

    @Test
    @Config(sdk = [34], qualifiers = RobolectricDeviceQualifiers.Pixel7)
    fun statusEnglish() = capture("olive_status") { OliveStatusPreview() }

    /** 아직 전 단계의 나무가 보이는 첫 순간. */
    @Test
    fun growthStarts() = capture("ko/olive_growth_start", FIRST_MILLIS) { OliveGrowthPreview() }

    /** 팡파레가 터진 직후. */
    @Test
    fun growthCheers() = capture("ko/olive_growth_cheer", CHEER_MILLIS) { OliveGrowthPreview() }

    @Test
    fun growth() = capture("ko/olive_growth") { OliveGrowthPreview() }

    @Test
    fun growthComplete() = capture("ko/olive_growth_full") { OliveGrowthPreview(stage = 20) }

    @Test
    @Config(sdk = [34], qualifiers = RobolectricDeviceQualifiers.Pixel7)
    fun growthEnglish() = capture("olive_growth") { OliveGrowthPreview() }

    private fun capture(name: String, millis: Long = GROWN_MILLIS, content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        compose.setContent(content)
        compose.mainClock.advanceTimeBy(millis)
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    private companion object {
        const val FIRST_MILLIS = 300L
        const val CHEER_MILLIS = 2100L

        /** 나무가 다 자란 뒤. */
        const val GROWN_MILLIS = 3000L
    }
}

private const val KOREAN = "ko-${RobolectricDeviceQualifiers.Pixel7}"
