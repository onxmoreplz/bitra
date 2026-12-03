package com.habittracker.bitra.feature.onboarding

data class OnboardingState(
    /** 0: 구슬 한 알, 1: 병 하나 = 100알, 2: 첫 습관 만들기. */
    val page: Int = 0,
    val habitName: String = "",
    val isSaving: Boolean = false,
) {
    val isFirstHabitPage: Boolean get() = page == LAST_PAGE
    val canStart: Boolean get() = habitName.isNotBlank() && !isSaving

    companion object {
        const val PAGE_COUNT = 3
        const val LAST_PAGE = PAGE_COUNT - 1
        const val NAME_MAX_LENGTH = 30
    }
}

sealed interface OnboardingIntent {
    data object Next : OnboardingIntent

    data object Skip : OnboardingIntent

    data object GoBack : OnboardingIntent

    data class EditHabitName(val text: String) : OnboardingIntent

    data class PickSuggestion(val name: String) : OnboardingIntent

    data object StartJar : OnboardingIntent
}

sealed interface OnboardingSideEffect {
    /** 첫 습관을 만들었다. 그 병을 연다. */
    data class OpenHabit(val habitId: String) : OnboardingSideEffect

    /** 습관을 만들 수 없었다 (이미 습관이 있는 비로그인 기기 등). 목록으로 간다. */
    data object OpenHabitList : OnboardingSideEffect
}
