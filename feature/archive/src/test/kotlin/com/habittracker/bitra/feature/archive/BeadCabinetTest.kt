package com.habittracker.bitra.feature.archive

import com.habittracker.bitra.core.model.EventBead
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.MonthDay

class BeadCabinetTest {
    private val christmas = LocalDate.of(2027, 12, 25)
    private val halloween = LocalDate.of(2027, 10, 31)

    private fun state(today: LocalDate, vararg earned: LocalDate) =
        ArchiveReducer.withEarnedBeads(ArchiveState(isLoading = false), earned.toSet(), today, birthday = null)

    private fun ArchiveState.then(vararg intents: ArchiveIntent) =
        intents.fold(this) { state, intent -> ArchiveReducer.reduce(state, intent) }

    @Test
    fun everyBeadOfTheYearHasASlot() {
        (2027..2040).forEach { year ->
            val cabinet = BeadCabinet(year = year, today = christmas)
            assertEquals("$year", BeadCabinetArt.Page.cells - 2, cabinet.slots.size)
            // 생일 구슬까지 앉아도 칸이 남는다
            assertEquals("$year", BeadCabinetArt.Page.cells - 1, cabinet.copy(birthday = MonthDay.of(8, 20)).slots.size)
        }
    }

    @Test
    fun everyCellIsInsideTheCabinet() {
        listOf(BeadCabinetArt.Page, BeadCabinetArt.Shelf).forEach { art ->
            val last = art.cell(art.cells - 1)
            assertEquals(art.body.right - last.right, art.cell(0).left - art.body.left, 0.1f)
            assertTrue(last.bottom < art.body.bottom)
        }
    }

    @Test
    fun onlyEarnedDaysAreLit() {
        val cabinet = checkNotNull(state(christmas, halloween).cabinet)
        assertEquals(listOf(EventBead.PUMPKIN), cabinet.slots.filter { it.isEarned }.map { it.day.bead })
        assertEquals(1, cabinet.earnedCount)
    }

    @Test
    fun beforeTheFirstYearTheNextBeadIsNewYear() {
        val cabinet = checkNotNull(state(LocalDate.of(2026, 12, 29)).cabinet)
        assertEquals(2027, cabinet.year)
        assertEquals(EventBead.NEW_YEAR_SUN, cabinet.shown.day.bead)
        assertFalse(cabinet.hasLaterYear)
    }

    @Test
    fun choosingASlotShowsItAndChoosingAgainForgetsIt() {
        val chosen = state(LocalDate.of(2027, 12, 1)).then(ArchiveIntent.ChooseBead(EventBead.PUMPKIN))
        assertEquals(EventBead.PUMPKIN, chosen.cabinet?.shown?.day?.bead)
        assertNull(chosen.then(ArchiveIntent.ChooseBead(EventBead.PUMPKIN)).cabinet?.chosen)
    }

    @Test
    fun closingReturnsToThisYear() {
        val today = LocalDate.of(2028, 2, 1)
        val open = state(today).then(ArchiveIntent.OpenBeadCabinet, ArchiveIntent.ShowBeadYear(2027))
        assertTrue(open.cabinet?.isOpen == true)
        assertEquals(2027, open.cabinet?.year)
        val closed = open.then(ArchiveIntent.CloseBeadCabinet)
        assertFalse(closed.cabinet?.isOpen == true)
        assertEquals(2028, closed.cabinet?.year)
    }

    @Test
    fun earningABeadKeepsTheOpenCabinetOpen() {
        val open = state(christmas).then(ArchiveIntent.OpenBeadCabinet)
        val earned = ArchiveReducer.withEarnedBeads(open, setOf(christmas), christmas, birthday = null)
        assertTrue(earned.cabinet?.isOpen == true)
        assertEquals(1, earned.cabinet?.earnedCount)
    }

    @Test
    fun theBirthdayIsAskedAndCanBeDismissed() {
        val asking = state(christmas).then(ArchiveIntent.AskBirthday)
        assertTrue(asking.cabinet?.isAskingBirthday == true)
        assertFalse(asking.then(ArchiveIntent.DismissBirthday).cabinet?.isAskingBirthday == true)
    }

    @Test
    fun aSavedBirthdayTakesItsPlaceByDateAndIsChosen() {
        val saved = state(christmas).then(ArchiveIntent.AskBirthday, ArchiveIntent.SaveBirthday(MonthDay.of(8, 20)))
        val cabinet = checkNotNull(saved.cabinet)
        assertFalse(cabinet.isAskingBirthday)
        assertEquals(LocalDate.of(2027, 8, 20), cabinet.shown.day.date)
        assertEquals(cabinet.slots.map { it.day.date }.sorted(), cabinet.slots.map { it.day.date })
        val deleted = saved.then(ArchiveIntent.SaveBirthday(null)).cabinet
        assertNull(deleted?.chosen)
        assertEquals(BeadCabinetArt.Page.cells - 2, deleted?.slots?.size)
    }
}
