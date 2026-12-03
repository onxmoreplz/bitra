package com.habittracker.bitra.feature.settings

import com.habittracker.bitra.core.model.FeedbackSettings

/** 상태 전이 (MVI-03). 스위치는 누르는 즉시 바뀌고, 저장은 ViewModel 이 한다. */
object SettingsReducer {
    fun reduce(state: SettingsState, intent: SettingsIntent): SettingsState = when (intent) {
        is SettingsIntent.TurnSounds -> state.copy(soundsEnabled = intent.on)
        is SettingsIntent.TurnHaptics -> state.copy(hapticsEnabled = intent.on)
    }

    fun withFeedback(state: SettingsState, feedback: FeedbackSettings): SettingsState =
        state.copy(soundsEnabled = feedback.soundsEnabled, hapticsEnabled = feedback.hapticsEnabled)
}
