package com.habittracker.bitra.feature.onboarding

import com.habittracker.bitra.feature.onboarding.OnboardingState.Companion.LAST_PAGE
import com.habittracker.bitra.feature.onboarding.OnboardingState.Companion.NAME_MAX_LENGTH

/** 상태 전이만 담는다 (MVI-03). 저장은 ViewModel이 [OnboardingState.isSaving] 이 켜진 것을 보고 한다. */
object OnboardingReducer {
    fun reduce(state: OnboardingState, intent: OnboardingIntent): OnboardingState = when (intent) {
        OnboardingIntent.Next -> state.copy(page = (state.page + 1).coerceAtMost(LAST_PAGE))
        OnboardingIntent.Skip -> state.copy(page = LAST_PAGE)
        OnboardingIntent.GoBack -> state.copy(page = (state.page - 1).coerceAtLeast(0))
        is OnboardingIntent.EditHabitName -> state.copy(habitName = intent.text.take(NAME_MAX_LENGTH))
        is OnboardingIntent.PickSuggestion -> state.copy(habitName = intent.name.take(NAME_MAX_LENGTH))
        OnboardingIntent.StartJar -> if (state.canStart) state.copy(isSaving = true) else state
    }

    fun saveFinished(state: OnboardingState): OnboardingState = state.copy(isSaving = false)
}
