package com.habittracker.bitra.core.jarscene

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.EventBead
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 위젯이 쓰는 병 비트맵 (2026-12-10). 같은 병을 0·14·60·100알로 나란히 그려 위젯의 모습을 확인한다 (TEST-05).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = RobolectricDeviceQualifiers.Pixel7)
class JarStillBitmapTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Test
    fun bitmapHasTheWidgetAspectAndDrawsSomething() {
        val bitmap = jarStillBitmap(context, 30, BeadColors(BeadStyle.ALTERNATING.colorsFor(30)), 100, WIDTH_PX)
        assertEquals(WIDTH_PX, bitmap.width)
        assertEquals(WIDTH_PX / JAR_BITMAP_ASPECT, bitmap.height.toFloat(), 1f)
        // 가운데 아래(구슬이 쌓이는 곳)가 비어 있지 않다
        assertTrue(android.graphics.Color.alpha(bitmap.getPixel(bitmap.width / 2, bitmap.height * 4 / 5)) > 0)
    }

    @Test
    fun aSealedJarIsDrawnOnceWithItsCork() = runBlocking {
        val jar = SealedJar(BeadStyle.WOOD.colorsFor(14), WIDTH_PX)
        val image = SealedJarImages.load(context, jar)
        assertSame(image, SealedJarImages.load(context, SealedJar(BeadStyle.WOOD.colorsFor(14), WIDTH_PX)))
        // 마개는 병 입구 위, 그림 맨 위 가까이에 얹힌다
        val top = image.asAndroidBitmap().getPixel(image.width / 2, image.height / 25)
        assertTrue(android.graphics.Color.alpha(top) > 0)
    }

    @Test
    fun jarsWithFourAmounts() {
        compose.setContent {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.background(Color(0xFFF7F4EE)).padding(16.dp),
            ) {
                AMOUNTS.forEach { (beads, capacity) ->
                    val colors = BeadColors(BeadStyle.ALTERNATING.colorsFor(beads))
                    JarPicture(jarStillBitmap(context, beads, colors, capacity, WIDTH_PX))
                }
                JarPicture(jarStillBitmap(context, 40, BeadColors(List(40) { BeadColor.WHITE }), 100, WIDTH_PX))
            }
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("src/test/screenshots/jar_still_bitmap.png")
    }

    /** 기념일 구슬 열네 가지가 병 안에서 앞 구슬에 가리지 않고 보인다. */
    @Test
    fun jarWithEveryEventBead() {
        val events = EventBead.entries.associateBy { it.ordinal * EVENT_STEP }
        val beads = BeadColors(BeadStyle.ALTERNATING.colorsFor(100), events)
        compose.setContent {
            Row(modifier = Modifier.background(Color(0xFFF7F4EE)).padding(16.dp)) {
                Image(
                    bitmap = jarStillBitmap(context, 100, beads, 100, WIDTH_PX * 2).asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.width(JAR_WIDTH * 3),
                )
            }
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("src/test/screenshots/jar_event_beads.png")
    }

    @androidx.compose.runtime.Composable
    private fun JarPicture(bitmap: android.graphics.Bitmap) {
        Image(bitmap = bitmap.asImageBitmap(), contentDescription = null, modifier = Modifier.width(JAR_WIDTH))
    }

    private companion object {
        const val WIDTH_PX = 320
        const val EVENT_STEP = 7
        val JAR_WIDTH = 80.dp
        val AMOUNTS = listOf(0 to 100, 14 to 14, 60 to 100, 100 to 100)
    }
}
