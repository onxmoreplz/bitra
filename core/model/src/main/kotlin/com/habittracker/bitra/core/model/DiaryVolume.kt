package com.habittracker.bitra.core.model

import java.time.LocalDate

/**
 * 한 해의 다이어리 한 권 (2026-12-25). 해마다 새 권을 쓰고, 지난해 권은 보관함에서 연다.
 * 저장하지 않고 글을 쓴 날에서 계산한다. 글이 한 편도 없는 해는 권이 없다.
 */
data class DiaryVolume(val year: Int, val entries: Int) {
    companion object {
        /** 글을 쓴 날들을 해마다 묶는다. 최근 해부터. */
        fun of(writtenDays: List<LocalDate>): List<DiaryVolume> = writtenDays
            .groupingBy { it.year }
            .eachCount()
            .map { (year, entries) -> DiaryVolume(year, entries) }
            .sortedByDescending { it.year }
    }
}
