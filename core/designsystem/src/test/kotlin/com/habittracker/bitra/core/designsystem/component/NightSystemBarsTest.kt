package com.habittracker.bitra.core.designsystem.component

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.view.WindowCompat
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 밤에는 상태 바의 글자가 어두운 벽에 묻히지 않는다. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NightSystemBarsTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val bars get() = compose.activity.window.let { WindowCompat.getInsetsController(it, it.decorView) }

    /** 시작 화면이 끝나며 시스템이 어두운 아이콘으로 되돌린 뒤에도 밤의 밝은 아이콘으로 돌아온다. */
    @Test
    fun nightIconsComeBackAfterTheSplash() {
        compose.setContent { NightSystemBars(night = true) }
        compose.runOnIdle {
            bars.isAppearanceLightStatusBars = true
            compose.activity.window.restoreBarIcons()
            assertFalse(bars.isAppearanceLightStatusBars)
        }
    }

    @Test
    fun dayKeepsTheDarkIcons() {
        compose.setContent { NightSystemBars(night = false) }
        compose.runOnIdle {
            compose.activity.window.restoreBarIcons()
            assertTrue(bars.isAppearanceLightStatusBars)
        }
    }
}
