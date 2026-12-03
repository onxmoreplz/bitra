package com.habittracker.bitra.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habittracker.bitra.core.data.repository.AccountRepository
import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.model.AppLinks
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DeleteAccountViewModel @Inject constructor(
    private val accountRepository: AccountRepository,
) : ViewModel() {

    // 지운 뒤에는 계정이 비로그인으로 바뀌므로, 화면에 쓸 이메일은 처음 열 때 한 번만 읽는다
    private val mutableState = MutableStateFlow(
        DeleteAccountState(email = (accountRepository.account.value as? Account.SignedIn)?.email),
    )
    val state: StateFlow<DeleteAccountState> = mutableState.asStateFlow()

    private val effects = Channel<DeleteAccountSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<DeleteAccountSideEffect> = effects.receiveAsFlow()

    fun onIntent(intent: DeleteAccountIntent) {
        if (state.value.isDeleting) return
        mutableState.update { DeleteAccountReducer.reduce(it, intent) }
        when (intent) {
            DeleteAccountIntent.ConfirmDelete -> viewModelScope.launch {
                val result = accountRepository.deleteAccount()
                mutableState.update { DeleteAccountReducer.deleteFinished(it, result) }
            }
            DeleteAccountIntent.Cancel -> effects.trySend(DeleteAccountSideEffect.Close)
            DeleteAccountIntent.StartNewJar -> effects.trySend(DeleteAccountSideEffect.OpenNewJar)
            DeleteAccountIntent.OpenWebDeletion ->
                effects.trySend(DeleteAccountSideEffect.OpenLink(AppLinks.ACCOUNT_DELETION))
        }
    }
}
