package com.habittracker.bitra.core.jarscene

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.habittracker.bitra.core.model.BeadColor
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.roundToInt

/**
 * 구슬이 떨어져 쌓이는 모습을 프레임 이미지로 뽑는다 (영상 확인용, 평소에는 건너뜀).
 * 환경 변수 `JAR_DROP_FRAMES` 가 있을 때만 돌고, `build/jar-drop-frames/` 에 JPEG 를 60fps 간격으로 쓴다.
 * 이어 붙이기는 사람이 ffmpeg 로 한다 (`.github/workflows/jar-drop-video.yml` 이 이미지를 올려 준다).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = RobolectricDeviceQualifiers.Pixel7)
class JarDropFramesTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun recordDrops() {
        assumeTrue(System.getenv("JAR_DROP_FRAMES") != null)
        val out = File("build/jar-drop-frames").apply { deleteRecursively(); mkdirs() }
        lateinit var simulation: JarSimulation
        var frame = 0
        // 소리를 맞춰 붙일 수 있게 부딪힌 순간을 함께 적는다: 프레임, 속력, 면, 좌우, 찬 정도
        val hits = File(out, "hits.csv")
        compose.setContent {
            simulation = rememberJarSimulation(initialBeadCount = START_BEADS, capacity = CAPACITY, onImpact = {
                hits.appendText("$frame,${it.speed},${it.surface},${it.side},${it.fill}\n")
            })
            val paint = remember {
                BeadPaint(List(CAPACITY) { if (it % 2 == 0) BeadColor.WOOD else BeadColor.WHITE })
            }
            Box(Modifier.width(SCENE_WIDTH).height(SCENE_HEIGHT)) {
                JarSceneView(simulation, paint, Modifier.fillMaxSize())
            }
        }
        // 미리 쌓는 동안은 시계가 저절로 흘러야 하고, 쌓은 뒤부터 한 프레임씩 직접 넘긴다
        compose.waitUntil(WAIT_MILLIS) { simulation.frame > 0L }
        compose.mainClock.autoAdvance = false
        // 구슬이 움직이는 동안은 화면이 "한가하지" 않아 captureToImage 가 기다리다 시간 초과가 난다.
        // 그래서 창의 뷰를 직접 비트맵에 그린다.
        val root = compose.activity.window.decorView
        val density = root.resources.displayMetrics.density
        val width = (SCENE_WIDTH.value * density).roundToInt()
        val height = (SCENE_HEIGHT.value * density).roundToInt()
        val full = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        fun shoot(frames: Int) = repeat(frames) {
            compose.mainClock.advanceTimeByFrame()
            full.eraseColor(0)
            root.draw(Canvas(full))
            val crop = Bitmap.createBitmap(full, 0, 0, width, height)
            File(out, "f%04d.jpg".format(frame++)).outputStream().use {
                crop.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it)
            }
        }
        shoot(LEAD_FRAMES)
        var target = START_BEADS
        repeat(SINGLE_DROPS) {
            simulation.showBeads(++target)
            shoot(FRAMES_PER_DROP)
        }
        // 한꺼번에 여러 알(되돌리기 후 다시 담기처럼 빠르게 누를 때)
        repeat(BURST) {
            simulation.showBeads(++target)
            shoot(BURST_GAP_FRAMES)
        }
        shoot(FRAMES_PER_DROP)
    }

    private companion object {
        const val CAPACITY = 100
        const val START_BEADS = 2
        const val SINGLE_DROPS = 4
        const val BURST = 6
        const val LEAD_FRAMES = 20
        const val FRAMES_PER_DROP = 100
        const val BURST_GAP_FRAMES = 12
        const val JPEG_QUALITY = 88
        const val WAIT_MILLIS = 30_000L
        val SCENE_WIDTH = 393.dp
        val SCENE_HEIGHT = 500.dp
    }
}
