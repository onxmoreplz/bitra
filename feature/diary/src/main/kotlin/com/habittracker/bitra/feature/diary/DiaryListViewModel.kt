package com.habittracker.bitra.feature.diary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
    }

    fun onIntent(intent: DiaryListIntent) {
        when (intent) {
            DiaryListIntent.OpenToday -> effects.trySend(DiaryListSideEffect.NavigateToEntry(repository.today()))
            is DiaryListIntent.OpenEntry -> effects.trySend(DiaryListSideEffect.NavigateToEntry(intent.date))
        }
    }
}
