package com.habittracker.bitra.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habittracker.bitra.core.data.network.NetworkStatus
import com.habittracker.bitra.core.data.repository.AccountRepository
import com.habittracker.bitra.core.data.repository.GoogleCredentialRequester
import com.habittracker.bitra.core.domain.Account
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
class DeleteAccountViewModel @Inject constructor(
    private val accountRepository: AccountRepository,
    /** 화면(Route)이 본인 확인 창을 띄울 때 쓴다. ViewModel은 Activity를 들지 않는다. */
    val googleAccountPicker: GoogleCredentialRequester,
    network: NetworkStatus,
) : ViewModel() {

    // 지운 뒤에는 계정이 비로그인으로 바뀌므로, 화면에 쓸 이메일은 처음 열 때 한 번만 읽는다
    private val mutableState = MutableStateFlow(
        DeleteAccountState(email = (accountRepository.account.value as? Account.SignedIn)?.email),
    )
    val state: StateFlow<DeleteAccountState> = mutableState.asStateFlow()

    private val effects = Channel<DeleteAccountSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<DeleteAccountSideEffect> = effects.receiveAsFlow()

    init {
        network.offline
            .onEach { offline -> mutableState.update { it.copy(offline = offline) } }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: DeleteAccountIntent) {
        // 지우는 중에는 버튼 입력을 무시한다. 본인 확인 창의 결과만 받는다
        if (state.value.isDeleting && !intent.isPickerResult()) return
        if (state.value.offline && intent == DeleteAccountIntent.ConfirmDelete) return
        mutableState.update { DeleteAccountReducer.reduce(it, intent) }
        when (intent) {
            DeleteAccountIntent.ConfirmDelete -> effects.trySend(DeleteAccountSideEffect.OpenGoogleAccountPicker)
            is DeleteAccountIntent.PickGoogleAccount -> viewModelScope.launch {
                val result = accountRepository.deleteAccount(intent.credential)
                mutableState.update { DeleteAccountReducer.deleteFinished(it, result) }
            }
            DeleteAccountIntent.CloseGoogleAccountPicker, DeleteAccountIntent.FailGoogleAccountPicker -> Unit
            DeleteAccountIntent.Cancel -> effects.trySend(DeleteAccountSideEffect.Close)
            DeleteAccountIntent.StartNewJar -> effects.trySend(DeleteAccountSideEffect.OpenNewJar)
            DeleteAccountIntent.OpenWebDeletion ->
                effects.trySend(DeleteAccountSideEffect.OpenLink(AppLinks.ACCOUNT_DELETION))
        }
    }

    private fun DeleteAccountIntent.isPickerResult(): Boolean = this is DeleteAccountIntent.PickGoogleAccount ||
        this == DeleteAccountIntent.CloseGoogleAccountPicker ||
        this == DeleteAccountIntent.FailGoogleAccountPicker
}
