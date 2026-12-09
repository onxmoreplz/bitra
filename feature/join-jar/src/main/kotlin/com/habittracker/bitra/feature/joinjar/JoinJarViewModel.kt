package com.habittracker.bitra.feature.joinjar

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habittracker.bitra.core.data.repository.AccountRepository
import com.habittracker.bitra.core.data.repository.JoinResult
import com.habittracker.bitra.core.data.repository.SharedJarRepository
import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.feature.joinjar.navigation.INVITE_CODE_ARG
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class JoinJarViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val sharedJars: SharedJarRepository,
    accountRepository: AccountRepository,
) : ViewModel() {

    private val mutableState = MutableStateFlow(
        JoinJarReducer.openedWith(JoinJarState(), savedStateHandle.get<String>(INVITE_CODE_ARG)),
    )
    val state: StateFlow<JoinJarState> = mutableState.asStateFlow()

    private val sideEffects = Channel<JoinJarSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<JoinJarSideEffect> = sideEffects.receiveAsFlow()

    init {
        if (mutableState.value.step == JoinStep.Checking) check()
        // 로그인 시트에서 로그인하고 돌아오면 기다리던 확인을 이어 간다
        accountRepository.account
            .map { it is Account.SignedIn }
            .distinctUntilChanged()
            .filter { it }
            .onEach {
                val before = mutableState.value
                mutableState.update(JoinJarReducer::signedIn)
                if (before.step == JoinStep.NeedsSignIn) check()
            }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: JoinJarIntent) {
        val before = mutableState.value
        mutableState.update { JoinJarReducer.reduce(it, intent) }
        val after = mutableState.value
        when (intent) {
            JoinJarIntent.SubmitCode -> if (after.step == JoinStep.Checking && before.step != after.step) check()
            JoinJarIntent.Join -> (after.step as? JoinStep.Joining)?.takeIf { before.step is JoinStep.Ready }
                ?.let { join(it) }
            JoinJarIntent.SignIn -> send(JoinJarSideEffect.RequireSignIn)
            JoinJarIntent.NotNow -> send(JoinJarSideEffect.Close)
            JoinJarIntent.ResolveProblem -> resolve(before, after)
            is JoinJarIntent.TypeCode -> Unit
        }
    }

    private fun resolve(before: JoinJarState, after: JoinJarState) {
        val problem = before.step as? JoinStep.Problem ?: return
        when (problem.kind) {
            JoinProblem.OFFLINE -> if (after.step == JoinStep.Checking) check()
            JoinProblem.ALREADY_MINE -> problem.jarId?.let { send(JoinJarSideEffect.OpenJar(it)) }
            JoinProblem.FULL, JoinProblem.LIMIT -> send(JoinJarSideEffect.Close)
            JoinProblem.NOT_FOUND, JoinProblem.EXPIRED, JoinProblem.USED -> Unit
        }
    }

    private fun check() = viewModelScope.launch {
        val lookup = sharedJars.lookUpInvite(mutableState.value.code)
        mutableState.update { JoinJarReducer.withLookup(it, lookup) }
        if (mutableState.value.step == JoinStep.NeedsSignIn) sideEffects.send(JoinJarSideEffect.RequireSignIn)
    }

    private fun join(joining: JoinStep.Joining) = viewModelScope.launch {
        val result = sharedJars.join(joining.preview)
        mutableState.update { JoinJarReducer.withJoinResult(it, result) }
        if (result is JoinResult.Joined) sideEffects.send(JoinJarSideEffect.OpenJar(result.jarId))
    }

    private fun send(effect: JoinJarSideEffect) {
        viewModelScope.launch { sideEffects.send(effect) }
    }
}
