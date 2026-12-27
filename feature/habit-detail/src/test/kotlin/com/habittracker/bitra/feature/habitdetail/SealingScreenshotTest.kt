package com.habittracker.bitra.feature.habitdetail

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.JarSize
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/**
 * 뚜껑을 닫는 동안의 순간들 (TEST-05): 마개가 닫히고, 병이 그림자와 함께 들려 나가고, 빈 벽감에 새 병이 선다.
 * 움직임을 보는 그림이라 절반 크기로 둔다.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ko-${RobolectricDeviceQualifiers.Pixel7}")
class SealingScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private var state by mutableStateOf(
        HabitDetailState(
            isLoading = false,
            title = "물 마시기",
            startDate = LocalDate.of(2026, 10, 20),
            today = LocalDate.of(2026, 12, 1),
            jarSize = JarSize.TINY,
            beadStyle = BeadStyle.WOOD,
            totalBeads = JarSize.TINY.beads,
            todayBeads = 1,
            dailyLimit = 3,
        ),
    )

    @Test
    fun sealing() {
        warmPiles()
        compose.mainClock.autoAdvance = false
        compose.setContent {
            HabitTrackerTheme { HabitDetailScreen(state = state, onIntent = ::onIntent, onBack = {}) }
        }
        // 병 속 구슬은 다른 스레드에서 쌓으므로 실제 시간을 나눠 기다린다
        repeat(PILE_WAITS) {
            Thread.sleep(PILE_MILLIS)
            compose.mainClock.advanceTimeBy(PILE_MILLIS)
        }
        onIntent(HabitDetailIntent.SealJar)
        listOf(300L, 700L, 650L, 250L, 450L, 600L, 900L).forEachIndexed { i, step ->
            compose.mainClock.advanceTimeBy(step)
            capture("sealing_${i + 1}")
        }
    }

    private fun onIntent(intent: HabitDetailIntent) {
        state = HabitDetailReducer.reduce(state, intent)
    }

    @OptIn(ExperimentalRoborazziApi::class)
    private fun capture(name: String) = compose.onRoot().captureRoboImage(
        filePath = "src/test/screenshots/ko/$name.png",
        roborazziOptions = RoborazziOptions(recordOptions = RoborazziOptions.RecordOptions(resizeScale = HALF)),
    )

    private companion object {
        const val PILE_MILLIS = 300L
        const val PILE_WAITS = 14
        const val HALF = 0.5
    }
}
