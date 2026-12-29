package com.habittracker.bitra.core.model

import java.time.LocalDate
import java.time.MonthDay
import java.time.ZoneId

/** 기념일에 담으면 받는 구슬 (2026-12-29). 그날의 물건이나 얼굴 하나를 크게 새긴 모양이다. */
enum class EventBead {
    SNOWMAN,
    FULL_MOON,
    RIBBON,
    SMILE,
    ROSE,
    SPROUT,
    CHECKERBOARD,
    CAT,
    HIBISCUS,
    PUPPY,
    PERSIMMON,
    OLIVE,
    PUMPKIN,
    ORNAMENT,
}

/**
 * 어느 구슬이 기념일 구슬인지는 저장하지 않고 담은 날에서 정한다. 그래서 DB 와 서버 기록을 바꾸지 않고,
 * 되돌렸다가 그날 다시 담으면 그 구슬이 새로 받는다.
 */
object EventBeads {

    /** 이날보다 앞서 담은 구슬은 바꾸지 않는다. 이미 쌓아 둔 병의 모습이 업데이트로 달라지지 않게 한다. */
    val FIRST_DAY: LocalDate = LocalDate.of(2027, 1, 1)

    /** [date] 에 받는 구슬. 기념일이 아니면 null. */
    fun on(date: LocalDate): EventBead? = when {
        date < FIRST_DAY -> null
        date in FULL_MOON_DAYS -> EventBead.FULL_MOON
        date in CHUSEOK_DAYS -> EventBead.PERSIMMON
        else -> FIXED_DAYS[MonthDay.from(date)]
    }

    /**
     * 병에 담긴 차례([BeadDrop.JAR_ORDER])로 놓인 [drops] 에서 기념일 구슬의 자리와 모양.
     * 하루 한 알이다: 그날 그 사람이 담은 첫 구슬만 받고 나머지는 고른 색 그대로다.
     */
    fun among(drops: List<BeadDrop>, zone: ZoneId): Map<Int, EventBead> {
        val firstMoment = FIRST_DAY.atStartOfDay(zone).toInstant()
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
        MonthDay.of(1, 18) to EventBead.SNOWMAN,
        MonthDay.of(3, 14) to EventBead.RIBBON,
        MonthDay.of(3, 20) to EventBead.SMILE,
        MonthDay.of(5, 14) to EventBead.ROSE,
        MonthDay.of(6, 5) to EventBead.SPROUT,
        MonthDay.of(7, 20) to EventBead.CHECKERBOARD,
        MonthDay.of(8, 8) to EventBead.CAT,
        MonthDay.of(8, 15) to EventBead.HIBISCUS,
        MonthDay.of(8, 26) to EventBead.PUPPY,
        MonthDay.of(9, 21) to EventBead.OLIVE,
        MonthDay.of(10, 31) to EventBead.PUMPKIN,
        MonthDay.of(12, 25) to EventBead.ORNAMENT,
    )

    /** 정월대보름과 추석은 음력이라 해마다 날이 다르다. 2040년까지 적어 두었다. */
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
