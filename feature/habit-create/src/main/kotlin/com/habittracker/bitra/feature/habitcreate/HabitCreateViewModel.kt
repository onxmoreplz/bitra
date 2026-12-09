package com.habittracker.bitra.feature.habitcreate

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habittracker.bitra.core.data.repository.AccountRepository
import com.habittracker.bitra.core.data.repository.CreateHabitResult
import com.habittracker.bitra.core.data.repository.CreateSharedJarResult
import com.habittracker.bitra.core.data.repository.HabitDraft
import com.habittracker.bitra.core.data.repository.HabitRepository
import com.habittracker.bitra.core.data.repository.ReminderRepository
import com.habittracker.bitra.core.data.repository.SharedJarRepository
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.domain.HabitCreation
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadStyle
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
class HabitCreateViewModel @Inject constructor(
    private val habitRepository: HabitRepository,
    private val sharedJarRepository: SharedJarRepository,
    private val reminderRepository: ReminderRepository,
    accountRepository: AccountRepository,
    timeSource: TimeSource,
) : ViewModel() {

    private val mutableState = MutableStateFlow(HabitCreateReducer.startedOn(HabitCreateState(), timeSource.today()))
    val state: StateFlow<HabitCreateState> = mutableState.asStateFlow()

    private val sideEffects = Channel<HabitCreateSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<HabitCreateSideEffect> = sideEffects.receiveAsFlow()

    init {
        accountRepository.account
            .onEach { account ->
                mutableState.update { HabitCreateReducer.withSignedIn(it, account is Account.SignedIn) }
            }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: HabitCreateIntent) {
        val before = mutableState.value
        mutableState.update { HabitCreateReducer.reduce(it, intent) }
        when {
            intent == HabitCreateIntent.Submit && !before.isSaving && mutableState.value.isSaving ->
                save(mutableState.value)
            // 함께 채우는 병은 서버에 두므로, 로그인하지 않았으면 켜지 않고 로그인 시트를 연다
            intent is HabitCreateIntent.TurnFillTogether && intent.on && !before.signedIn ->
                viewModelScope.launch { sideEffects.send(HabitCreateSideEffect.ShowSignInRequired) }
        }
    }

    private fun save(state: HabitCreateState) = viewModelScope.launch {
        val draft = HabitDraft(
            title = state.title,
            subtitle = null,
            startDate = requireNotNull(state.startDate),
            beadStyle = state.beadStyle,
            jarSize = state.jarSize,
            dailyLimit = requireNotNull(state.dailyLimit),
        )
        val effect = if (state.fillTogether) createShared(draft, state) else createPersonal(draft, state)
        mutableState.update(HabitCreateReducer::saveFinished)
        sideEffects.send(effect)
    }

    private suspend fun createPersonal(draft: HabitDraft, state: HabitCreateState): HabitCreateSideEffect =
        when (val result = habitRepository.createHabit(draft)) {
            is CreateHabitResult.Created -> {
                // 알림은 켰을 때만 저장한다 (저장된 설정이 없으면 꺼짐)
                if (state.reminder.enabled) reminderRepository.set(result.habit.id, state.reminder)
                HabitCreateSideEffect.NavigateToDetail(result.habit.id)
            }
            is CreateHabitResult.Blocked -> when (result.reason) {
                HabitCreation.NeedsUpgrade -> HabitCreateSideEffect.ShowUpgradeRequired
                else -> HabitCreateSideEffect.ShowSignInRequired
            }
        }

    private suspend fun createShared(draft: HabitDraft, state: HabitCreateState): HabitCreateSideEffect {
        val color = if (state.beadStyle == BeadStyle.WHITE) BeadColor.WHITE else BeadColor.WOOD
        return when (val result = sharedJarRepository.createJar(draft, color)) {
            is CreateSharedJarResult.Created -> {
                if (state.reminder.enabled) reminderRepository.set(result.habit.id, state.reminder)
                HabitCreateSideEffect.NavigateToDetail(result.habit.id, openInvite = true)
            }
            CreateSharedJarResult.NeedsSignIn -> HabitCreateSideEffect.ShowSignInRequired
            CreateSharedJarResult.NeedsUpgrade -> HabitCreateSideEffect.ShowUpgradeRequired
            CreateSharedJarResult.Failed -> HabitCreateSideEffect.ShowCreateFailed
        }
    }
}
