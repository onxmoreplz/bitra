package com.habittracker.bitra.core.designsystem.theme

import android.app.Activity
import android.content.Context
import android.view.ContextThemeWrapper
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** 기기 글꼴 크기를 키워도 액티비티와, 그 컨텍스트로 만드는 창(대화상자·바텀 시트)의 글꼴 배율은 1 인지 확인한다. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FixFontScaleTest {

    @Test
    fun windowsOnTopOfTheActivityIgnoreTheSystemFontScale() {
        RuntimeEnvironment.setFontScale(2f)
        val activity = Robolectric.buildActivity(FixedActivity::class.java).create().get()
        assertEquals(1f, activity.resources.configuration.fontScale, 0f)
        val window = ContextThemeWrapper(activity, android.R.style.Theme_Material_Light_Dialog)
        assertEquals(1f, window.resources.configuration.fontScale, 0f)
    }

    class FixedActivity : Activity() {
        override fun attachBaseContext(newBase: Context) {
            super.attachBaseContext(newBase)
            fixFontScale()
        }
    }
}
