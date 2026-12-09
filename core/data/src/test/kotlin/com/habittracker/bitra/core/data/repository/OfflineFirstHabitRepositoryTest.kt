package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.data.testdouble.FakeHabitDao
import com.habittracker.bitra.core.data.testdouble.FakeSyncOutbox
import com.habittracker.bitra.core.data.testdouble.SequentialIds
import com.habittracker.bitra.core.data.testdouble.TestAccountRepository
import com.habittracker.bitra.core.data.testdouble.TestEntitlementRepository
import com.habittracker.bitra.core.data.testdouble.timeSourceAt
import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.domain.HabitCreation
import com.habittracker.bitra.core.domain.HabitLimitPolicy
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.JarSize
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class OfflineFirstHabitRepositoryTest {

    private val dao = FakeHabitDao()
    private val account = TestAccountRepository()
    private val repository = OfflineFirstHabitRepository(
        habitDao = dao,
        creationRules = HabitCreationRules(
            habitDao = dao,
            accountRepository = account,
            entitlementRepository = TestEntitlementRepository(),
            limitPolicy = HabitLimitPolicy(),
        ),
        timeSource = timeSourceAt("2026-12-01T00:00:00Z"),
        idGenerator = SequentialIds("habit"),
        outbox = FakeSyncOutbox(),
    )

    private val draft = HabitDraft(
        title = "  아침 스트레칭 ",
        subtitle = "   ",
        startDate = LocalDate.of(2026, 12, 1),
        beadStyle = BeadStyle.ALTERNATING,
    )

    @Test
    fun guestCreatesFirstHabitWithTrimmedFields() = runBlocking {
        val result = repository.createHabit(draft)
        assertTrue(result is CreateHabitResult.Created)
        val saved = repository.observeHabits().first().single()
        assertEquals("habit0", saved.id)
        assertEquals("아침 스트레칭", saved.title)
        assertEquals(null, saved.subtitle)
    }

    @Test
    fun guestSecondHabitIsBlockedAndNotSaved() = runBlocking {
        repository.createHabit(draft)
        val result = repository.createHabit(draft.copy(title = "독서"))
        assertEquals(CreateHabitResult.Blocked(HabitCreation.NeedsSignIn), result)
        assertEquals(1, repository.observeHabits().first().size)
    }

    @Test
    fun signedInFreeMemberCanCreateOnlyOneOfTheirOwn() = runBlocking {
        account.account.value = Account.SignedIn("uid")
        assertTrue(repository.createHabit(draft) is CreateHabitResult.Created)
        val second = repository.createHabit(draft.copy(title = "독서"))
        assertEquals(CreateHabitResult.Blocked(HabitCreation.NeedsUpgrade), second)
        assertEquals(1, repository.observeHabits().first().size)
    }

    @Test
    fun deletedHabitDisappearsButKeepsASoftDeletedRow() = runBlocking {
        repository.createHabit(draft)
        repository.deleteHabit("habit0")
        assertTrue(repository.observeHabits().first().isEmpty())
        assertEquals(null, repository.observeHabit("habit0").first())
        val row = dao.getAll().single()
        assertTrue("지운 사실이 동기화에서 살아남도록 행은 남긴다", row.deletedAt != null)
    }

    @Test
    fun deletingFreesTheGuestSlot() = runBlocking {
        repository.createHabit(draft)
        repository.deleteHabit("habit0")
        assertTrue(repository.createHabit(draft.copy(title = "독서")) is CreateHabitResult.Created)
    }

    @Test
    fun updateChangesTitleAndLimitButNeverShrinksTheJar() = runBlocking {
        val created = (repository.createHabit(draft.copy(jarSize = JarSize.LARGE)) as CreateHabitResult.Created).habit
        repository.updateHabit(created.id, HabitEdit(" Read ", JarSize.SMALL, 3))
        val updated = repository.observeHabit(created.id).first()!!
        assertEquals("Read", updated.title)
        assertEquals(JarSize.LARGE, updated.jarSize)
        assertEquals(3, updated.dailyLimit)
    }

    @Test
    fun updateGrowsASmallJarAndKeepsTitleWhenBlank() = runBlocking {
        val created = (repository.createHabit(draft.copy(jarSize = JarSize.SMALL)) as CreateHabitResult.Created).habit
        repository.updateHabit(created.id, HabitEdit("  ", JarSize.LARGE, 3))
        val updated = repository.observeHabit(created.id).first()!!
        assertEquals(created.title, updated.title)
        assertEquals(JarSize.LARGE, updated.jarSize)
    }

    @Test
    fun sealingIsSavedSoTheNewJarSurvivesReopening() = runBlocking {
        val created = (repository.createHabit(draft) as CreateHabitResult.Created).habit
        repository.sealJar(created.id, totalBeads = 100)
        assertEquals(100, repository.observeHabit(created.id).first()!!.sealedAtBeads)
    }
}
