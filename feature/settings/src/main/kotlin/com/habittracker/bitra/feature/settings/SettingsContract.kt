package com.habittracker.bitra.feature.settings

import com.habittracker.bitra.core.data.repository.SettingsRepository
import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.domain.SubscriptionStatus
import com.habittracker.bitra.core.model.ReminderSettings
import java.time.LocalTime

data class SettingsState(
    val soundsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    /** 메인 화면의 빛과 모래시계를 시간대에 맞춰 바꾸는지 (2026-12-26). */
    val daylightEnabled: Boolean = true,
    /** 이용 통계를 보내는지 (기본 켬). 끄면 사건도, 앱이 자동으로 재는 값도 나가지 않는다. */
    val analyticsEnabled: Boolean = true,
    /** 다이어리를 열 때 휴대폰 잠금을 확인하는지. */
    val diaryLockEnabled: Boolean = false,
    /** 저녁 일기 알림. 그날 글이 없을 때만 울린다. */
    val diaryReminder: ReminderSettings = SettingsRepository.DEFAULT_DIARY_REMINDER,
    val account: Account = Account.Guest,
    /** 서버가 확인한 구독 상태 (만료는 서버 시각 기준). */
    val subscription: SubscriptionStatus = SubscriptionStatus.NotSubscribed,
    /** 로그아웃 확인 대화상자를 띄웠는지. */
    val confirmingSignOut: Boolean = false,
    /** 로그아웃 중인지. 남은 기록을 올리느라 길게는 십수 초가 걸릴 수 있어 그동안 줄을 잠그고 진행을 보인다. */
    val signingOut: Boolean = false,
    /** 올리지 못한 기록 때문에 로그아웃이 멈췄는지. 다시 시도하거나, 기록이 사라지는 것을 알고 그대로 로그아웃할 수 있다. */
    val signOutBlocked: Boolean = false,
)

sealed interface SettingsIntent {
    data class TurnSounds(val on: Boolean) : SettingsIntent

    data class TurnHaptics(val on: Boolean) : SettingsIntent

    data class TurnDaylight(val on: Boolean) : SettingsIntent

    data class TurnAnalytics(val on: Boolean) : SettingsIntent

    /** 다이어리 잠금 줄을 눌렀다. 켤 때도 끌 때도 휴대폰 주인인지 먼저 확인한다. */
    data object ToggleDiaryLock : SettingsIntent

    /** 휴대폰 주인임을 확인했다: 다이어리 잠금을 켜거나 끈다. */
    data class TurnDiaryLock(val on: Boolean) : SettingsIntent

    data class TurnDiaryReminder(val on: Boolean) : SettingsIntent

    data class ChangeDiaryReminderTime(val time: LocalTime) : SettingsIntent

    data object SignIn : SettingsIntent

    data object SignOut : SettingsIntent

    data object ConfirmSignOut : SettingsIntent

    data object CancelSignOut : SettingsIntent

    /** 올리지 못한 기록이 사라지는 것을 알고도 로그아웃한다. */
    data object ForceSignOut : SettingsIntent

    /** 멈춘 로그아웃 안내를 닫는다 (계정은 그대로). */
    data object DismissSignOutBlocked : SettingsIntent

    data object DeleteAccount : SettingsIntent

    /** 구독 줄을 눌렀다: 구독 중이면 Play 의 관리 화면, 아니면 결제 시트, 비로그인이면 로그인. */
    data object OpenSubscription : SettingsIntent

    data object OpenPrivacyPolicy : SettingsIntent

    data object OpenTerms : SettingsIntent

    data object OpenLicenses : SettingsIntent

    data object ContactUs : SettingsIntent
}

sealed interface SettingsSideEffect {
    data object OpenSignIn : SettingsSideEffect

    /** 휴대폰 잠금(지문·PIN 등)을 확인한다. */
    data object ConfirmOwner : SettingsSideEffect

    data object OpenDeleteAccount : SettingsSideEffect

    data object OpenPaywall : SettingsSideEffect

    /** 브라우저로 연다. */
    data class OpenLink(val url: String) : SettingsSideEffect

    data object OpenLicenses : SettingsSideEffect

    /** 메일 앱을 받는 사람이 채워진 채로 연다. */
    data class WriteEmail(val address: String) : SettingsSideEffect
}
