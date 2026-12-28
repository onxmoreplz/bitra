package com.habittracker.bitra.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habittracker.bitra.core.data.network.NetworkStatus
import com.habittracker.bitra.core.data.notice.AppNotice
import com.habittracker.bitra.core.data.notice.AppNotices
import com.habittracker.bitra.core.data.repository.AccountRepository
import com.habittracker.bitra.core.data.repository.GoogleCredentialRequester
import com.habittracker.bitra.core.data.repository.SignInResult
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
class SignInViewModel @Inject constructor(
    private val accountRepository: AccountRepository,
    /** 화면(Route)이 계정 선택 창을 띄울 때 쓴다. ViewModel은 Activity를 들지 않는다. */
    val googleAccountPicker: GoogleCredentialRequester,
    private val notices: AppNotices,
    network: NetworkStatus,
) : ViewModel() {

    private val mutableState = MutableStateFlow(SignInState())
    val state: StateFlow<SignInState> = mutableState.asStateFlow()

    private val effects = Channel<SignInSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<SignInSideEffect> = effects.receiveAsFlow()

    init {
        network.offline
            .onEach { offline -> mutableState.update { it.copy(offline = offline, failed = it.failed && !offline) } }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: SignInIntent) {
        if (intent == SignInIntent.ContinueWithGoogle && (state.value.isSigningIn || state.value.offline)) return
        mutableState.update { SignInReducer.reduce(it, intent) }
        when (intent) {
            SignInIntent.ContinueWithGoogle -> effects.trySend(SignInSideEffect.OpenGoogleAccountPicker)
            is SignInIntent.PickGoogleAccount -> viewModelScope.launch {
                val result = accountRepository.signIn(intent.credential)
                val succeeded = result == SignInResult.SIGNED_IN
                mutableState.update { SignInReducer.signInFinished(it, succeeded) }
                if (succeeded) {
                    // 시트가 닫히면 아래 화면은 그대로라, 로그인됐는지 말로 알린다
                    notices.post(AppNotice.SignedIn(intent.credential.displayName?.takeIf { it.isNotBlank() }))
                    effects.send(SignInSideEffect.Close)
                }
            }
            SignInIntent.Dismiss -> effects.trySend(SignInSideEffect.Close)
            SignInIntent.OpenTerms -> effects.trySend(SignInSideEffect.OpenLink(AppLinks.TERMS))
            SignInIntent.OpenPrivacyPolicy -> effects.trySend(SignInSideEffect.OpenLink(AppLinks.PRIVACY_POLICY))
            SignInIntent.CloseGoogleAccountPicker, SignInIntent.FailGoogleAccountPicker -> Unit
        }
    }
}
