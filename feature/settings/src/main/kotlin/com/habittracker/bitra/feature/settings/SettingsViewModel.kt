package com.habittracker.bitra.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habittracker.bitra.core.data.network.NetworkStatus
import com.habittracker.bitra.core.data.notice.AppNotice
import com.habittracker.bitra.core.data.notice.AppNotices
import com.habittracker.bitra.core.data.analytics.AnalyticsTracker
import com.habittracker.bitra.core.data.repository.AccountRepository
import com.habittracker.bitra.core.data.repository.SettingsRepository
import com.habittracker.bitra.core.data.repository.SignOutResult
import com.habittracker.bitra.core.data.repository.SubscriptionStore
import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.domain.SubscriptionStatus
import com.habittracker.bitra.core.model.AppLinks
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val accountRepository: AccountRepository,
    private val subscriptionStore: SubscriptionStore,
    private val analytics: AnalyticsTracker,
    private val notices: AppNotices,
    network: NetworkStatus,
) : ViewModel() {

    private val mutableState = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = mutableState.asStateFlow()

    private val effects = Channel<SettingsSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<SettingsSideEffect> = effects.receiveAsFlow()

    init {
        settingsRepository.feedback
            .onEach { feedback -> mutableState.update { SettingsReducer.withFeedback(it, feedback) } }
            .launchIn(viewModelScope)
        settingsRepository.daylight
            .onEach { enabled -> mutableState.update { SettingsReducer.withDaylight(it, enabled) } }
            .launchIn(viewModelScope)
        settingsRepository.diaryLock
            .onEach { enabled -> mutableState.update { SettingsReducer.withDiaryLock(it, enabled) } }
            .launchIn(viewModelScope)
        settingsRepository.diaryReminder
            .onEach { reminder -> mutableState.update { SettingsReducer.withDiaryReminder(it, reminder) } }
            .launchIn(viewModelScope)
        analytics.enabled
            .onEach { enabled -> mutableState.update { SettingsReducer.withAnalytics(it, enabled) } }
            .launchIn(viewModelScope)
        accountRepository.account
            .onEach { account -> mutableState.update { SettingsReducer.withAccount(it, account) } }
            .launchIn(viewModelScope)
        subscriptionStore.status
            .onEach { status -> mutableState.update { SettingsReducer.withSubscription(it, status) } }
            .launchIn(viewModelScope)
        network.offline
            .onEach { offline -> mutableState.update { it.copy(offline = offline) } }
            .launchIn(viewModelScope)
        // 설정을 열 때마다 서버에 다시 확인한다 (다른 기기에서 해지·갱신했을 수 있다)
        viewModelScope.launch { subscriptionStore.refresh() }
    }

    fun onIntent(intent: SettingsIntent) {
        // 로그아웃 중에 다시 눌러도 두 번 하지 않는다 (reduce 가 이미 상태를 바꾸기 전에 본다)
        val signingOut = mutableState.value.signingOut
        mutableState.update { SettingsReducer.reduce(it, intent) }
        when (intent) {
            is SettingsIntent.TurnSounds,
            is SettingsIntent.TurnHaptics,
            is SettingsIntent.TurnDaylight,
            is SettingsIntent.TurnAnalytics,
            is SettingsIntent.TurnDiaryLock,
            is SettingsIntent.TurnDiaryReminder,
            is SettingsIntent.ChangeDiaryReminderTime,
            -> savePreference(intent)
            SettingsIntent.ToggleDiaryLock -> effects.trySend(SettingsSideEffect.ConfirmOwner)
            SettingsIntent.SignIn -> effects.trySend(SettingsSideEffect.OpenSignIn)
            SettingsIntent.ConfirmSignOut -> if (!signingOut) signOut()
            SettingsIntent.DeleteAccount -> if (!signingOut) effects.trySend(SettingsSideEffect.OpenDeleteAccount)
            SettingsIntent.OpenSubscription -> effects.trySend(subscriptionEffect())
            SettingsIntent.OpenPrivacyPolicy,
            SettingsIntent.OpenTerms,
            SettingsIntent.OpenLicenses,
            SettingsIntent.ContactUs,
            -> effects.trySend(aboutEffect(intent))
            SettingsIntent.SignOut,
            SettingsIntent.CancelSignOut,
            -> Unit
        }
    }

    /** 스위치와 알림 시각을 저장한다. 위 일곱 가지만 여기로 온다. */
    private fun savePreference(intent: SettingsIntent) {
        when (intent) {
            is SettingsIntent.TurnSounds -> viewModelScope.launch { settingsRepository.setSoundsEnabled(intent.on) }
            is SettingsIntent.TurnHaptics -> viewModelScope.launch { settingsRepository.setHapticsEnabled(intent.on) }
            is SettingsIntent.TurnDaylight -> viewModelScope.launch { settingsRepository.setDaylight(intent.on) }
            is SettingsIntent.TurnAnalytics -> analytics.setEnabled(intent.on)
            is SettingsIntent.TurnDiaryLock -> viewModelScope.launch { settingsRepository.setDiaryLock(intent.on) }
            is SettingsIntent.TurnDiaryReminder, is SettingsIntent.ChangeDiaryReminderTime -> {
                val reminder = mutableState.value.diaryReminder
                viewModelScope.launch { settingsRepository.setDiaryReminder(reminder) }
            }
            else -> Unit
        }
    }

    /** 하단의 정보 줄(처리방침·약관·라이선스·문의)을 눌렀을 때 할 일. 위 네 가지만 여기로 온다. */
    private fun aboutEffect(intent: SettingsIntent): SettingsSideEffect = when (intent) {
        SettingsIntent.OpenPrivacyPolicy -> SettingsSideEffect.OpenLink(AppLinks.PRIVACY_POLICY)
        SettingsIntent.OpenTerms -> SettingsSideEffect.OpenLink(AppLinks.TERMS)
        SettingsIntent.OpenLicenses -> SettingsSideEffect.OpenLicenses
        else -> SettingsSideEffect.WriteEmail(AppLinks.CONTACT_EMAIL)
    }

    private fun subscriptionEffect(): SettingsSideEffect = when {
        mutableState.value.account !is Account.SignedIn -> SettingsSideEffect.OpenSignIn
        mutableState.value.subscription is SubscriptionStatus.Active ->
            SettingsSideEffect.OpenLink(AppLinks.MANAGE_SUBSCRIPTIONS)
        else -> SettingsSideEffect.OpenPaywall
    }

    private fun signOut() {
        viewModelScope.launch {
            try {
                // 로그아웃하는 사이 설정을 떠나도 끝까지 하고, 끝났다고 알린다
                withContext(NonCancellable) {
                    val kept = accountRepository.signOut() == SignOutResult.SIGNED_OUT_KEEPING
                    notices.post(if (kept) AppNotice.SignedOutKeeping else AppNotice.SignedOut)
                }
            } finally {
                mutableState.update(SettingsReducer::signOutFinished)
            }
        }
    }
}
