package com.example.habittracker.feature.habitcreate

import java.time.LocalDate

internal object HabitCreateReducer {

    fun reduce(state: HabitCreateState, intent: HabitCreateIntent): HabitCreateState = when (intent) {
        is HabitCreateIntent.EditTitle -> state.copy(title = intent.text.take(HabitCreateState.TITLE_MAX_LENGTH))
        is HabitCreateIntent.EditSubtitle ->
            state.copy(subtitle = intent.text.take(HabitCreateState.SUBTITLE_MAX_LENGTH))
        is HabitCreateIntent.ChooseBeadStyle -> state.copy(beadStyle = intent.style)
        HabitCreateIntent.Submit -> if (state.canSubmit) state.copy(isSaving = true) else state
    }

    fun startedOn(state: HabitCreateState, today: LocalDate): HabitCreateState =
        if (state.startDate == null) state.copy(startDate = today) else state

    fun saveFinished(state: HabitCreateState): HabitCreateState = state.copy(isSaving = false)
}
