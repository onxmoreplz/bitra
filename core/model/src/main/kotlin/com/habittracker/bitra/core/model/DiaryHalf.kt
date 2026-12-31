package com.habittracker.bitra.core.model

import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

/**
 * 다이어리 한 권에 담기는 반년 (2026-12-31 사용자 결정, 한 해에 한 권이던 것을 바꿈): [half] 는 상반기(1~6월) 1, 하반기(7~12월) 2.
 */
data class DiaryHalf(val year: Int, val half: Int) : Comparable<DiaryHalf> {
    init {
        require(half == 1 || half == 2) { "반기는 1 이나 2 다: $half" }
    }

    val isFirst: Boolean get() = half == 1

    val firstMonth: YearMonth get() = YearMonth.of(year, if (isFirst) 1 else MONTHS + 1)
    val lastMonth: YearMonth get() = firstMonth.plusMonths(MONTHS - 1L)
    val firstDay: LocalDate get() = firstMonth.atDay(1)
    val lastDay: LocalDate get() = lastMonth.atEndOfMonth()

    /** 화면 주소와 기기에 적어 두는 숫자. 2026년 하반기는 20262. */
    val key: Int get() = year * KEY_BASE + half

    operator fun contains(date: LocalDate): Boolean = of(date) == this

    fun previous(): DiaryHalf = of(firstDay.minusDays(1))

    override fun compareTo(other: DiaryHalf): Int = key.compareTo(other.key)

    companion object {
        private const val MONTHS = 6
        private const val KEY_BASE = 10

        fun of(date: LocalDate): DiaryHalf = DiaryHalf(date.year, if (date.monthValue <= MONTHS) 1 else 2)

        fun fromKey(key: Int): DiaryHalf = DiaryHalf(key / KEY_BASE, key % KEY_BASE)

        /** 지금 쓰는 권. 새 권의 첫날(1월 1일·7월 1일)도 새벽 4시까지는 지난 권의 밤이다 ([DiaryEntry.nightDay]). */
        fun at(today: LocalDate, time: LocalTime): DiaryHalf =
            of(maxOf(DiaryEntry.nightDay(today, time), DiaryEntry.FIRST_DATE))
    }
}
