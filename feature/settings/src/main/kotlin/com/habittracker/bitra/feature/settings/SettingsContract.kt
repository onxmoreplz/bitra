package com.habittracker.bitra.feature.settings

data class SettingsState(
    val soundsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
)

sealed interface SettingsIntent {
    data class TurnSounds(val on: Boolean) : SettingsIntent

    data class TurnHaptics(val on: Boolean) : SettingsIntent
}
