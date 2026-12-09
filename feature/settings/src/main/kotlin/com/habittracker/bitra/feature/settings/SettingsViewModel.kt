package com.habittracker.bitra.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habittracker.bitra.core.data.repository.AccountRepository
import com.habittracker.bitra.core.data.repository.SettingsRepository
import com.habittracker.bitra.core.data.repository.SignOutResult
import com.habittracker.bitra.core.data.repository.SubscriptionStore
import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.domain.SubscriptionStatus
import com.habittracker.bitra.core.model.AppLinks
import dagger.hilt.android.lifecycle.HiltViewModel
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
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val accountRepository: AccountRepository,
    private val subscriptionStore: SubscriptionStore,
) : ViewModel() {

    private val mutableState = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = mutableState.asStateFlow()

    private val effects = Channel<SettingsSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<SettingsSideEffect> = effects.receiveAsFlow()

    init {
        settingsRepository.feedback
            .onEach { feedback -> mutableState.update { SettingsReducer.withFeedback(it, feedback) } }
            .launchIn(viewModelScope)
        accountRepository.account
            .onEach { account -> mutableState.update { SettingsReducer.withAccount(it, account) } }
            .launchIn(viewModelScope)
        subscriptionStore.status
            .onEach { status -> mutableState.update { SettingsReducer.withSubscription(it, status) } }
            .launchIn(viewModelScope)
        // 설정을 열 때마다 서버에 다시 확인한다 (다른 기기에서 해지·갱신했을 수 있다)
        viewModelScope.launch { subscriptionStore.refresh() }
    }

    fun onIntent(intent: SettingsIntent) {
        // 로그아웃 중에 다시 눌러도 두 번 하지 않는다 (reduce 가 이미 상태를 바꾸기 전에 본다)
        val signingOut = mutableState.value.signingOut
        mutableState.update { SettingsReducer.reduce(it, intent) }
        when (intent) {
            is SettingsIntent.TurnSounds -> viewModelScope.launch { settingsRepository.setSoundsEnabled(intent.on) }
            is SettingsIntent.TurnHaptics -> viewModelScope.launch { settingsRepository.setHapticsEnabled(intent.on) }
            SettingsIntent.SignIn -> effects.trySend(SettingsSideEffect.OpenSignIn)
            SettingsIntent.ConfirmSignOut -> if (!signingOut) signOut()
            SettingsIntent.DeleteAccount -> if (!signingOut) effects.trySend(SettingsSideEffect.OpenDeleteAccount)
            SettingsIntent.OpenSubscription -> effects.trySend(subscriptionEffect())
            SettingsIntent.OpenPrivacyPolicy -> effects.trySend(SettingsSideEffect.OpenLink(AppLinks.PRIVACY_POLICY))
            SettingsIntent.OpenTerms -> effects.trySend(SettingsSideEffect.OpenLink(AppLinks.TERMS))
            SettingsIntent.OpenLicenses -> effects.trySend(SettingsSideEffect.OpenLicenses)
            SettingsIntent.ContactUs -> effects.trySend(SettingsSideEffect.WriteEmail(AppLinks.CONTACT_EMAIL))
            SettingsIntent.SignOut, SettingsIntent.CancelSignOut -> Unit
        }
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
                if (accountRepository.signOut() == SignOutResult.NOT_BACKED_UP) {
                    effects.send(SettingsSideEffect.SignOutBlockedNotBackedUp)
                }
            } finally {
                mutableState.update { SettingsReducer.signOutFinished(it) }
            }
        }
    }
}
