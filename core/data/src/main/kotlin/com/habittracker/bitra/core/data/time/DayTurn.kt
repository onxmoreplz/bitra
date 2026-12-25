package com.habittracker.bitra.core.data.time

import com.habittracker.bitra.core.model.DiaryEntry
import java.time.Duration
import java.time.LocalDate
import javax.inject.Inject

/**
 * 날이 바뀐 것을 화면에 알린다 (2026-12-25). 화면들은 "오늘"을 한 번 계산해 두므로, 앱을 켜 둔 채 자정을 넘기면
 * 다음 날 아침에도 어제가 오늘로 남아 있었다. 다이어리의 해는 새벽에 바뀌므로 그때도 알린다 ([DiaryEntry.nightDay]).
 */
internal class DayTurn @Inject constructor(
    private val timeSource: TimeSource,
    private val corrections: TimeCorrections,
) {
    private var known = days()

    /** 지난번 확인한 뒤로 날이 바뀌었으면 "오늘"을 다시 계산하게 한다. */
    fun check() {
        val now = days()
        if (now == known) return
        known = now
        corrections.corrected()
    }

    /** 다음에 날이 바뀔 때까지 남은 시간. */
    fun untilNext(): Duration {
        val zone = timeSource.zone()
        val now = timeSource.now().atZone(zone)
        val turns = listOf(
            now.toLocalDate().atTime(DiaryEntry.NIGHT_ENDS).atZone(zone),
            now.toLocalDate().plusDays(1).atStartOfDay(zone),
        )
        return Duration.between(now, turns.first { it.isAfter(now) })
    }

    private fun days(): Pair<LocalDate, LocalDate> {
        val now = timeSource.now().atZone(timeSource.zone())
        val today = now.toLocalDate()
        return today to DiaryEntry.nightDay(today, now.toLocalTime())
    }
}
