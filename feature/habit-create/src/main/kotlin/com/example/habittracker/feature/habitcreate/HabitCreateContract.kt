package com.example.habittracker.feature.habitcreate

import com.example.habittracker.core.model.BeadStyle
import java.time.LocalDate

data class HabitCreateState(
    val title: String = "",
    val subtitle: String = "",
    val beadStyle: BeadStyle = BeadStyle.ALTERNATING,
    /** 시작 날짜 변경은 "과거 날짜 처리"가 정해질 때까지 열지 않는다 (AGENTS.md 미정 항목). */
    val startDate: LocalDate? = null,
    val isSaving: Boolean = false,
) {
    val canSubmit: Boolean get() = title.isNotBlank() && startDate != null && !isSaving

    companion object {
        const val TITLE_MAX_LENGTH = 30
        const val SUBTITLE_MAX_LENGTH = 40
    }
}

sealed interface HabitCreateIntent {
    data class EditTitle(val text: String) : HabitCreateIntent

    data class EditSubtitle(val text: String) : HabitCreateIntent

    data class ChooseBeadStyle(val style: BeadStyle) : HabitCreateIntent

    data object Submit : HabitCreateIntent
}

sealed interface HabitCreateSideEffect {
    data class NavigateToDetail(val habitId: String) : HabitCreateSideEffect

    data object ShowSignInRequired : HabitCreateSideEffect

    data object ShowUpgradeRequired : HabitCreateSideEffect
}
