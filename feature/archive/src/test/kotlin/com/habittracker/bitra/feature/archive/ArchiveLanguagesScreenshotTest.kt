package com.habittracker.bitra.feature.archive

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.habittracker.bitra.core.jarscene.settledPile
import com.habittracker.bitra.core.testing.LanguageRule
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 스페인어·일본어·중국어 화면 캡처 테스트 (TEST-05, 2026-12-29). 한국어·영어 말고 앱이 지원하는 언어로 주요 화면을 그려
 * 넘치거나 잘리는 글, 그려지지 않는 글자를 본다. 언어가 여럿이라 기준 이미지는 절반 크기로 둔다.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = RobolectricDeviceQualifiers.Pixel7)
class ArchiveLanguagesScreenshotTest(private val language: String) {

    private val compose = createComposeRule()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(LanguageRule(language)).around(compose)

    /** 병은 구슬 더미가 준비돼야 그려진다. 미리 쌓아 두어 캡처에 병이 나오게 한다. */
    @Before
    fun piles() = runBlocking { CAPACITIES.forEach { settledPile(it, it) } }

    @Test
    fun jars() = capture("archive") { ArchivePreview() }

    private fun capture(name: String, content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        compose.setContent(content)
        // 작은 병 그림은 화면이 뜬 뒤 백그라운드에서 한 장씩 그린다. 다 그려질 때까지 시간을 조금씩 보낸다
        repeat(WAIT_STEPS) {
            Thread.sleep(WAIT_STEP_MILLIS)
            compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/$language/$name.png", roborazziOptions = HalfSize)
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun languages() = LanguageRule.Translated

        /** 목록([languages])은 Robolectric 밖에서 먼저 읽힌다. 그때 만들면 실패하므로 쓸 때 만든다. */
        private val HalfSize by lazy {
            RoborazziOptions(recordOptions = RoborazziOptions.RecordOptions(resizeScale = 0.5))
        }

        private const val SETTLE_MILLIS = 300L
        private const val WAIT_STEPS = 30
        private const val WAIT_STEP_MILLIS = 150L
        private val CAPACITIES = listOf(14, 30, 100)
    }
}
