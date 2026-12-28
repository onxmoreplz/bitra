package com.habittracker.bitra.feature.widget

import android.content.Context
import android.content.Intent
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.GlanceRemoteViews
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import com.habittracker.bitra.core.domain.DropBlock
import com.habittracker.bitra.core.model.BeadStyle
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 홈 화면 위젯 캡처 (TEST-05, 2026-12-28): 상태마다 하나씩, 낮과 밤. 런처가 그리는 RemoteViews 를 그대로 붙여 찍는다. */
@OptIn(ExperimentalGlanceRemoteViewsApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ko-${RobolectricDeviceQualifiers.Pixel7}")
class WidgetScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun widgetByDay() = capture("widget", night = false)

    @Test
    fun widgetByNight() = capture("widget_night", night = true)

    private fun capture(name: String, night: Boolean) {
        val context: Context = RuntimeEnvironment.getApplication()
        val rows = states.map { remoteViews(context, it, night) }.chunked(2)
        compose.setContent {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.background(HomeScreen).padding(16.dp),
            ) {
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        row.forEach { views ->
                            AndroidView(
                                factory = { FrameLayout(it).apply { addView(views.apply(it, this)) } },
                                modifier = Modifier.size(SIDE),
                            )
                        }
                    }
                }
            }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/ko/$name.png")
    }

    private fun remoteViews(context: Context, state: WidgetUiState, night: Boolean): RemoteViews = runBlocking {
        GlanceRemoteViews().compose(context, DpSize(SIDE, SIDE)) {
            WidgetContent(state = state, openApp = Intent(Intent.ACTION_MAIN), look = WidgetLook.of(night))
        }.remoteViews
    }

    private val jar = WidgetUiState.Jar(
        habitId = "1",
        title = "아침 스트레칭",
        beadStyle = BeadStyle.ALTERNATING,
        beadsInJar = 34,
        capacity = 100,
        todayBeads = 0,
        dailyLimit = 3,
        block = null,
        justAdded = false,
    )

    private val states = listOf(
        jar,
        jar.copy(beadsInJar = 35, todayBeads = 1, justAdded = true),
        jar.copy(title = "독서", beadStyle = BeadStyle.WHITE, beadsInJar = 7, capacity = 30),
        jar.copy(beadsInJar = 37, todayBeads = 3, block = DropBlock.DAILY_LIMIT),
        jar.copy(
            title = "물 마시기",
            beadStyle = BeadStyle.WOOD,
            beadsInJar = 14,
            capacity = 14,
            block = DropBlock.JAR_FULL,
        ),
        WidgetUiState.NoHabit,
    )

    private companion object {
        val SIDE = 160.dp
        val HomeScreen = Color(0xFF8FA3B0)
    }
}
