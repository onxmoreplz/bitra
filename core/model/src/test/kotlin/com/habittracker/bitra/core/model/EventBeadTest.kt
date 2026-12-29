package com.habittracker.bitra.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class EventBeadTest {
    private val seoul = ZoneId.of("Asia/Seoul")

    private fun drop(id: String, at: String, owner: String? = null) = BeadDrop(
        id = id,
        habitId = "h",
        droppedAt = LocalDate.parse(at.take(DATE)).atTime(at.drop(DATE + 1).toInt(), 0).atZone(seoul).toInstant(),
        ownerUid = owner,
    )

    @Test
    fun eachBeadHasADayInTheFirstYear() {
        val days = generateSequence(EventBeads.FIRST_DAY) { it.plusDays(1) }.takeWhile { it.year == 2027 }
        assertEquals(EventBead.entries.sorted(), days.mapNotNull(EventBeads::on).toList().sorted())
    }

    @Test
    fun lunarDaysMoveEveryYear() {
        assertEquals(EventBead.PERSIMMON, EventBeads.on(LocalDate.parse("2027-09-15")))
        assertNull(EventBeads.on(LocalDate.parse("2028-09-15")))
        assertEquals(EventBead.FULL_MOON, EventBeads.on(LocalDate.parse("2027-02-21")))
        assertTrue((2027..2040).all { year -> (1..365).count { isLunar(LocalDate.ofYearDay(year, it)) } == 2 })
    }

    private fun isLunar(day: LocalDate) = EventBeads.on(day) in setOf(EventBead.PERSIMMON, EventBead.FULL_MOON)

    @Test
    fun onlyTheFirstBeadOfTheDayChanges() {
        val drops = listOf(
            drop("a", "2027-12-24 23"),
            drop("b", "2027-12-25 0"),
            drop("c", "2027-12-25 9"),
            drop("d", "2027-12-26 9"),
        )
        assertEquals(mapOf(1 to EventBead.ORNAMENT), EventBeads.among(drops, seoul))
    }

    @Test
    fun inASharedJarEachPersonReceivesOne() {
        val drops = listOf(
            drop("a", "2027-10-31 8", "me"),
            drop("b", "2027-10-31 9", "mina"),
            drop("c", "2027-10-31 10", "me"),
        )
        assertEquals(setOf(0, 1), EventBeads.among(drops, seoul).keys)
    }

    @Test
    fun beadsDroppedBeforeTheFirstDayStayAsTheyWere() {
        assertTrue(EventBeads.among(listOf(drop("a", "2026-12-25 9")), seoul).isEmpty())
    }

    @Test
    fun placesAreCountedInsideTheJar() {
        val all = mapOf(3 to EventBead.CAT, 15 to EventBead.PUPPY, 30 to EventBead.OLIVE)
        assertEquals(mapOf(1 to EventBead.PUPPY), EventBeads.inJar(all, first = 14, count = 14))
    }

    @Test
    fun placesFromTheEndFitTheCurrentJar() {
        val drops = listOf(drop("a", "2027-08-08 9"), drop("b", "2027-08-26 9"), drop("c", "2027-08-27 9"))
        val fromLast = EventBeads.fromLast(drops, seoul).getValue("h")
        // 앞 병에 든 고양이는 빠지고, 지금 병의 두 알 가운데 첫 알이 강아지다
        assertEquals(mapOf(0 to EventBead.PUPPY), EventBeads.placesInJar(fromLast, beadsInJar = 2))
    }

    private companion object {
        const val DATE = 10
    }
}
