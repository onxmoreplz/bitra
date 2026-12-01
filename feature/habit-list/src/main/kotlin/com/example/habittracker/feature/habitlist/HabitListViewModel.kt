package com.example.habittracker.feature.habitlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.habittracker.core.data.repository.BeadRepository
import com.example.habittracker.core.data.repository.HabitRepository
import com.example.habittracker.core.domain.HabitCreation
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
) : ViewModel() {

    private val mutableState = MutableStateFlow(HabitListState())
    val state: StateFlow<HabitListState> = mutableState.asStateFlow()

    private val sideEffects = Channel<HabitListSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<HabitListSideEffect> = sideEffects.receiveAsFlow()

    init {
        combine(habitRepository.observeHabits(), beadRepository.observeActiveCounts()) { habits, counts ->
            mutableState.update { HabitListReducer.reduce(it, habits, counts) }
        }.launchIn(viewModelScope)
    }

    fun onIntent(intent: HabitListIntent) {
        when (intent) {
            is HabitListIntent.OpenHabit -> sideEffects.trySend(HabitListSideEffect.NavigateToDetail(intent.habitId))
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
