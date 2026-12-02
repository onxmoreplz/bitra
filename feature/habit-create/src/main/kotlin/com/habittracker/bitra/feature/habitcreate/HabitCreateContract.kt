package com.habittracker.bitra.feature.habitcreate

import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.DailyLimits
import com.habittracker.bitra.core.model.JarSize
import java.time.LocalDate

data class HabitCreateState(
    val title: String = "",
    val beadStyle: BeadStyle = BeadStyle.ALTERNATING,
    val jarSize: JarSize = JarSize.LARGE,
    /** 하루 최대 구슬 수. null이면 제한 없음. */
    val dailyLimit: Int? = null,
    /** 시작 날짜 변경은 "과거 날짜 처리"가 정해질 때까지 열지 않는다 (AGENTS.md 미정 항목). */
    val startDate: LocalDate? = null,
    val isSaving: Boolean = false,
) {
    val canSubmit: Boolean get() = title.isNotBlank() && startDate != null && !isSaving

    companion object {
        const val TITLE_MAX_LENGTH = 30

        /** 고를 수 있는 하루 한도. null은 제한 없음. */
        val DAILY_LIMIT_OPTIONS: List<Int?> = DailyLimits.OPTIONS
    }
}

sealed interface HabitCreateIntent {
    data class EditTitle(val text: String) : HabitCreateIntent

    data class ChooseBeadStyle(val style: BeadStyle) : HabitCreateIntent

    data class ChooseJarSize(val size: JarSize) : HabitCreateIntent

    data class ChooseDailyLimit(val limit: Int?) : HabitCreateIntent

    data object Submit : HabitCreateIntent
}

sealed interface HabitCreateSideEffect {
    data class NavigateToDetail(val habitId: String) : HabitCreateSideEffect

    data object ShowSignInRequired : HabitCreateSideEffect

    data object ShowUpgradeRequired : HabitCreateSideEffect
}
