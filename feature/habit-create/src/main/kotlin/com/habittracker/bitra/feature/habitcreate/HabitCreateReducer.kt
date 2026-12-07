package com.habittracker.bitra.feature.habitcreate

import com.habittracker.bitra.core.model.BeadStyle
import java.time.LocalDate

internal object HabitCreateReducer {

    fun reduce(state: HabitCreateState, intent: HabitCreateIntent): HabitCreateState = when (intent) {
        is HabitCreateIntent.EditTitle -> state.copy(title = intent.text.take(HabitCreateState.TITLE_MAX_LENGTH))
        is HabitCreateIntent.ChooseBeadStyle -> chooseStyle(state, intent.style)
        is HabitCreateIntent.TurnFillTogether -> turnFillTogether(state, intent.on)
        is HabitCreateIntent.ChooseJarSize -> state.copy(jarSize = intent.size)
        is HabitCreateIntent.ChooseDailyLimit -> state.copy(dailyLimit = intent.limit)
        is HabitCreateIntent.TurnReminder -> state.copy(reminder = state.reminder.copy(enabled = intent.on))
        is HabitCreateIntent.ChooseReminderTime -> state.copy(reminder = state.reminder.copy(time = intent.time))
        is HabitCreateIntent.ToggleReminderDay -> state.copy(reminder = state.reminder.withDayToggled(intent.day))
        HabitCreateIntent.Submit -> if (state.canSubmit) state.copy(isSaving = true) else state
    }

    // 함께 채우는 병은 사람마다 한 색이라 "번갈아" 를 고를 수 없다
    private fun chooseStyle(state: HabitCreateState, style: BeadStyle): HabitCreateState =
        if (state.fillTogether && style == BeadStyle.ALTERNATING) state else state.copy(beadStyle = style)

    /** 로그인해야 켤 수 있다 (로그인 시트는 ViewModel 이 연다). 켤 때 "번갈아" 였으면 원목색으로 바꾼다. */
    private fun turnFillTogether(state: HabitCreateState, on: Boolean): HabitCreateState = when {
        on && !state.signedIn -> state
        on && state.beadStyle == BeadStyle.ALTERNATING -> state.copy(fillTogether = true, beadStyle = BeadStyle.WOOD)
        else -> state.copy(fillTogether = on)
    }

    fun startedOn(state: HabitCreateState, today: LocalDate): HabitCreateState =
        if (state.startDate == null) state.copy(startDate = today) else state

    fun saveFinished(state: HabitCreateState): HabitCreateState = state.copy(isSaving = false)

    /** 로그아웃하면 함께 채우기도 끈다 (서버에 병을 둘 수 없다). */
    fun withSignedIn(state: HabitCreateState, signedIn: Boolean): HabitCreateState =
        state.copy(signedIn = signedIn, fillTogether = state.fillTogether && signedIn)
}
