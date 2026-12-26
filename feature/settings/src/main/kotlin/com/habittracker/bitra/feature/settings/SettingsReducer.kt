package com.habittracker.bitra.feature.settings

import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.domain.SubscriptionStatus
import com.habittracker.bitra.core.model.FeedbackSettings
import com.habittracker.bitra.core.model.ReminderSettings

/** 상태 전이 (MVI-03). 스위치는 누르는 즉시 바뀌고, 저장·로그아웃은 ViewModel 이 한다. */
object SettingsReducer {
    fun reduce(state: SettingsState, intent: SettingsIntent): SettingsState = when (intent) {
        is SettingsIntent.TurnSounds,
        is SettingsIntent.TurnHaptics,
        is SettingsIntent.TurnDaylight,
        is SettingsIntent.TurnAnalytics,
        -> switched(state, intent)
        is SettingsIntent.TurnDiaryLock -> state.copy(diaryLockEnabled = intent.on)
        is SettingsIntent.TurnDiaryReminder ->
            state.copy(diaryReminder = state.diaryReminder.copy(enabled = intent.on))
        is SettingsIntent.ChangeDiaryReminderTime ->
            state.copy(diaryReminder = state.diaryReminder.copy(time = intent.time))
        SettingsIntent.SignOut -> if (state.signingOut) state else state.copy(confirmingSignOut = true)
        SettingsIntent.ConfirmSignOut ->
            state.copy(confirmingSignOut = false, signOutBlocked = false, signingOut = true)
        SettingsIntent.ForceSignOut -> state.copy(signOutBlocked = false, signingOut = true)
        SettingsIntent.DismissSignOutBlocked -> state.copy(signOutBlocked = false)
        SettingsIntent.CancelSignOut -> state.copy(confirmingSignOut = false)
        SettingsIntent.ToggleDiaryLock,
        SettingsIntent.SignIn,
        SettingsIntent.DeleteAccount,
        SettingsIntent.OpenSubscription,
        SettingsIntent.OpenPrivacyPolicy,
        SettingsIntent.OpenTerms,
        SettingsIntent.OpenLicenses,
        SettingsIntent.ContactUs,
        -> state
    }

    /** 누르는 즉시 바뀌는 스위치. 위 네 가지만 여기로 온다. */
    private fun switched(state: SettingsState, intent: SettingsIntent): SettingsState = when (intent) {
        is SettingsIntent.TurnSounds -> state.copy(soundsEnabled = intent.on)
        is SettingsIntent.TurnHaptics -> state.copy(hapticsEnabled = intent.on)
        is SettingsIntent.TurnDaylight -> state.copy(daylightEnabled = intent.on)
        is SettingsIntent.TurnAnalytics -> state.copy(analyticsEnabled = intent.on)
        else -> state
    }

    fun withFeedback(state: SettingsState, feedback: FeedbackSettings): SettingsState =
        state.copy(soundsEnabled = feedback.soundsEnabled, hapticsEnabled = feedback.hapticsEnabled)

    fun withAnalytics(state: SettingsState, enabled: Boolean): SettingsState = state.copy(analyticsEnabled = enabled)

    fun withDaylight(state: SettingsState, enabled: Boolean): SettingsState = state.copy(daylightEnabled = enabled)

    fun withDiaryLock(state: SettingsState, enabled: Boolean): SettingsState = state.copy(diaryLockEnabled = enabled)

    fun withDiaryReminder(state: SettingsState, reminder: ReminderSettings): SettingsState =
        state.copy(diaryReminder = reminder)

    fun withAccount(state: SettingsState, account: Account): SettingsState = state.copy(account = account)

    fun withSubscription(state: SettingsState, status: SubscriptionStatus): SettingsState =
        state.copy(subscription = status)

    /** 로그아웃이 끝났다 (성공이든 막혔든). 막혔으면 계정은 그대로이고 줄이 다시 열린다. */
    fun signOutFinished(state: SettingsState, blocked: Boolean = false): SettingsState =
        state.copy(signingOut = false, signOutBlocked = blocked)
}
