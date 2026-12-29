package com.habittracker.bitra.feature.archive

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import com.habittracker.bitra.core.jarscene.settledPile
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 밤의 화면 (2026-12-28). 어두워진 벽 위의 글과 종이 위의 글이 모두 읽히는지, 빛을 빠뜨려 하얗게 뜬 물건이 없는지 본다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ko-${RobolectricDeviceQualifiers.Pixel7}")
class ArchiveNightScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    /** 병은 구슬 더미가 준비돼야 그려진다. */
    @Before
    fun piles() = runBlocking { CAPACITIES.forEach { settledPile(it, it) } }

    @Test
    fun jars() = capture("archive_night") { ArchiveNightPreview() }

    @Test
    fun manyJars() = capture("archive_night_many_jars") { ArchiveNightManyJarsPreview() }

    @Test
    fun jarPage() = capture("archive_night_jar") { JarPageNightPreview() }

    @Test
    @Config(sdk = [34], qualifiers = FOLD_OPEN)
    fun jarsFoldOpen() = capture("archive_night_foldopen") { ArchiveNightPreview() }

    @Test
    fun beadCabinet() = capture("bead_cabinet_night") { BeadCabinetNightPreview() }

    private fun capture(name: String, content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        compose.setContent(content)
        // 작은 병 그림은 화면이 뜬 뒤 백그라운드에서 한 장씩 그린다 (ArchiveKoScreenshotTest 와 같다)
        repeat(WAIT_STEPS) {
            Thread.sleep(WAIT_STEP_MILLIS)
            compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/ko/$name.png")
    }

    private companion object {
        const val FOLD_OPEN = "ko-w673dp-h841dp-xhdpi"
        const val SETTLE_MILLIS = 300L
        const val WAIT_STEPS = 30
        const val WAIT_STEP_MILLIS = 150L
        val CAPACITIES = listOf(14, 30, 100)
    }
}
