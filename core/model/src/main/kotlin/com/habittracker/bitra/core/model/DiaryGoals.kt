package com.habittracker.bitra.core.model

import java.time.YearMonth

/**
 * 다이어리 위쪽에 늘 보여 주는 목표 (2026-12-13): 평생(장기) 목표 하나와 달마다 하나씩의 월 목표.
 * 비어 있으면 아직 적지 않은 것이다.
 */
data class DiaryGoals(
    val lifetime: String = "",
    val monthly: Map<YearMonth, String> = emptyMap(),
) {
    fun monthGoal(month: YearMonth): String = monthly[month].orEmpty()

    companion object {
        /** 한 줄 목표의 최대 글자 수. */
        const val MAX_LENGTH = 60

        /** 저장할 글: 줄바꿈을 공백으로 잇고 앞뒤 공백을 지우고 [MAX_LENGTH] 자로 자른다. */
        fun normalize(text: String): String =
            text.lines().joinToString(" ") { it.trim() }.trim().take(MAX_LENGTH)
    }
}
