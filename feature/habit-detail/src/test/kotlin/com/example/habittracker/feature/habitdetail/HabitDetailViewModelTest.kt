package com.example.habittracker.feature.habitdetail

import androidx.lifecycle.SavedStateHandle
import com.example.habittracker.core.data.repository.HabitDraft
import com.example.habittracker.core.data.time.TimeSource
import com.example.habittracker.core.model.BeadPosition
import com.example.habittracker.core.model.BeadStyle
import com.example.habittracker.core.testing.MainDispatcherRule
import com.example.habittracker.core.testing.repository.TestBeadRepository
import com.example.habittracker.core.testing.repository.TestHabitRepository
import com.example.habittracker.feature.habitdetail.navigation.HABIT_ID_ARG
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class HabitDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val habits = TestHabitRepository()
    private val beads = TestBeadRepository()
    private val timeSource = TimeSource(Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneOffset.UTC))
    private lateinit var viewModel: HabitDetailViewModel

    @Before
    fun setUp() = runTest {
        habits.createHabit(HabitDraft("독서", null, LocalDate.of(2026, 12, 1), BeadStyle.WHITE))
        viewModel = HabitDetailViewModel(SavedStateHandle(mapOf(HABIT_ID_ARG to "habit-1")), habits, beads, timeSource)
    }

    @Test
    fun dropBeadStoresOneBead() = runTest {
        viewModel.onIntent(HabitDetailIntent.DropBead)
        assertEquals(1, viewModel.state.value.totalBeads)
        assertTrue(viewModel.state.value.showUndo)
    }

    @Test
    fun undoLastBeadRemovesIt() = runTest {
        viewModel.onIntent(HabitDetailIntent.DropBead)
        viewModel.onIntent(HabitDetailIntent.UndoLastBead)
        assertEquals(0, viewModel.state.value.totalBeads)
        assertFalse(viewModel.state.value.showUndo)
    }

    @Test
    fun startNewJarEmptiesTheFullJar() = runTest {
        repeat(100) { viewModel.onIntent(HabitDetailIntent.DropBead) }
        assertTrue(viewModel.state.value.isJarFullPending)
        viewModel.onIntent(HabitDetailIntent.DropBead)
        assertEquals("가득 찬 병에는 더 담기지 않는다", 100, viewModel.state.value.totalBeads)
        viewModel.onIntent(HabitDetailIntent.StartNewJar)
        assertEquals(0, viewModel.state.value.beadsInJar)
    }

    @Test
    fun dismissUndoHidesTheUndoPrompt() = runTest {
        viewModel.onIntent(HabitDetailIntent.DropBead)
        viewModel.onIntent(HabitDetailIntent.DismissUndo)
        assertFalse(viewModel.state.value.showUndo)
    }

    @Test
    fun pileSettledStoresPositionsOfNewBeads() = runTest {
        viewModel.onIntent(HabitDetailIntent.DropBead)
        val position = BeadPosition(0f, 0.006f, 0f)
        viewModel.onIntent(HabitDetailIntent.PileSettled(listOf(position)))
        assertEquals(position, beads.drops.value.single().restingPosition)
    }
}
