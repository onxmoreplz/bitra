package com.habittracker.bitra.feature.archive

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 보관함 화면 캡처 테스트 (TEST-05). 프리뷰를 그려 `src/test/screenshots/ko/` 의 기준 이미지와 비교한다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ko-${RobolectricDeviceQualifiers.Pixel7}")
class ArchiveKoScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun shelves() = capture("archive") { ArchivePreview() }

    @Test
    fun single() = capture("archive_single") { ArchiveSinglePreview() }

    @Test
    fun empty() = capture("archive_empty") { ArchiveEmptyPreview() }

    @Test
    @Config(sdk = [34], qualifiers = FOLD_OPEN)
    fun shelvesFoldOpen() = capture("archive_foldopen") { ArchivePreview() }

    @Test
    fun diaries() = capture("archive_diaries") { ArchiveDiariesPreview() }

    @Test
    @Config(sdk = [34], qualifiers = FOLD_OPEN)
    fun diariesFoldOpen() = capture("archive_diaries_foldopen") { ArchiveDiariesPreview() }

    @Test
    fun manyDiaries() = capture("archive_many_diaries") { ArchiveManyDiariesPreview() }

    private fun capture(name: String, content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        compose.setContent(content)
        compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
        compose.onRoot().captureRoboImage("src/test/screenshots/ko/$name.png")
    }

    private companion object {
        /** 펼친 폴드: 모든 화면이 창을 끝까지 채운다 (2026-12-23). */
        const val FOLD_OPEN = "ko-w673dp-h841dp-xhdpi"
        const val SETTLE_MILLIS = 700L
    }
}
