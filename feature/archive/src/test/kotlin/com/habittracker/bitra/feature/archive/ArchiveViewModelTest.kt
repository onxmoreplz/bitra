package com.habittracker.bitra.feature.archive

import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.DiaryEntry
import com.habittracker.bitra.core.model.DiaryHalf
import com.habittracker.bitra.core.model.DiaryVolume
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.JarSize
import com.habittracker.bitra.core.testing.MainDispatcherRule
import com.habittracker.bitra.core.testing.repository.TestBeadRepository
import com.habittracker.bitra.core.testing.repository.TestBirthdayRepository
import com.habittracker.bitra.core.testing.repository.TestDiaryRepository
import com.habittracker.bitra.core.testing.repository.TestHabitRepository
import com.habittracker.bitra.core.testing.repository.TestSharedJarRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.MonthDay
import java.time.ZoneOffset

class ArchiveViewModelTest {
    private val birthday = TestBirthdayRepository()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val habits = TestHabitRepository()
    private val beads = TestBeadRepository()
    private val diary = TestDiaryRepository(today = LocalDate.parse("2027-01-02"))
    private lateinit var viewModel: ArchiveViewModel

    // 필드 초기화로 만들면 MainDispatcherRule이 적용되기 전에 init의 viewModelScope(Main)가 실행된다 (TEST-03)
    @Before
    fun setUp() {
        val clock = Clock.fixed(Instant.parse("2026-12-17T12:00:00Z"), ZoneOffset.UTC)
        viewModel = ArchiveViewModel(habits, beads, TestSharedJarRepository(), diary, birthday, TimeSource(clock))
    }

    private fun tinyHabit(sealedAtBeads: Int?): Habit {
        val t = Instant.parse("2026-12-01T00:00:00Z")
        return Habit(
            id = "a",
            title = "습관",
            subtitle = null,
            startDate = LocalDate.of(2026, 12, 1),
            beadStyle = BeadStyle.WHITE,
            createdAt = t,
            updatedAt = t,
            jarSize = JarSize.TINY,
            sealedAtBeads = sealedAtBeads,
        )
    }

    @Test
    fun withoutHabitsTheCabinetIsLoadedAndEmpty() = runTest {
        val state = viewModel.state.value
        assertFalse(state.isLoading)
        assertEquals(0, state.jars.size)
    }

    @Test
    fun sealingAFullJarPutsItInTheCabinet() = runTest {
        habits.habits.value = listOf(tinyHabit(sealedAtBeads = null))
        repeat(JarSize.TINY.beads) { beads.drop("a") }
        assertEquals(0, viewModel.state.value.jars.size)

        habits.habits.value = listOf(tinyHabit(sealedAtBeads = JarSize.TINY.beads))
        assertEquals(1, viewModel.state.value.jars.size)
    }

    @Test
    fun onlyPastDiariesAreInTheCabinet() = runTest {
        val created = Instant.parse("2026-12-30T09:00:00Z")
        diary.entries.value = listOf("2026-12-30", "2026-03-01", "2027-01-01")
            .map { DiaryEntry(LocalDate.parse(it), "글", created) }
        val shelved = listOf(DiaryVolume(DiaryHalf(2026, 2), 1), DiaryVolume(DiaryHalf(2026, 1), 1))
        assertEquals(shelved, viewModel.state.value.diaries)
    }

    @Test
    fun openDiaryNavigatesToThatBook() = runTest {
        viewModel.onIntent(ArchiveIntent.OpenDiary(DiaryHalf(2026, 1)))
        assertEquals(ArchiveSideEffect.NavigateToDiary(DiaryHalf(2026, 1)), viewModel.sideEffect.first())
    }

    @Test
    fun openHabitNavigatesToIt() = runTest {
        viewModel.onIntent(ArchiveIntent.OpenHabit("a"))
        assertEquals(ArchiveSideEffect.NavigateToHabit("a"), viewModel.sideEffect.first())
    }

    @Test
    fun anOpenJarStaysOpenWhenRecordsChange() = runTest {
        habits.habits.value = listOf(tinyHabit(sealedAtBeads = JarSize.TINY.beads))
        repeat(JarSize.TINY.beads) { beads.drop("a") }
        viewModel.onIntent(ArchiveIntent.OpenJar("a#1"))
        viewModel.onIntent(ArchiveIntent.ShowHabit("a"))
        beads.drop("a")
        assertEquals("a", viewModel.state.value.shownHabitId)
        assertEquals("a#1", viewModel.state.value.openJar?.key)

        viewModel.onIntent(ArchiveIntent.CloseJar)
        assertEquals(null, viewModel.state.value.openJar)
    }

    @Test
    fun aSavedBirthdayIsKeptAndSitsInTheCabinet() {
        viewModel.onIntent(ArchiveIntent.SaveBirthday(MonthDay.of(8, 20)))
        assertEquals(MonthDay.of(8, 20), birthday.birthday.value)
        assertEquals(MonthDay.of(8, 20), viewModel.state.value.cabinet?.birthday)
    }
}
