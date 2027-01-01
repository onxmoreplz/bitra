package com.habittracker.bitra.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.MonthDay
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
    fun everyBeadCanBeCollectedOnceEveryYear() {
        (2027..2040).forEach { year ->
            val days = (1..LocalDate.of(year, 12, 31).dayOfYear).map { LocalDate.ofYearDay(year, it) }
            val beads = days.mapNotNull(EventBeads::on)
            assertEquals("$year", EventBead.yearly.sorted(), beads.sorted())
        }
    }

    @Test
    fun beadsAreListedInTheOrderTheyComeIn2027() {
        val beads = (1..365).mapNotNull { EventBeads.on(LocalDate.ofYearDay(2027, it)) }
        assertEquals(EventBead.yearly, beads)
    }

    @Test
    fun movingDaysFollowTheYear() {
        assertEquals(EventBead.PERSIMMON, EventBeads.on(LocalDate.parse("2027-09-15")))
        assertNull(EventBeads.on(LocalDate.parse("2028-09-15")))
        assertEquals(EventBead.LUCKY_POUCH, EventBeads.on(LocalDate.parse("2027-02-07")))
        // 6월 첫째 금요일이 환경의 날(5일)인 해에는 도넛을 하루 먼저 준다
        assertEquals(EventBead.DONUT, EventBeads.on(LocalDate.parse("2037-06-04")))
        assertEquals(EventBead.SPROUT, EventBeads.on(LocalDate.parse("2037-06-05")))
    }

    @Test
    fun aTrialDayGivesItsBeadOnlyToday() {
        val today = LocalDate.parse("2026-12-31")
        EventBeads.trial = TrialEventDay(EventBead.CAT) { today }
        try {
            assertEquals(EventBead.CAT, EventBeads.on(today))
            assertNull(EventBeads.on(today.minusDays(1)))
            assertEquals(EventBead.NEW_YEAR_SUN, EventBeads.on(today.plusDays(1)))
            assertEquals(mapOf(0 to EventBead.CAT), EventBeads.among(listOf(drop("a", "2026-12-31 9")), seoul))
            // 장식장의 칸 수와 차례는 그대로이고 고양이 칸만 오늘 받은 것이 된다
            val calendar = EventBeads.calendar(2027)
            assertEquals(EventBead.yearly, calendar.map { it.bead })
            assertEquals(today, calendar.single { it.bead == EventBead.CAT }.date)
        } finally {
            EventBeads.trial = null
        }
    }

    @Test
    fun onlyTheFirstBeadOfTheDayChanges() {
        val drops = listOf(
            drop("a", "2027-12-23 23"),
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
    fun aYearHasThirtyDaysAndEveryBeadOnce() {
        val calendar = EventBeads.calendar(2027)
        assertEquals(30, calendar.size)
        assertEquals(EventBead.yearly, calendar.map { it.bead })
        assertEquals(LocalDate.parse("2027-01-01"), calendar.first().date)
    }

    @Test
    fun theBirthdayBeadSitsAmongTheOthersInOrder() {
        val calendar = EventBeads.calendar(2027, MonthDay.of(8, 20))
        assertEquals(31, calendar.size)
        val at = calendar.indexOfFirst { it.bead == EventBead.BIRTHDAY }
        assertEquals(listOf(EventBead.HIBISCUS, EventBead.PUPPY), listOf(calendar[at - 1].bead, calendar[at + 1].bead))
        assertEquals(LocalDate.parse("2027-08-20"), calendar[at].date)
    }

    @Test
    fun theBirthdayGivesItsCakeEvenOnAnotherEventDay() {
        EventBeads.birthday = MonthDay.of(12, 25)
        try {
            assertEquals(EventBead.BIRTHDAY, EventBeads.on(LocalDate.parse("2027-12-25")))
            assertNull(EventBeads.on(LocalDate.parse("2026-12-25")))
            val both = EventBeads.calendar(2027).filter { it.date == LocalDate.parse("2027-12-25") }
            assertEquals(listOf(EventBead.ORNAMENT, EventBead.BIRTHDAY), both.map { it.bead })
            // 윤날에 태어난 사람은 평년에는 2월 28일에 받는다
            EventBeads.birthday = MonthDay.of(2, 29)
            assertEquals(EventBead.BIRTHDAY, EventBeads.on(LocalDate.parse("2027-02-28")))
            assertEquals(EventBead.BIRTHDAY, EventBeads.on(LocalDate.parse("2028-02-29")))
        } finally {
            EventBeads.birthday = null
        }
    }

    @Test
    fun earnedDaysAreTheEventDaysWithADrop() {
        val drops = listOf("2026-12-25 9", "2027-11-11 9", "2027-11-11 10", "2027-11-12 9").map { drop(it, it) }
        assertEquals(setOf(LocalDate.parse("2027-11-11")), EventBeads.earnedDays(drops, seoul))
    }

    @Test
    fun theLatestBeadsComeFirst() {
        val days = setOf("2027-08-08", "2027-08-26", "2028-08-08").mapTo(mutableSetOf(), LocalDate::parse)
        assertEquals(listOf(EventBead.CAT, EventBead.PUPPY), EventBeads.latest(days, count = 5))
        assertEquals(listOf(EventBead.CAT), EventBeads.latest(days, count = 1))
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
