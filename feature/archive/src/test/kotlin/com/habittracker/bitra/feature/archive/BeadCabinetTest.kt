package com.habittracker.bitra.feature.archive

import com.habittracker.bitra.core.model.EventBead
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BeadCabinetTest {
    private val christmas = LocalDate.of(2027, 12, 25)
    private val halloween = LocalDate.of(2027, 10, 31)

    private fun state(today: LocalDate, vararg earned: LocalDate) =
        ArchiveReducer.withEarnedBeads(ArchiveState(isLoading = false), earned.toSet(), today)

    private fun ArchiveState.then(vararg intents: ArchiveIntent) =
        intents.fold(this) { state, intent -> ArchiveReducer.reduce(state, intent) }

    @Test
    fun everyBeadOfTheYearHasASlot() {
        (2027..2040).forEach { year ->
            val cabinet = BeadCabinet(year = year, today = christmas)
            assertEquals("$year", BeadCabinetArt.BIRTHDAY, cabinet.slots.size)
        }
    }

    @Test
    fun everyCellIsInsideTheCabinet() {
        listOf(BeadCabinetArt.Page, BeadCabinetArt.Shelf).forEach { art ->
            // 생일 구슬 뒤의 빈칸이 마지막 칸이다
            val last = art.cell(BeadCabinetArt.BIRTHDAY + 1)
            assertEquals(art.body.right - last.right, art.cell(0).left - art.body.left, 0.1f)
            assertEquals(art.body.bottom - last.bottom, art.cell(0).top - art.body.top, 0.1f)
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
        val chosen = state(LocalDate.of(2027, 12, 1)).then(ArchiveIntent.ChooseBead(halloween))
        assertEquals(EventBead.PUMPKIN, chosen.cabinet?.shown?.day?.bead)
        assertNull(chosen.then(ArchiveIntent.ChooseBead(halloween)).cabinet?.chosen)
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
        val earned = ArchiveReducer.withEarnedBeads(open, setOf(christmas), christmas)
        assertTrue(earned.cabinet?.isOpen == true)
        assertEquals(1, earned.cabinet?.earnedCount)
    }
}
