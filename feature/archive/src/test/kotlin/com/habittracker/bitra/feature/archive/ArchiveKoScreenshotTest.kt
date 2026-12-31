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

/** 보관함 화면 캡처 테스트 (TEST-05). 프리뷰를 그려 `src/test/screenshots/ko/` 의 기준 이미지와 비교한다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ko-${RobolectricDeviceQualifiers.Pixel7}")
class ArchiveKoScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    /** 병은 구슬 더미가 준비돼야 그려진다. 미리 쌓아 두어 캡처에 병이 나오게 한다. */
    @Before
    fun piles() = runBlocking { CAPACITIES.forEach { settledPile(it, it) } }

    @Test
    fun jars() = capture("archive") { ArchivePreview() }

    @Test
    fun single() = capture("archive_single") { ArchiveSinglePreview() }

    @Test
    fun empty() = capture("archive_empty") { ArchiveEmptyPreview() }

    @Test
    @Config(sdk = [34], qualifiers = FOLD_OPEN)
    fun jarsFoldOpen() = capture("archive_foldopen") { ArchivePreview() }

    @Test
    fun diaries() = capture("archive_diaries") { ArchiveDiariesPreview() }

    @Test
    @Config(sdk = [34], qualifiers = FOLD_OPEN)
    fun diariesFoldOpen() = capture("archive_diaries_foldopen") { ArchiveDiariesPreview() }

    @Test
    fun manyDiaries() = capture("archive_many_diaries") { ArchiveManyDiariesPreview() }

    @Test
    fun manyJars() = capture("archive_many_jars") { ArchiveManyJarsPreview() }

    @Test
    fun oneHabit() = capture("archive_one_habit") { ArchiveOneHabitPreview() }

    @Test
    @Config(sdk = [34], qualifiers = FOLD_OPEN)
    fun manyJarsFoldOpen() = capture("archive_many_jars_foldopen") { ArchiveManyJarsPreview() }

    @Test
    fun beadCabinetBirthday() = capture("bead_cabinet_birthday") { BeadCabinetBirthdayPreview() }

    @Test
    fun birthday() = capture("birthday_sheet") { BirthdayPreview() }

    @Test
    fun jarPage() = capture("archive_jar") { JarPagePreview() }

    @Test
    fun jarPageWithoutNotes() = capture("archive_jar_no_notes") { JarPageWithoutNotesPreview() }

    @Test
    @Config(sdk = [34], qualifiers = FOLD_OPEN)
    fun jarPageFoldOpen() = capture("archive_jar_foldopen") { JarPagePreview() }

    @Test
    @Config(sdk = [34], qualifiers = NARROW)
    fun jarsNarrow() = capture("archive_narrow") { ArchivePreview() }

    @Test
    fun beadCabinet() = capture("bead_cabinet") { BeadCabinetPreview() }

    @Test
    fun beadCabinetFirst() = capture("bead_cabinet_first") { BeadCabinetFirstPreview() }

    @Test
    fun beadCabinetChosen() = capture("bead_cabinet_chosen") { BeadCabinetChosenPreview() }

    @Test
    @Config(sdk = [34], qualifiers = FOLD_OPEN)
    fun beadCabinetFoldOpen() = capture("bead_cabinet_foldopen") { BeadCabinetPreview() }

    @Test
    @Config(sdk = [34], qualifiers = NARROW)
    fun beadCabinetNarrow() = capture("bead_cabinet_narrow") { BeadCabinetPreview() }

    private fun capture(name: String, content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        compose.setContent(content)
        // 작은 병 그림은 화면이 뜬 뒤 백그라운드에서 한 장씩 그린다. 다 그려질 때까지 시간을 조금씩 보낸다
        repeat(WAIT_STEPS) {
            Thread.sleep(WAIT_STEP_MILLIS)
            compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/ko/$name.png")
    }

    private companion object {
        /** 펼친 폴드: 모든 화면이 창을 끝까지 채운다 (2026-12-23). */
        const val FOLD_OPEN = "ko-w673dp-h841dp-xhdpi"

        /** 가장 좁은 폰. */
        const val NARROW = "ko-w320dp-h640dp-xhdpi"
        const val SETTLE_MILLIS = 300L
        const val WAIT_STEPS = 30
        const val WAIT_STEP_MILLIS = 150L
        val CAPACITIES = listOf(14, 30, 100)
    }
}
