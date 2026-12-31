package com.habittracker.bitra.core.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.MonthDay
import java.time.Year
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/** 기념일에 담으면 받는 구슬 (2026-12-29). 그날의 물건이나 얼굴 하나를 크게 새긴 모양이다. 2027년에 오는 차례대로 적는다. */
enum class EventBead {
    NEW_YEAR_SUN,
    SNOWMAN,
    LUCKY_POUCH,
    LOVE_LETTER,
    FULL_MOON,
    POLAR_BEAR,
    TAEGEUK,
    RIBBON,
    SMILE,
    ASTRONAUT,
    EARTH,
    PENGUIN,
    HARD_HAT,
    PINWHEEL,
    CARNATION,
    ROSE,
    DONUT,
    SPROUT,
    ALIEN,
    CHECKERBOARD,
    CAT,
    HIBISCUS,
    PUPPY,
    PERSIMMON,
    OLIVE,
    HANGEUL,
    PUMPKIN,
    CHOCO_STICKS,
    SANTA,
    ORNAMENT,
}

/**
 * 기념일을 기다리지 않고 구슬 받는 모습을 보려고 오늘을 [bead] 를 받는 날로 삼는다 (debug 빌드 전용, 출시 전 제거).
 * 진짜 기념일이면 그날의 구슬이 먼저다. 저장하지 않으므로 날이 바뀌거나 끄면 받은 구슬은 고른 색으로 돌아간다.
 */
class TrialEventDay(val bead: EventBead, val today: () -> LocalDate)

/** 기념일 하루와 그날 받는 구슬. */
data class EventDay(val date: LocalDate, val bead: EventBead)

/**
 * 어느 구슬이 기념일 구슬인지는 저장하지 않고 담은 날에서 정한다. 그래서 DB 와 서버 기록을 바꾸지 않고,
 * 되돌렸다가 그날 다시 담으면 그 구슬이 새로 받는다.
 */
object EventBeads {

    /** 이날보다 앞서 담은 구슬은 바꾸지 않는다. 이미 쌓아 둔 병의 모습이 업데이트로 달라지지 않게 한다. */
    val FIRST_DAY: LocalDate = LocalDate.of(2027, 1, 1)

    /** debug 빌드에서만 채운다 ([TrialEventDay]). */
    @Volatile
    var trial: TrialEventDay? = null

    /** 기념일 구슬이 나올 수 있는 첫날. 시험하는 날이 [FIRST_DAY] 보다 앞이면 그날부터다. */
    val firstDay: LocalDate get() = trial?.let { minOf(FIRST_DAY, it.today()) } ?: FIRST_DAY

    /**
     * [date] 에 받는 구슬. 기념일이 아니면 null. 해마다 움직이는 날(음력·첫째 금요일)이 늘 같은 날과 겹치는 해에는
     * 움직이는 쪽을 하루 앞당긴다. 그래야 어느 해에도 못 모으는 구슬이 없다.
     */
    fun on(date: LocalDate): EventBead? = yearlyOn(date) ?: trial?.takeIf { it.today() == date }?.bead

    private fun yearlyOn(date: LocalDate): EventBead? {
        if (date < FIRST_DAY) return null
        val tomorrow = date.plusDays(1)
        return FIXED_DAYS[MonthDay.from(date)]
            ?: movingOn(date)
            ?: movingOn(tomorrow).takeIf { MonthDay.from(tomorrow) in FIXED_DAYS }
    }

    private fun movingOn(date: LocalDate): EventBead? = when (date) {
        in SEOLLAL_DAYS -> EventBead.LUCKY_POUCH
        in FULL_MOON_DAYS -> EventBead.FULL_MOON
        in CHUSEOK_DAYS -> EventBead.PERSIMMON
        firstFridayOfJune(date.year) -> EventBead.DONUT
        else -> null
    }

    /** [year] 에 받을 수 있는 구슬과 받는 날, 날짜순으로. 장식장의 칸이 이 차례다. 첫해보다 앞이면 첫해의 것이다. */
    fun calendar(year: Int): List<EventDay> {
        val shown = maxOf(year, FIRST_DAY.year)
        val days = (1..Year.of(shown).length())
            .map { LocalDate.ofYearDay(shown, it) }
            .mapNotNull { date -> yearlyOn(date)?.let { EventDay(date, it) } }
        val tried = trial?.let { EventDay(it.today(), it.bead) }?.takeIf { yearlyOn(it.date) == null } ?: return days
        // 시험하는 구슬은 제 칸에서 오늘 받은 것으로 보인다
        return days.map { if (it.bead == tried.bead) tried else it }
    }

    /** [drops] 로 받은 기념일 구슬의 날들. 구슬을 받는 날은 하루 한 가지라 날만 알면 모양도 정해진다. */
    fun earnedDays(drops: List<BeadDrop>, zone: ZoneId): Set<LocalDate> = drops
        .map { it.droppedAt.atZone(zone).toLocalDate() }
        .filterTo(mutableSetOf()) { on(it) != null }

    /**
     * 병에 담긴 차례([BeadDrop.JAR_ORDER])로 놓인 [drops] 에서 기념일 구슬의 자리와 모양.
     * 하루 한 알이다: 그날 그 사람이 담은 첫 구슬만 받고 나머지는 고른 색 그대로다.
     */
    fun among(drops: List<BeadDrop>, zone: ZoneId): Map<Int, EventBead> {
        val firstMoment = firstDay.atStartOfDay(zone).toInstant()
        val given = mutableSetOf<Pair<String?, LocalDate>>()
        return buildMap {
            drops.forEachIndexed { index, drop ->
                if (drop.droppedAt >= firstMoment) {
                    val day = drop.droppedAt.atZone(zone).toLocalDate()
                    val bead = on(day)
                    if (bead != null && given.add(drop.ownerUid to day)) put(index, bead)
                }
            }
        }
    }

    /** 습관 전체에서 센 자리([among])를, [first] 번째부터 [count] 알이 든 병 하나 안의 자리로 옮긴다. */
    fun inJar(all: Map<Int, EventBead>, first: Int, count: Int): Map<Int, EventBead> =
        all.filterKeys { it in first until first + count }.mapKeys { (index, _) -> index - first }

    /**
     * 습관마다 기념일 구슬의 자리를 뒤에서부터 센 값 (맨 나중에 담은 구슬이 0). 병 안의 자리는 구슬 총수를 아는 쪽이
     * [placesInJar] 로 구한다. [drops] 에 [FIRST_DAY] 뒤의 구슬만 있어도 되도록 앞에서 세지 않는다.
     */
    fun fromLast(drops: List<BeadDrop>, zone: ZoneId): Map<String, Map<Int, EventBead>> =
        drops.groupBy { it.habitId }
            .mapValues { (_, own) -> among(own, zone).mapKeys { (index, _) -> own.lastIndex - index } }
            .filterValues { it.isNotEmpty() }

    /** 뒤에서부터 센 자리([fromLast])를 [beadsInJar] 알이 든 지금 병 안의 자리로 바꾼다. */
    fun placesInJar(fromLast: Map<Int, EventBead>, beadsInJar: Int): Map<Int, EventBead> =
        fromLast.filterKeys { it < beadsInJar }.mapKeys { (fromEnd, _) -> beadsInJar - 1 - fromEnd }

    private val FIXED_DAYS: Map<MonthDay, EventBead> = mapOf(
        MonthDay.of(1, 1) to EventBead.NEW_YEAR_SUN,
        MonthDay.of(1, 18) to EventBead.SNOWMAN,
        MonthDay.of(2, 14) to EventBead.LOVE_LETTER,
        MonthDay.of(2, 27) to EventBead.POLAR_BEAR,
        MonthDay.of(3, 1) to EventBead.TAEGEUK,
        MonthDay.of(3, 14) to EventBead.RIBBON,
        MonthDay.of(3, 20) to EventBead.SMILE,
        MonthDay.of(4, 12) to EventBead.ASTRONAUT,
        MonthDay.of(4, 22) to EventBead.EARTH,
        MonthDay.of(4, 25) to EventBead.PENGUIN,
        MonthDay.of(5, 1) to EventBead.HARD_HAT,
        MonthDay.of(5, 5) to EventBead.PINWHEEL,
        MonthDay.of(5, 8) to EventBead.CARNATION,
        MonthDay.of(5, 14) to EventBead.ROSE,
        MonthDay.of(6, 5) to EventBead.SPROUT,
        MonthDay.of(7, 2) to EventBead.ALIEN,
        MonthDay.of(7, 20) to EventBead.CHECKERBOARD,
        MonthDay.of(8, 8) to EventBead.CAT,
        MonthDay.of(8, 15) to EventBead.HIBISCUS,
        MonthDay.of(8, 26) to EventBead.PUPPY,
        MonthDay.of(9, 21) to EventBead.OLIVE,
        MonthDay.of(10, 9) to EventBead.HANGEUL,
        MonthDay.of(10, 31) to EventBead.PUMPKIN,
        MonthDay.of(11, 11) to EventBead.CHOCO_STICKS,
        MonthDay.of(12, 24) to EventBead.SANTA,
        MonthDay.of(12, 25) to EventBead.ORNAMENT,
    )

    /** 설날·정월대보름·추석은 음력이라 해마다 날이 다르다. 2040년까지 적어 두었다. */
    private val SEOLLAL_DAYS: Set<LocalDate> = days(
        "2027-02-07", "2028-01-27", "2029-02-13", "2030-02-03", "2031-01-23", "2032-02-11",
        "2033-01-31", "2034-02-19", "2035-02-08", "2036-01-28", "2037-02-15", "2038-02-04",
        "2039-01-24", "2040-02-12",
    )

    private val FULL_MOON_DAYS: Set<LocalDate> = days(
        "2027-02-21", "2028-02-10", "2029-02-27", "2030-02-17", "2031-02-06", "2032-02-25",
        "2033-02-14", "2034-03-05", "2035-02-22", "2036-02-11", "2037-03-01", "2038-02-18",
        "2039-02-07", "2040-02-26",
    )

    private val CHUSEOK_DAYS: Set<LocalDate> = days(
        "2027-09-15", "2028-10-03", "2029-09-22", "2030-09-12", "2031-10-01", "2032-09-19",
        "2033-09-08", "2034-09-27", "2035-09-16", "2036-10-04", "2037-09-24", "2038-09-13",
        "2039-10-02", "2040-09-21",
    )

    private fun days(vararg dates: String): Set<LocalDate> = dates.map(LocalDate::parse).toSet()
}

/** 도넛의 날. */
private fun firstFridayOfJune(year: Int): LocalDate =
    LocalDate.of(year, Month.JUNE, 1).with(TemporalAdjusters.firstInMonth(DayOfWeek.FRIDAY))
