package com.habittracker.bitra.core.model

import java.time.LocalDate
import java.time.MonthDay
import java.time.Year
import java.time.ZoneId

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

    /** 생일 구슬 (2026-12-31). 생일을 알려 준 사람에게만 있다 ([EventBeads.birthday]). */
    BIRTHDAY,
    ;

    companion object {
        /** 누구나 해마다 받을 수 있는 구슬. */
        val yearly: List<EventBead> get() = entries - BIRTHDAY
    }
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

    /** 사용자가 알려 준 생일. 이 기기에만 저장하고(앱이 켜질 때 채운다) 없으면 생일 구슬도 없다. */
    @Volatile
    var birthday: MonthDay? = null

    /** 기념일 구슬이 나올 수 있는 첫날. 시험하는 날이 [FIRST_DAY] 보다 앞이면 그날부터다. */
    val firstDay: LocalDate get() = trial?.let { minOf(FIRST_DAY, it.today()) } ?: FIRST_DAY

    /**
     * [date] 에 받는 구슬. 기념일이 아니면 null. 생일이 다른 기념일과 겹치면 케이크를 받는다.
     */
    fun on(date: LocalDate): EventBead? =
        birthdayOn(date) ?: yearlyOn(date) ?: trial?.takeIf { it.today() == date }?.bead

    private fun birthdayOn(date: LocalDate): EventBead? =
        EventBead.BIRTHDAY.takeIf { date >= FIRST_DAY && birthday?.atYear(date.year) == date }

    private fun yearlyOn(date: LocalDate): EventBead? = if (date < FIRST_DAY) null else YearlyEventDays.on(date)

    /**
     * [year] 에 받을 수 있는 구슬과 받는 날, 날짜순으로. 장식장의 칸이 이 차례다. 첫해보다 앞이면 첫해의 것이다.
     * 생일이 다른 기념일과 겹치면 두 칸이 나란하고, 그날 담으면 둘 다 받은 것이 된다.
     */
    fun calendar(year: Int, birthday: MonthDay? = this.birthday): List<EventDay> {
        val days = yearlyCalendar(year)
        val mine = birthday?.let { EventDay(it.atYear(maxOf(year, FIRST_DAY.year)), EventBead.BIRTHDAY) }
        return if (mine == null) days else (days + mine).sortedBy { it.date }
    }

    private fun yearlyCalendar(year: Int): List<EventDay> {
        val shown = maxOf(year, FIRST_DAY.year)
        val days = (1..Year.of(shown).length())
            .map { LocalDate.ofYearDay(shown, it) }
            .mapNotNull { date -> yearlyOn(date)?.let { EventDay(date, it) } }
        val tried = trial?.let { EventDay(it.today(), it.bead) }?.takeIf { yearlyOn(it.date) == null } ?: return days
        // 시험하는 구슬은 제 칸에서 오늘 받은 것으로 보인다
        return days.map { if (it.bead == tried.bead) tried else it }
    }

    /** 받은 날([earnedDays])에서 최근 것부터 서로 다른 구슬 [count] 가지. */
    fun latest(earnedDays: Set<LocalDate>, count: Int): List<EventBead> =
        earnedDays.sortedDescending().mapNotNull(::on).distinct().take(count)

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
}
