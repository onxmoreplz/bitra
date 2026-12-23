package com.habittracker.bitra.feature.habitcreate

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 한글 화면 캡처 테스트 (TEST-05). 영어 정본과 같은 화면을 한국어 언어팩으로 그린다.
 * 화면 캡처 테스트 (TEST-05). 프리뷰를 그대로 그려 `src/test/screenshots/` 의 기준 이미지와 비교한다.
 * 애니메이션이 있는 화면도 같은 그림이 나오도록 시계를 멈추고 정해진 만큼만 흘린다.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ko-${RobolectricDeviceQualifiers.Pixel7}")
class HabitCreateKoScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun habitCreate() = capture("habit_create") { HabitCreateScreenPreview() }

    @Test
    fun habitCreateNearLimitSaving() = capture("habit_create_near_limit_saving") { HabitCreateNearLimitSavingPreview() }

    @Test
    fun habitCreateFillTogether() = capture("habit_create_fill_together") { HabitCreateFillTogetherPreview() }

    /** 알림 상자와 습관 칸까지 한 장에 담기게 화면을 세로로 길게 해 찍는다 (스크롤하지 않는다). */
    @Test
    @Config(qualifiers = "+h1300dp")
    fun habitCreateReminder() = capture("habit_create_reminder") { HabitCreateReminderPreview() }

    @Test
    @Config(sdk = [34], qualifiers = FOLD_OPEN)
    fun habitCreateReminderFoldOpen() = capture("habit_create_reminder_foldopen") { HabitCreateReminderPreview() }

    private fun capture(name: String, content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        compose.setContent { HabitTrackerTheme(content = content) }
        compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
        compose.onRoot().captureRoboImage("src/test/screenshots/ko/$name.png")
    }

    private companion object {
        /** 펼친 폴드: 모든 화면이 창을 끝까지 채운다 (2026-12-23). */
        const val FOLD_OPEN = "ko-w673dp-h841dp-xhdpi"
        const val SETTLE_MILLIS = 700L
    }
}
