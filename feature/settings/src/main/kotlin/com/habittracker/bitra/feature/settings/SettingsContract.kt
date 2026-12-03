package com.habittracker.bitra.feature.settings

import com.habittracker.bitra.core.domain.Account

data class SettingsState(
    val soundsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val account: Account = Account.Guest,
    /** 로그아웃 확인 대화상자를 띄웠는지. */
    val confirmingSignOut: Boolean = false,
)

sealed interface SettingsIntent {
    data class TurnSounds(val on: Boolean) : SettingsIntent

    data class TurnHaptics(val on: Boolean) : SettingsIntent

    data object SignIn : SettingsIntent

    data object SignOut : SettingsIntent

    data object ConfirmSignOut : SettingsIntent

    data object CancelSignOut : SettingsIntent

    data object DeleteAccount : SettingsIntent
}

sealed interface SettingsSideEffect {
    data object OpenSignIn : SettingsSideEffect

    data object OpenDeleteAccount : SettingsSideEffect
}
