package com.habittracker.bitra.feature.settings

import com.habittracker.bitra.core.domain.Account

data class SettingsState(
    val soundsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val account: Account = Account.Guest,
    /** 로그아웃 확인 대화상자를 띄웠는지. */
    val confirmingSignOut: Boolean = false,
    /** 로그아웃 중인지. 남은 기록을 올리느라 길게는 십수 초가 걸릴 수 있어 그동안 줄을 잠그고 진행을 보인다. */
    val signingOut: Boolean = false,
)

sealed interface SettingsIntent {
    data class TurnSounds(val on: Boolean) : SettingsIntent

    data class TurnHaptics(val on: Boolean) : SettingsIntent

    data object SignIn : SettingsIntent

    data object SignOut : SettingsIntent

    data object ConfirmSignOut : SettingsIntent

    data object CancelSignOut : SettingsIntent

    data object DeleteAccount : SettingsIntent

    data object OpenPrivacyPolicy : SettingsIntent

    data object OpenTerms : SettingsIntent

    data object OpenLicenses : SettingsIntent

    data object ContactUs : SettingsIntent
}

sealed interface SettingsSideEffect {
    data object OpenSignIn : SettingsSideEffect

    data object OpenDeleteAccount : SettingsSideEffect

    /** 브라우저로 연다. */
    data class OpenLink(val url: String) : SettingsSideEffect

    data object OpenLicenses : SettingsSideEffect

    /** 메일 앱을 받는 사람이 채워진 채로 연다. */
    data class WriteEmail(val address: String) : SettingsSideEffect

    /** 아직 서버에 올리지 못한 기록이 있어 로그아웃하지 않았다 (지우면 사라지므로). */
    data object SignOutBlockedNotBackedUp : SettingsSideEffect
}
