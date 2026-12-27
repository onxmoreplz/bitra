package com.habittracker.bitra.feature.habitdetail

import androidx.lifecycle.SavedStateHandle
import com.habittracker.bitra.core.data.notice.AppNotice
import com.habittracker.bitra.core.data.notice.AppNotices
import com.habittracker.bitra.core.data.repository.HabitDraft
import com.habittracker.bitra.core.data.repository.HabitEdit
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.model.BeadPosition
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.JarSize
import com.habittracker.bitra.core.testing.MainDispatcherRule
import com.habittracker.bitra.core.testing.repository.TestAccountRepository
import com.habittracker.bitra.core.testing.repository.TestBeadRepository
import com.habittracker.bitra.core.testing.repository.TestSharedJarRepository
import com.habittracker.bitra.core.testing.repository.TestReminderRepository
import com.habittracker.bitra.core.testing.repository.TestSettingsRepository
import com.habittracker.bitra.core.testing.repository.TestHabitLocks
import com.habittracker.bitra.core.testing.repository.TestHabitRepository
import com.habittracker.bitra.feature.habitdetail.navigation.HABIT_ID_ARG
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalTime
import java.time.DayOfWeek
import com.habittracker.bitra.core.model.ReminderSettings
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
    private val settings = TestSettingsRepository()
    private val reminders = TestReminderRepository()
    private val sharedJars = TestSharedJarRepository(habits)
    private val account = TestAccountRepository()
    private val locks = TestHabitLocks()
    private val notices = AppNotices()
    private lateinit var viewModel: HabitDetailViewModel

    @Before
    fun setUp() = runTest {
        habits.createHabit(HabitDraft("독서", null, LocalDate.of(2026, 12, 1), BeadStyle.WHITE))
        val handle = SavedStateHandle(mapOf(HABIT_ID_ARG to "habit-1"))
        viewModel = HabitDetailViewModel(
            handle,
            habits,
            beads,
            timeSource,
            HabitDetailServices(settings, reminders, sharedJars, account, locks, notices),
        )
    }

    @Test
    fun dropBeadStoresOneBead() = runTest {
        viewModel.onIntent(HabitDetailIntent.DropBead)
        assertEquals(1, viewModel.state.value.totalBeads)
        assertTrue(viewModel.state.value.showUndo)
    }

    @Test
    fun aLockedHabitKeepsItsRecordsButOpensTheUpgradeInsteadOfAddingABead() = runTest {
        viewModel.onIntent(HabitDetailIntent.DropBead)
        locks.lockedIds.value = setOf("habit-1")
        viewModel.onIntent(HabitDetailIntent.DropBead)
        assertEquals(HabitDetailSideEffect.RequireUpgrade, viewModel.sideEffect.first())
        assertEquals(1, viewModel.state.value.totalBeads)
        assertTrue(viewModel.state.value.isMainActionEnabled)
        locks.lockedIds.value = emptySet()
        viewModel.onIntent(HabitDetailIntent.DropBead)
        assertEquals(2, viewModel.state.value.totalBeads)
    }

    @Test
    fun appResumedRecomputesTodayAfterMidnight() = runTest {
        val clock = MovableClock(Instant.parse("2026-12-01T12:00:00Z"))
        val movingViewModel = HabitDetailViewModel(
            SavedStateHandle(mapOf(HABIT_ID_ARG to "habit-1")),
            habits,
            beads,
            TimeSource(clock),
            HabitDetailServices(settings, reminders, sharedJars, account, locks, notices),
        )
        assertEquals(LocalDate.of(2026, 12, 1), movingViewModel.state.value.today)
        clock.now = Instant.parse("2026-12-02T01:00:00Z")
        movingViewModel.onIntent(HabitDetailIntent.AppResumed)
        assertEquals(LocalDate.of(2026, 12, 2), movingViewModel.state.value.today)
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
        // 하루 한도(최대 10)에 걸리지 않게 이 테스트에서만 한도를 크게 둔다
        habits.updateHabit("habit-1", HabitEdit("독서", JarSize.LARGE, dailyLimit = 1_000))
        repeat(100) { viewModel.onIntent(HabitDetailIntent.DropBead) }
        assertTrue(viewModel.state.value.isJarFullPending)
        viewModel.onIntent(HabitDetailIntent.DropBead)
        assertEquals("가득 찬 병에는 더 담기지 않는다", 100, viewModel.state.value.totalBeads)
        viewModel.onIntent(HabitDetailIntent.SealJar)
        viewModel.onIntent(HabitDetailIntent.SealingFinished)
        assertEquals(0, viewModel.state.value.beadsInJar)
        // 봉인은 저장되어 화면을 다시 열어도 새 병이 이어진다
        assertEquals(100, habits.habits.value.single().sealedAtBeads)
        // 병이 화면에서 사라지므로 보관함에 넣었다고 알린다
        assertEquals(AppNotice.JarSealed, notices.posted.first())
    }

    @Test
    fun savingANoteStoresItOnTheJustAddedBead() = runTest {
        viewModel.onIntent(HabitDetailIntent.DropBead)
        viewModel.onIntent(HabitDetailNoteIntent.AddNoteToLastBead)
        viewModel.onIntent(HabitDetailNoteIntent.TypeBeadNote("Ran 5k"))
        viewModel.onIntent(HabitDetailNoteIntent.SaveBeadNote)
        assertEquals("Ran 5k", beads.drops.value.single().note)
        assertEquals(null, viewModel.state.value.noteEditor)
    }

    @Test
    fun cancellingANoteSavesNothing() = runTest {
        viewModel.onIntent(HabitDetailIntent.DropBead)
        val id = beads.drops.value.single().id
        viewModel.onIntent(HabitDetailNoteIntent.EditBeadNote(id))
        viewModel.onIntent(HabitDetailNoteIntent.TypeBeadNote("draft"))
        viewModel.onIntent(HabitDetailNoteIntent.CancelBeadNote)
        assertEquals(null, beads.drops.value.single().note)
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

    @Test
    fun askingToDeleteOnlyShowsTheConfirmation() = runTest {
        viewModel.onIntent(HabitDetailIntent.AskDeleteHabit)
        assertTrue(viewModel.state.value.confirmingDelete)
        assertTrue(habits.deletedIds.isEmpty())
    }

    @Test
    fun cancelingKeepsTheHabit() = runTest {
        viewModel.onIntent(HabitDetailIntent.AskDeleteHabit)
        viewModel.onIntent(HabitDetailIntent.CancelDeleteHabit)
        assertFalse(viewModel.state.value.confirmingDelete)
        assertTrue(habits.deletedIds.isEmpty())
    }

    @Test
    fun confirmingDeletesTheHabitAndLeaves() = runTest {
        val title = habits.habits.value.first { it.id == "habit-1" }.title
        viewModel.onIntent(HabitDetailIntent.AskDeleteHabit)
        viewModel.onIntent(HabitDetailIntent.ConfirmDeleteHabit)
        assertEquals(listOf("habit-1"), habits.deletedIds)
        assertFalse(viewModel.state.value.confirmingDelete)
        assertEquals(HabitDetailSideEffect.HabitDeleted, viewModel.sideEffect.first())
        assertEquals(AppNotice.JarDeleted(title), notices.posted.first())
    }

    @Test
    fun savingTheEditUpdatesTheHabitAndClearsPositionsWhenTheJarGrows() = runTest {
        habits.createHabit(HabitDraft("소형", null, LocalDate.of(2026, 12, 1), BeadStyle.WHITE, JarSize.SMALL))
        val smallViewModel = HabitDetailViewModel(
            SavedStateHandle(mapOf(HABIT_ID_ARG to "habit-2")),
            habits,
            beads,
            timeSource,
            HabitDetailServices(settings, reminders, sharedJars, account, locks, notices),
        )
        smallViewModel.onIntent(HabitDetailIntent.DropBead)
        beads.saveRestingPositions(mapOf("bead-0" to BeadPosition(0f, 0f, 0f)))
        smallViewModel.onIntent(HabitDetailIntent.StartEditHabit)
        smallViewModel.onIntent(HabitDetailIntent.EditHabitTitle("대형"))
        smallViewModel.onIntent(HabitDetailIntent.ChooseEditJarSize(JarSize.LARGE))
        smallViewModel.onIntent(HabitDetailIntent.SaveEditHabit)
        val habit = habits.habits.value.first { it.id == "habit-2" }
        assertEquals("대형", habit.title)
        assertEquals(JarSize.LARGE, habit.jarSize)
        assertEquals(null, beads.drops.value.single().restingPosition)
    }

    @Test
    fun turningSoundsOffReachesTheState() = runTest {
        settings.setSoundsEnabled(false)
        assertFalse(viewModel.state.value.feedback.soundsEnabled)
        assertTrue(viewModel.state.value.feedback.hapticsEnabled)
    }

    @Test
    fun editDialogStartsFromTheSavedReminderAndSavesChanges() = runTest {
        reminders.set("habit-1", ReminderSettings(enabled = true, time = LocalTime.of(21, 0)))
        viewModel.onIntent(HabitDetailIntent.StartEditHabit)
        assertEquals(LocalTime.of(21, 0), viewModel.state.value.edit?.reminder?.time)

        viewModel.onIntent(HabitDetailIntent.ToggleEditReminderDay(DayOfWeek.MONDAY))
        viewModel.onIntent(HabitDetailIntent.ChooseEditReminderTime(LocalTime.of(7, 0)))
        viewModel.onIntent(HabitDetailIntent.TurnEditReminder(false))
        viewModel.onIntent(HabitDetailIntent.SaveEditHabit)

        val saved = reminders.get("habit-1")
        assertEquals(false, saved.enabled)
        assertEquals(LocalTime.of(7, 0), saved.time)
        assertEquals(false, DayOfWeek.MONDAY in saved.days)
    }

    @Test
    fun openingTheInviteSheetFetchesAFreshCodeAndSharingSendsTheLink() = runTest {
        viewModel.onIntent(HabitDetailSharedIntent.OpenInvite)
        val ready = viewModel.state.value.invite as InviteSheet.Ready
        assertEquals("4KQ7PZ", ready.code)
        assertTrue(ready.link.endsWith("/j/4KQ7PZ"))

        viewModel.onIntent(HabitDetailSharedIntent.ShareInvite)
        assertEquals(HabitDetailSideEffect.ShareInvite("독서", ready), viewModel.sideEffect.first())

        viewModel.onIntent(HabitDetailSharedIntent.CloseInvite)
        assertEquals(null, viewModel.state.value.invite)
    }

    @Test
    fun aFullJarCannotBeInvitedTo() = runTest {
        sharedJars.inviteResult = com.habittracker.bitra.core.data.repository.CreateInviteResult.JarFull
        viewModel.onIntent(HabitDetailSharedIntent.OpenInvite)
        assertEquals(InviteSheet.JarFull, viewModel.state.value.invite)
    }

    @Test
    fun leavingOpensTheNewPersonalJar() = runTest {
        viewModel.onIntent(HabitDetailSharedIntent.AskLeave)
        assertEquals(LeaveDialog.Asking, viewModel.state.value.leave)

        viewModel.onIntent(HabitDetailSharedIntent.ConfirmLeave)

        assertEquals(HabitDetailSideEffect.LeftJar("personal-1"), viewModel.sideEffect.first())
        assertEquals(listOf("habit-1"), sharedJars.left)
        assertEquals(AppNotice.LeftJar(ownJar = true), notices.posted.first())
    }

    @Test
    fun aFailedLeaveKeepsTheDialogOpenToTryAgain() = runTest {
        sharedJars.leaveResult = com.habittracker.bitra.core.data.repository.LeaveResult.Failed
        viewModel.onIntent(HabitDetailSharedIntent.AskLeave)
        viewModel.onIntent(HabitDetailSharedIntent.ConfirmLeave)

        assertEquals(LeaveDialog.Failed, viewModel.state.value.leave)
        viewModel.onIntent(HabitDetailSharedIntent.CancelLeave)
        assertEquals(null, viewModel.state.value.leave)
    }
}

private class MovableClock(var now: Instant) : Clock() {
    override fun getZone() = ZoneOffset.UTC

    override fun withZone(zone: java.time.ZoneId?): Clock = this

    override fun instant(): Instant = now
}
