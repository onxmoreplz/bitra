package com.habittracker.bitra.core.jarscene

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import com.habittracker.bitra.core.model.BeadColor
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 2D 병 장면 캡처 (TEST-05). 구슬을 미리 쌓아 둔 병을 창가 배경 위에 그린다.
 * 쌓는 계산은 백그라운드에서 돌아 모양이 완전히 같지는 않을 수 있으나, 같은 시드라 같은 무더기가 나온다.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = RobolectricDeviceQualifiers.Pixel7)
class JarSceneScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun jarWithBeads() = capture("jar_scene", beads = BEADS, lid = false)

    @Test
    fun sealedJar() = capture("jar_scene_sealed", beads = FULL, lid = true)

    /** 방금 담은 구슬의 빛과 더미 윗면 지시선 (2026-12-18). 34알 위에 한 알을 떨어뜨려 멈춘 뒤 찍는다. */
    @Test
    fun calloutAndHighlight() {
        lateinit var simulation: JarSimulation
        compose.setContent {
            simulation = rememberJarSimulation(initialBeadCount = BEADS_BEFORE, capacity = FULL, onImpact = {})
            val paint = androidx.compose.runtime.remember {
                BeadPaint(List(FULL) { if (it % 2 == 0) BeadColor.WOOD else BeadColor.WHITE })
            }
            val style = TextStyle(fontSize = TextUnit(11f, TextUnitType.Sp))
            val callout = Callout("35번째 구슬", style, rememberTextMeasurer())
            SceneBox {
                JarSceneView(
                    simulation,
                    paint,
                    Modifier.fillMaxSize(),
                    callout = callout,
                    highlightLatest = true,
                )
            }
        }
        compose.waitUntil(WAIT_MILLIS) { simulation.frame > 0L }
        simulation.showBeads(BEADS_BEFORE + 1)
        compose.waitUntil(WAIT_MILLIS) { simulation.beadCount == BEADS_BEFORE + 1 && simulation.settled }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("src/test/screenshots/jar_scene_callout.png")
    }

    private fun capture(name: String, beads: Int, lid: Boolean) {
        lateinit var simulation: JarSimulation
        compose.setContent {
            simulation = rememberJarSimulation(initialBeadCount = beads, capacity = FULL, onImpact = {})
            val paint = androidx.compose.runtime.remember {
                BeadPaint(List(FULL) { if (it % 2 == 0) BeadColor.WOOD else BeadColor.WHITE })
            }
            SceneBox { JarSceneView(simulation, paint, Modifier.fillMaxSize()) }
        }
        compose.waitUntil(WAIT_MILLIS) { simulation.frame > 0L }
        if (lid) simulation.showLid(true)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Composable
    private fun SceneBox(content: @Composable () -> Unit) {
        Box(Modifier.width(SCENE_WIDTH).height(SCENE_HEIGHT)) {
            content()
        }
    }

    private companion object {
        const val BEADS = 60
        const val BEADS_BEFORE = 34
        const val FULL = 100
        const val WAIT_MILLIS = 30_000L
        val SCENE_WIDTH = 393.dp
        val SCENE_HEIGHT = 500.dp
    }
}
