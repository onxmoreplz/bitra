package com.habittracker.bitra.feature.habitcreate

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habittracker.bitra.core.data.repository.CreateHabitResult
import com.habittracker.bitra.core.data.repository.HabitDraft
import com.habittracker.bitra.core.data.repository.HabitRepository
import com.habittracker.bitra.core.data.repository.ReminderRepository
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.domain.HabitCreation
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
class HabitCreateViewModel @Inject constructor(
    private val habitRepository: HabitRepository,
    private val reminderRepository: ReminderRepository,
    timeSource: TimeSource,
) : ViewModel() {

    private val mutableState = MutableStateFlow(HabitCreateReducer.startedOn(HabitCreateState(), timeSource.today()))
    val state: StateFlow<HabitCreateState> = mutableState.asStateFlow()

    private val sideEffects = Channel<HabitCreateSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<HabitCreateSideEffect> = sideEffects.receiveAsFlow()

    fun onIntent(intent: HabitCreateIntent) {
        val before = mutableState.value
        mutableState.update { HabitCreateReducer.reduce(it, intent) }
        if (intent == HabitCreateIntent.Submit && !before.isSaving && mutableState.value.isSaving) {
            save(mutableState.value)
        }
    }

    private fun save(state: HabitCreateState) = viewModelScope.launch {
        val draft = HabitDraft(
            title = state.title,
            subtitle = null,
            startDate = requireNotNull(state.startDate),
            beadStyle = state.beadStyle,
            jarSize = state.jarSize,
            dailyLimit = state.dailyLimit,
        )
        val effect = when (val result = habitRepository.createHabit(draft)) {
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
        mutableState.update(HabitCreateReducer::saveFinished)
        sideEffects.send(effect)
    }
}
