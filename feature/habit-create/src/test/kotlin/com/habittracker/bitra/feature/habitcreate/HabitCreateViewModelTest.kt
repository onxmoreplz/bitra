package com.habittracker.bitra.feature.habitcreate

import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.domain.HabitCreation
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.testing.MainDispatcherRule
import com.habittracker.bitra.core.testing.repository.TestAccountRepository
import com.habittracker.bitra.core.testing.repository.TestHabitRepository
import com.habittracker.bitra.core.testing.repository.TestSharedJarRepository
import com.habittracker.bitra.core.testing.repository.TestReminderRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneOffset

class HabitCreateViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val habits = TestHabitRepository()
    private val reminders = TestReminderRepository()
    private val shared = TestSharedJarRepository(habits)
    private val account = TestAccountRepository()
    private val timeSource = TimeSource(Clock.fixed(Instant.parse("2026-12-01T00:00:00Z"), ZoneOffset.UTC))
    private lateinit var viewModel: HabitCreateViewModel

    // 지금은 init에서 코루틴을 시작하지 않지만, 시작하게 되면 같은 문제가 생기므로 Rule 적용 뒤에 만든다
    @Before
    fun setUp() {
        viewModel = HabitCreateViewModel(habits, shared, reminders, account, timeSource)
    }

    @Test
    fun reminderIsSavedForTheNewHabitOnlyWhenTurnedOn() = runTest {
        viewModel.onIntent(HabitCreateIntent.EditTitle("독서"))
        viewModel.onIntent(HabitCreateIntent.ChooseDailyLimit(3))
        viewModel.onIntent(HabitCreateIntent.TurnReminder(true))
        viewModel.onIntent(HabitCreateIntent.ChooseReminderTime(LocalTime.of(7, 30)))
        viewModel.onIntent(HabitCreateIntent.Submit)
        viewModel.sideEffect.first()
        val saved = reminders.get("habit-1")
        assertEquals(true, saved.enabled)
        assertEquals(LocalTime.of(7, 30), saved.time)
    }

    @Test
    fun noReminderIsSavedWhenLeftOff() = runTest {
        viewModel.onIntent(HabitCreateIntent.EditTitle("독서"))
        viewModel.onIntent(HabitCreateIntent.ChooseDailyLimit(3))
        viewModel.onIntent(HabitCreateIntent.Submit)
        viewModel.sideEffect.first()
        assertEquals(emptyMap<String, Any>(), reminders.all.value)
    }

    @Test
    fun submitSavesTrimmedDraftAndNavigatesToDetail() = runTest {
        viewModel.onIntent(HabitCreateIntent.EditTitle("독서"))
        viewModel.onIntent(HabitCreateIntent.ChooseDailyLimit(3))
        viewModel.onIntent(HabitCreateIntent.Submit)
        assertEquals(HabitCreateSideEffect.NavigateToDetail("habit-1"), viewModel.sideEffect.first())
        assertEquals("독서", habits.createdDrafts.single().title)
        assertFalse(viewModel.state.value.isSaving)
    }

    @Test
    fun submitAsGuestWithAHabitAsksToSignIn() = runTest {
        habits.creation = HabitCreation.NeedsSignIn
        viewModel.onIntent(HabitCreateIntent.EditTitle("독서"))
        viewModel.onIntent(HabitCreateIntent.ChooseDailyLimit(3))
        viewModel.onIntent(HabitCreateIntent.Submit)
        assertEquals(HabitCreateSideEffect.ShowSignInRequired, viewModel.sideEffect.first())
        assertEquals(0, habits.createdDrafts.size)
    }

    @Test
    fun startDateIsToday() {
        assertEquals(java.time.LocalDate.of(2026, 12, 1), viewModel.state.value.startDate)
    }

    @Test
    fun aGuestTurningOnFillTogetherIsAskedToSignInAndItStaysOff() = runTest {
        viewModel.onIntent(HabitCreateIntent.TurnFillTogether(true))
        assertEquals(HabitCreateSideEffect.ShowSignInRequired, viewModel.sideEffect.first())
        assertFalse(viewModel.state.value.fillTogether)
    }

    @Test
    fun aSharedJarIsCreatedOnTheServerAndOpensWithTheInviteSheet() = runTest {
        account.account.value = Account.SignedIn("me", "Doyoung")
        viewModel.onIntent(HabitCreateIntent.TurnFillTogether(true))
        viewModel.onIntent(HabitCreateIntent.ChooseBeadStyle(BeadStyle.WHITE))
        viewModel.onIntent(HabitCreateIntent.EditTitle("Run together"))
        viewModel.onIntent(HabitCreateIntent.ChooseDailyLimit(3))
        viewModel.onIntent(HabitCreateIntent.Submit)

        assertEquals(HabitCreateSideEffect.NavigateToDetail("jar-1", openInvite = true), viewModel.sideEffect.first())
        assertEquals(BeadColor.WHITE, shared.createdDrafts.single().second)
        assertTrue("개인 병 저장소로는 만들지 않는다", habits.createdDrafts.isEmpty())
    }

    @Test
    fun aFailedSharedCreateTellsTheUser() = runTest {
        account.account.value = Account.SignedIn("me", "Doyoung")
        shared.createFails = true
        viewModel.onIntent(HabitCreateIntent.TurnFillTogether(true))
        viewModel.onIntent(HabitCreateIntent.EditTitle("Run together"))
        viewModel.onIntent(HabitCreateIntent.ChooseDailyLimit(3))
        viewModel.onIntent(HabitCreateIntent.Submit)
        assertEquals(HabitCreateSideEffect.ShowCreateFailed, viewModel.sideEffect.first())
        assertFalse(viewModel.state.value.isSaving)
    }
}
