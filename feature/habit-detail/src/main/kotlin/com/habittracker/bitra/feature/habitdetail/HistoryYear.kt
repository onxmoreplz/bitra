package com.habittracker.bitra.feature.habitdetail

import androidx.compose.runtime.Immutable
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadDrop
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/** 구슬을 담은 하루. [colors] 는 담은 구슬의 색 — 함께 채우는 병에서 두 사람이 다 담았으면 두 색이다. */
@Immutable
internal data class HistoryDay(
    val beads: Int,
    val colors: List<BeadColor>,
    /** 하루 최대 구슬 수에 견준 정도 (0~1). 많이 담은 날일수록 구슬을 크게 그린다. */
    val fill: Float,
)

/**
 * 기록 화면 한 장에 필요한 값 (2026-12-24). 저장하지 않고 구슬 기록에서 계산한다.
 * [from]~[to] 는 이 해에 세는 기간이다: 시작한 날(또는 1월 1일)부터 오늘(또는 12월 31일)까지.
 */
@Immutable
internal data class HistoryYear(
    val year: Int,
    val today: LocalDate,
    val from: LocalDate,
    val to: LocalDate,
    /** 구슬을 담은 모든 날. 지금 연속이 해를 넘어갈 수 있어 다른 해의 날도 있다. */
    val days: Map<LocalDate, HistoryDay>,
    /** 이 해에 담은 구슬, 담은 순서대로. */
    val drops: List<BeadDrop>,
    val rhythm: HistoryRhythm,
) {
    val beads: Int get() = drops.size

    val beadDays: Set<LocalDate> get() = days.keys.filter { it.year == year }.toSet()

    val totalDays: Int get() = ChronoUnit.DAYS.between(from, to).toInt() + 1

    val isThisYear: Boolean get() = year == today.year

    val currentStreak: Int get() = currentStreak(days.keys, today)

    /** 이 해의 가장 긴 연속. 지난해부터 이어 온 지금 연속이 더 길면 그것이다: "지금 30일, 가장 긴 2일" 이 되지 않게. */
    val longestRun: Int get() = maxOf(bestStreak(beadDays), if (isThisYear) currentStreak else 0)

    /** 지금이 가장 긴 연속인지. 그러면 같은 수를 두 번 적지 않는다. */
    val isOnLongestRun: Boolean get() = isThisYear && currentStreak == longestRun

    /** 한 주 평균을 말할 만큼 지났는지. 며칠 안 된 기록의 평균은 담은 날 수를 되풀이할 뿐이다. */
    val hasWeeklyPace: Boolean get() = totalDays >= PACE_DAYS

    /** 한 주에 평균 며칠 담았는지, 소수 한 자리까지. 아직 한 주가 안 됐으면 담은 날 수 그대로다. */
    val daysPerWeek: Double
        get() {
            val weeks = (totalDays / WEEK).coerceAtLeast(1.0)
            return (beadDays.size / weeks * TENTHS).roundToInt() / TENTHS
        }

    val months: List<YearMonth>
        get() = (from.monthValue..to.monthValue).map { YearMonth.of(year, it) }

    /** 메모를 남긴 구슬, 최근 것부터. */
    val noted: List<BeadDrop> get() = drops.filter { !it.note.isNullOrBlank() }.sortedByDescending { it.droppedAt }

    companion object {
        private const val PACE_DAYS = 14
        private const val WEEK = 7.0
        private const val TENTHS = 10.0
    }
}

/** 언제 담는지: 요일마다 담은 구슬 수(색별)와, 뚜렷할 때만 가장 잦은 요일·시각. */
@Immutable
internal data class HistoryRhythm(
    val byWeekday: Map<DayOfWeek, List<BeadColor>> = emptyMap(),
    val busiestDay: DayOfWeek? = null,
    /** 0~23시. 그 앞뒤 한 시간까지 합쳐 [USUAL_SHARE] 이상이 몰려 있을 때만 말한다. */
    val usualHour: Int? = null,
) {
    companion object {
        /** 이보다 적게 담았으면 버릇이라고 말하지 않는다. */
        const val ENOUGH_BEADS = 7
        private const val USUAL_SHARE = 0.4f
        private const val HOURS = 24

        fun of(hours: List<Int>, byWeekday: Map<DayOfWeek, List<BeadColor>>): HistoryRhythm {
            if (hours.size < ENOUGH_BEADS) return HistoryRhythm(byWeekday)
            val most = byWeekday.maxOf { it.value.size }
            return HistoryRhythm(
                byWeekday = byWeekday,
                busiestDay = byWeekday.filter { it.value.size == most }.keys.singleOrNull(),
                usualHour = usualHour(hours),
            )
        }

        private fun usualHour(hours: List<Int>): Int? {
            val counts = IntArray(HOURS).also { all -> hours.forEach { all[it]++ } }
            // 자정을 사이에 둔 23시와 0시도 이웃이다
            fun around(hour: Int) = counts[(hour + HOURS - 1) % HOURS] + counts[hour] + counts[(hour + 1) % HOURS]
            val hour = (0 until HOURS).maxWith(compareBy({ around(it) }, { counts[it] }))
            return hour.takeIf { around(it) >= hours.size * USUAL_SHARE }
        }
    }
}

/** 펴 놓은 해의 기록. 화면이 닫혀 있거나 아직 오늘을 모르면 null. */
internal fun HabitDetailState.historyYear(): HistoryYear? =
    boardYear?.let { year -> today?.let { today -> historyOf(year, today) } }

private fun HabitDetailState.historyOf(year: Int, today: LocalDate): HistoryYear {
    val colored = drops.mapIndexed { index, drop ->
        ColoredDrop(drop, drop.droppedAt.atZone(zone).toLocalDate(), colorOf(drop, index % jarSize.beads))
    }
    val ofYear = colored.filter { it.day.year == year }
    val started = listOfNotNull(startDate, colored.minOfOrNull { it.day }).minOrNull() ?: today
    val to = minOf(today, LocalDate.of(year, DECEMBER, LAST_DAY))
    val perDay = dailyLimit * (shared?.members?.count { it.isActive }?.coerceAtLeast(1) ?: 1)
    return HistoryYear(
        year = year,
        today = today,
        from = minOf(maxOf(started, LocalDate.of(year, 1, 1)), to),
        to = to,
        days = colored.groupBy { it.day }.mapValues { (_, beads) -> dayOf(beads, perDay) },
        drops = ofYear.map { it.drop },
        rhythm = HistoryRhythm.of(
            hours = ofYear.map { it.drop.droppedAt.atZone(zone).hour },
            byWeekday = ofYear.groupBy({ it.day.dayOfWeek }, { it.color }),
        ),
    )
}

private class ColoredDrop(val drop: BeadDrop, val day: LocalDate, val color: BeadColor)

private fun HabitDetailState.dayOf(beads: List<ColoredDrop>, perDay: Int) = HistoryDay(
    beads = beads.size,
    // 혼자 채우는 병은 그날 마지막 구슬의 색, 함께 채우는 병은 그날 담은 사람마다 한 색
    colors = if (shared == null) listOf(beads.last().color) else beads.map { it.color }.distinct().sorted(),
    fill = (beads.size.toFloat() / perDay.coerceAtLeast(1)).coerceAtMost(1f),
)

private const val DECEMBER = 12
private const val LAST_DAY = 31
