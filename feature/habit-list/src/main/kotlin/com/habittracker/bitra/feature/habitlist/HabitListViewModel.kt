package com.habittracker.bitra.feature.habitlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habittracker.bitra.core.data.repository.BeadRepository
import com.habittracker.bitra.core.data.repository.HabitRepository
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.domain.HabitCreation
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HabitListViewModel @Inject constructor(
    private val habitRepository: HabitRepository,
    beadRepository: BeadRepository,
    timeSource: TimeSource,
) : ViewModel() {

    private val mutableState = MutableStateFlow(HabitListState())
    val state: StateFlow<HabitListState> = mutableState.asStateFlow()

    private val sideEffects = Channel<HabitListSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<HabitListSideEffect> = sideEffects.receiveAsFlow()

    init {
        // 자정을 넘겨 화면을 켜 두면 "오늘"이 갱신되지 않는다. 화면에 다시 들어오면 새로 만든다
        val today = timeSource.today()
        val startOfToday = today.atStartOfDay(timeSource.zone()).toInstant()
        combine(
            habitRepository.observeHabits(),
            beadRepository.observeActiveCounts(),
            beadRepository.observeActiveCountsSince(startOfToday),
        ) { habits, counts, todayCounts ->
            mutableState.update { HabitListReducer.reduce(it, habits, counts, todayCounts, today) }
        }.launchIn(viewModelScope)
    }

    fun onIntent(intent: HabitListIntent) {
        when (intent) {
            is HabitListIntent.OpenHabit -> sideEffects.trySend(HabitListSideEffect.NavigateToDetail(intent.habitId))
            HabitListIntent.OpenSettings -> sideEffects.trySend(HabitListSideEffect.NavigateToSettings)
            HabitListIntent.JoinWithCode -> sideEffects.trySend(HabitListSideEffect.NavigateToJoin)
            HabitListIntent.CreateHabit -> viewModelScope.launch {
                val effect = when (habitRepository.checkCreate()) {
                    HabitCreation.Allowed -> HabitListSideEffect.NavigateToCreate
                    HabitCreation.NeedsSignIn -> HabitListSideEffect.ShowSignInRequired
                    HabitCreation.NeedsUpgrade -> HabitListSideEffect.ShowUpgradeRequired
                }
                sideEffects.send(effect)
            }
        }
    }
}
