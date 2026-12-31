package com.habittracker.bitra.core.model

import java.time.LocalDate

/**
 * 반년의 다이어리 한 권 (2026-12-25 에는 한 해에 한 권, 2026-12-31 부터 반기마다). 지난 권은 보관함에서 연다.
 * 저장하지 않고 글을 쓴 날에서 계산한다. 글이 한 편도 없는 반기는 권이 없다.
 */
data class DiaryVolume(val half: DiaryHalf, val entries: Int) {
    companion object {
        /** 글을 쓴 날들을 반기마다 묶는다. 최근 권부터. */
        fun of(writtenDays: List<LocalDate>): List<DiaryVolume> = writtenDays
            .groupingBy(DiaryHalf::of)
            .eachCount()
            .map { (half, entries) -> DiaryVolume(half, entries) }
            .sortedByDescending { it.half }
    }
}
