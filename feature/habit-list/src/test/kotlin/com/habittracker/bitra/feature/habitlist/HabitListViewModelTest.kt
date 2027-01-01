package com.habittracker.bitra.feature.habitlist

import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.domain.HabitCreation
import com.habittracker.bitra.core.domain.OliveGrowth
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.DayPart
import com.habittracker.bitra.core.model.DiaryEntry
import com.habittracker.bitra.core.model.DiaryHalf
import com.habittracker.bitra.core.model.DiaryVolume
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.JarMember
import com.habittracker.bitra.core.testing.MainDispatcherRule
import com.habittracker.bitra.core.testing.repository.TestAccountRepository
import com.habittracker.bitra.core.testing.repository.TestAppEntryRepository
import com.habittracker.bitra.core.testing.repository.TestBeadRepository
import com.habittracker.bitra.core.testing.repository.TestDiaryRepository
import com.habittracker.bitra.core.testing.repository.TestHabitLocks
import com.habittracker.bitra.core.testing.repository.TestHabitRepository
import com.habittracker.bitra.core.testing.repository.TestHourglassRepository
import com.habittracker.bitra.core.testing.repository.TestSettingsRepository
import com.habittracker.bitra.core.testing.repository.TestSharedJarRepository
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class HabitListViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val habits = TestHabitRepository()
    private val beads = TestBeadRepository()
    private val sharedJars = TestSharedJarRepository()
    private val account = TestAccountRepository(Account.SignedIn("me"))
    private val locks = TestHabitLocks()
    private val diary = TestDiaryRepository(today = LocalDate.parse("2027-01-01"))
    private val settings = TestSettingsRepository()
    private val hourglass = TestHourglassRepository { Instant.parse("2026-12-01T12:00:00Z") }
    private val activeHours = 7
    private lateinit var viewModel: HabitListViewModel

    // 필드 초기화로 만들면 MainDispatcherRule이 적용되기 전에 init의 viewModelScope(Main)가 실행된다
    @Before
    fun setUp() {
        val clock = Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneOffset.UTC)
        viewModel = HabitListViewModel(
            habits,
            beads,
            sharedJars,
            account,
            HabitListServices(TestAppEntryRepository(activeHours), locks, diary, settings, hourglass),
            TimeSource(clock),
        )
    }

    @Test
    fun stateCarriesTheActiveHours() = runTest {
        assertEquals(activeHours, viewModel.state.value.activeHours)
    }

    @Test
    fun theRoomFollowsTheHourUnlessTurnedOff() = runTest {
        assertEquals(DayPart.NOON, viewModel.state.value.dayPart)
        settings.daylight.value = false
        assertNull(viewModel.state.value.dayPart)
    }

    @Test
    fun tappingTheHourglassOpensTheTimer() = runTest {
        viewModel.onIntent(HabitListIntent.OpenHourglass)
        assertEquals(HabitListSideEffect.NavigateToHourglass, viewModel.sideEffect.first())
    }

    /** 평소에는 모래가 모두 아래에 있고, 흐르기 시작하면 위가 가득 찬다. */
    @Test
    fun theShelfHourglassFollowsTheRunningTimer() = runTest {
        assertEquals(0, viewModel.state.value.sandQuarters)
        hourglass.turnOver(minutes = 25)
        assertEquals(4, viewModel.state.value.sandQuarters)
        hourglass.clear()
        assertEquals(0, viewModel.state.value.sandQuarters)
    }

    @Test
    fun theLastSandStaysOnTheShelfUntilTheEnd() {
        assertEquals(3, HabitListReducer.sandQuarters(0.6f))
        assertEquals(1, HabitListReducer.sandQuarters(0.01f))
        assertEquals(0, HabitListReducer.sandQuarters(0f))
    }

    @Test
    fun theStateCarriesTheSignedInNameOnly() = runTest {
        account.account.value = Account.SignedIn("me", displayName = "Ada")
        assertEquals("Ada", viewModel.state.value.userName)

        account.account.value = Account.SignedIn("me", displayName = "Ada(ada95)")
        assertEquals("Ada", viewModel.state.value.userName)

        account.account.value = Account.SignedIn("me", displayName = " ")
        assertNull(viewModel.state.value.userName)

        account.account.value = Account.Guest
        assertNull(viewModel.state.value.userName)
    }

    @Test
    fun theStateKnowsWhichHabitsAreLocked() = runTest {
        locks.lockedIds.value = setOf("b")
        assertEquals(setOf("b"), viewModel.state.value.lockedIds)
    }

    private fun viewModelWith(entry: TestAppEntryRepository) = HabitListViewModel(
        habits,
        beads,
        sharedJars,
        account,
        HabitListServices(entry, locks, diary, settings, hourglass),
        TimeSource(Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneOffset.UTC)),
    )

    private fun writeLastYear() {
        val written = LocalDate.parse("2026-12-30")
        diary.entries.value = listOf(DiaryEntry(written, "지난해", Instant.parse("2026-12-30T09:00:00Z")))
    }

    @Test
    fun aNewYearPutsLastYearsDiaryInTheCabinetAndSaysSoOnce() = runTest {
        val entry = TestAppEntryRepository()
        val model = viewModelWith(entry)
        assertEquals(DiaryHalf(2027, 1), model.state.value.book)
        assertNull(model.state.value.justShelved)
        assertEquals(0, model.state.value.shelvedDiaries)

        writeLastYear()
        assertEquals(DiaryVolume(DiaryHalf(2026, 2), 1), model.state.value.shelvedNotice)
        assertEquals(1, model.state.value.shelvedDiaries)

        model.onIntent(HabitListIntent.DismissShelvedDiary)
        assertNull(model.state.value.justShelved)
        assertEquals(1, model.state.value.shelvedDiaries)
        assertNull(viewModelWith(entry).state.value.justShelved)
    }

    @Test
    fun theNewYearNoticeOpensTheCabinet() = runTest {
        writeLastYear()
        val entry = TestAppEntryRepository()
        val model = viewModelWith(entry)
        model.onIntent(HabitListIntent.OpenShelvedDiary)
        assertEquals(HabitListSideEffect.NavigateToArchive, model.sideEffect.first())
        assertEquals(DiaryHalf(2027, 1), entry.seenBook)
    }

    @Test
    fun noGrowthNoticeOnTheFirstEverOpen() = runTest {
        val entry = TestAppEntryRepository(hours = 300, seenStage = null)
        val state = viewModelWith(entry).state.value
        assertEquals(null, state.oliveGrewTo)
        assertEquals(OliveGrowth.stage(300), entry.seenStage)
    }

    @Test
    fun growthNoticeNamesTheNewStageWhenTheTreeGrew() = runTest {
        val entry = TestAppEntryRepository(hours = 100, seenStage = 1)
        val state = viewModelWith(entry).state.value
        assertEquals(OliveGrowth.stage(100), state.oliveGrewTo)
        assertEquals(OliveGrowth.stage(100), entry.seenStage)
    }

    @Test
    fun noGrowthNoticeWhenTheStageIsTheSame() = runTest {
        val stage = OliveGrowth.stage(100)
        val model = viewModelWith(TestAppEntryRepository(hours = 100, seenStage = stage))
        assertEquals(null, model.state.value.oliveGrewTo)
    }

    @Test
    fun openingTheOliveStatusShowsItAndClearsTheNotice() = runTest {
        val model = viewModelWith(TestAppEntryRepository(hours = 100, seenStage = 0))
        model.onIntent(HabitListIntent.OpenOliveStatus)
        assertEquals(true, model.state.value.oliveStatusOpen)
        assertEquals(null, model.state.value.oliveGrewTo)

        model.onIntent(HabitListIntent.DismissOliveStatus)
        assertEquals(false, model.state.value.oliveStatusOpen)
    }

    @Test
    fun theGrowthNoticeCanBeDismissedByItself() = runTest {
        val model = viewModelWith(TestAppEntryRepository(hours = 100, seenStage = 0))
        model.onIntent(HabitListIntent.DismissOliveGrowthNotice)
        assertEquals(null, model.state.value.oliveGrewTo)
    }

    @Test
    fun openHabitNavigatesToItsDetail() = runTest {
        viewModel.onIntent(HabitListIntent.OpenHabit("h1"))
        assertEquals(HabitListSideEffect.NavigateToDetail("h1"), viewModel.sideEffect.first())
    }

    @Test
    fun createHabitNavigatesWhenAllowed() = runTest {
        viewModel.onIntent(HabitListIntent.CreateHabit)
        assertEquals(HabitListSideEffect.NavigateToCreate, viewModel.sideEffect.first())
    }

    @Test
    fun createHabitAsksGuestToSignIn() = runTest {
        habits.creation = HabitCreation.NeedsSignIn
        viewModel.onIntent(HabitListIntent.CreateHabit)
        assertEquals(HabitListSideEffect.ShowSignInRequired, viewModel.sideEffect.first())
    }

    @Test
    fun guestsOverLimitAreShownOnceAndDismissed() = runTest {
        habits.guestsOverLimitCount.value = 1
        assertEquals(1, viewModel.state.value.guestsOverLimit)

        viewModel.onIntent(HabitListIntent.DismissGuestOverLimit)

        assertEquals(0, viewModel.state.value.guestsOverLimit)
    }

    @Test
    fun openSettingsNavigatesToSettings() = runTest {
        viewModel.onIntent(HabitListIntent.OpenSettings)
        assertEquals(HabitListSideEffect.NavigateToSettings, viewModel.sideEffect.first())
    }

    @Test
    fun openDiaryNavigatesToDiary() = runTest {
        viewModel.onIntent(HabitListIntent.OpenDiary)
        assertEquals(HabitListSideEffect.NavigateToDiary, viewModel.sideEffect.first())
    }

    @Test
    fun openArchiveNavigatesToTheCabinet() = runTest {
        viewModel.onIntent(HabitListIntent.OpenArchive)
        assertEquals(HabitListSideEffect.NavigateToArchive, viewModel.sideEffect.first())
    }

    @Test
    fun theEventBeadOpensTheBeadCabinet() = runTest {
        viewModel.onIntent(HabitListIntent.OpenBeadCabinet)
        assertEquals(HabitListSideEffect.NavigateToBeadCabinet, viewModel.sideEffect.first())
    }

    @Test
    fun sharedJarShowsBothColorsInProportion() = runTest {
        val t0 = Instant.parse("2026-12-01T00:00:00Z")
        val shared = Habit(
            id = "jar", title = "Walk", subtitle = null, startDate = LocalDate.of(2026, 12, 1),
            beadStyle = BeadStyle.WOOD, createdAt = t0, updatedAt = t0, sharedJarId = "jar",
        )
        val personal = shared.copy(id = "solo", sharedJarId = null)
        habits.habits.value = listOf(shared, personal)
        sharedJars.members.value = listOf(
            JarMember("jar", "me", "Me", BeadColor.WOOD, t0),
            JarMember("jar", "mina", "Mina", BeadColor.WHITE, t0),
        )
        beads.drops.value = listOf("me", "mina", "mina", "mina").mapIndexed { i, owner ->
            BeadDrop("b$i", "jar", t0.plusSeconds(i.toLong()), ownerUid = owner)
        } + BeadDrop("s", "solo", t0)

        val cards = viewModel.state.filter { s -> s.habits.any { it.woodShare != null } }.first().habits
        assertEquals(0.25f, cards.first { it.id == "jar" }.woodShare!!, 1e-6f)
        assertNull("개인 병은 습관의 구슬 색으로 그린다", cards.first { it.id == "solo" }.woodShare)
        // 몫은 나부터, 상대 이름과 함께 (시안 31)
        val card = cards.first { it.id == "jar" }.shared!!
        assertEquals(listOf(MemberBeads(BeadColor.WOOD, 1, "Me"), MemberBeads(BeadColor.WHITE, 3, "Mina")), card.counts)
        assertEquals("Mina", card.partnerName)
    }
}
