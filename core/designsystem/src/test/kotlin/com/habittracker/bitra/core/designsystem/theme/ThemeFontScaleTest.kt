package com.habittracker.bitra.core.designsystem.theme

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 시스템 글꼴 크기를 키워도 앱 글씨는 그대로이고, 화면 배율(density)은 따라가는지 확인한다. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ThemeFontScaleTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun largeSystemFontScaleDoesNotReachTheApp() {
        var fontScale = 0f
        var density = 0f
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 3f, fontScale = 2f)) {
                HabitTrackerTheme {
                    fontScale = LocalDensity.current.fontScale
                    density = LocalDensity.current.density
                }
            }
        }
        assertEquals(1f, fontScale, 0f)
        assertEquals(3f, density, 0f)
    }
}
