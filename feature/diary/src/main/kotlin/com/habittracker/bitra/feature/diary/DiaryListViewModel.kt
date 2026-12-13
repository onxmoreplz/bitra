package com.habittracker.bitra.feature.diary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habittracker.bitra.core.data.repository.DiaryGoalRepository
import com.habittracker.bitra.core.data.repository.DiaryRepository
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
import javax.inject.Inject

@HiltViewModel
class DiaryListViewModel @Inject constructor(
    private val repository: DiaryRepository,
    private val goalRepository: DiaryGoalRepository,
) : ViewModel() {

    private val mutableState = MutableStateFlow(DiaryListState())
    val state: StateFlow<DiaryListState> = mutableState.asStateFlow()

    private val effects = Channel<DiaryListSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<DiaryListSideEffect> = effects.receiveAsFlow()

    init {
        repository.observeEntries()
            .onEach { entries ->
                mutableState.update { DiaryListReducer.withEntries(it, repository.today(), entries) }
            }
            .launchIn(viewModelScope)
        goalRepository.observe()
            .onEach { goals -> mutableState.update { DiaryListReducer.withGoals(it, goals) } }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: DiaryListIntent) {
        when (intent) {
            DiaryListIntent.OpenToday -> effects.trySend(DiaryListSideEffect.NavigateToEntry(repository.today()))
            DiaryListIntent.OpenSelected -> mutableState.value.let { state ->
                // 쓸 수 있는 오늘이거나 글이 있는 날만 열린다 (빈 지난 날·오지 않은 날은 열 것이 없다)
                state.selected
                    ?.takeIf { it == state.today || state.entryOn(it) != null }
                    ?.let { effects.trySend(DiaryListSideEffect.NavigateToEntry(it)) }
            }
            DiaryListIntent.SaveGoal -> {
                saveGoal()
                mutableState.update { DiaryListReducer.reduce(it, intent) }
            }
            else -> mutableState.update { DiaryListReducer.reduce(it, intent) }
        }
    }

    private fun saveGoal() {
        val edit = mutableState.value.goalEdit ?: return
        when (edit.kind) {
            GoalKind.Lifetime -> goalRepository.setLifetime(edit.text)
            GoalKind.Monthly -> goalRepository.setMonthly(edit.month, edit.text)
        }
    }
}
