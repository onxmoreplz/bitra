package com.habittracker.bitra.feature.archive

import androidx.compose.runtime.Immutable
import com.habittracker.bitra.core.model.EventBead
import com.habittracker.bitra.core.model.EventBeads
import com.habittracker.bitra.core.model.EventDay
import java.time.LocalDate
import java.time.MonthDay

/**
 * 한 해의 기념일 구슬을 꽂아 두는 장식장 (2026-12-29). 칸은 날짜순이고, 그날 구슬을 담아 받은 칸만 등이 켜진다.
 * [chosen] 은 눌러서 고른 칸의 구슬이고, 고르지 않았으면 다음에 올 구슬을 알려 준다.
 */
@Immutable
data class BeadCabinet(
    val year: Int,
    val today: LocalDate,
    val earnedDays: Set<LocalDate> = emptySet(),
    val isOpen: Boolean = false,
    val chosen: EventBead? = null,
    /** 사용자가 알려 준 생일. 있으면 생일 구슬도 제 날짜의 칸에 앉는다. */
    val birthday: MonthDay? = null,
    /** 생일을 고르는 시트가 떠 있는지. */
    val isAskingBirthday: Boolean = false,
) {
    val slots: List<BeadSlot> =
        EventBeads.calendar(year, birthday).map { BeadSlot(it, isEarned = it.date in earnedDays) }

    val earnedCount: Int get() = slots.count { it.isEarned }

    /** 위에 이름을 적는 칸: 고른 칸, 없으면 오늘이나 다음에 올 구슬, 한 해가 끝났으면 마지막 구슬. */
    val shown: BeadSlot
        get() = slots.firstOrNull { it.day.bead == chosen }
            ?: slots.firstOrNull { it.day.date >= today }
            ?: slots.last()

    val hasEarlierYear: Boolean get() = year > EventBeads.FIRST_DAY.year
    val hasLaterYear: Boolean get() = year < currentYear(today)

    companion object {
        /** 기념일 구슬이 시작되기 전에는 첫해의 장식장을 미리 보인다. */
        fun currentYear(today: LocalDate): Int = maxOf(today.year, EventBeads.FIRST_DAY.year)
    }
}

/** 장식장의 한 칸. */
@Immutable
data class BeadSlot(val day: EventDay, val isEarned: Boolean)
