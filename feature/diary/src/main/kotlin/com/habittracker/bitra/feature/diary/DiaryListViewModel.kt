package com.habittracker.bitra.feature.diary

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habittracker.bitra.core.data.repository.DiaryGoalRepository
import com.habittracker.bitra.core.data.repository.DiaryRepository
import com.habittracker.bitra.core.model.DiaryEntry
import com.habittracker.bitra.core.model.DiaryHalf
import com.habittracker.bitra.feature.diary.navigation.BOOK_ARG
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update

@HiltViewModel
class DiaryListViewModel @Inject constructor(
    private val repository: DiaryRepository,
    private val goalRepository: DiaryGoalRepository,
    private val lock: DiaryLockSession,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    /** 보관함에서 꺼낸 권. 선반의 지금 다이어리면 null. */
    private val shelvedBook: DiaryHalf? = savedStateHandle.get<Int>(BOOK_ARG)?.let(DiaryHalf::fromKey)

    private val mutableState =
        MutableStateFlow(DiaryListState(book = shelvedBook, isShelved = shelvedBook != null))
    val state: StateFlow<DiaryListState> = mutableState.asStateFlow()

    private val effects = Channel<DiaryListSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<DiaryListSideEffect> = effects.receiveAsFlow()

    init {
        repository.observeEntries()
            .onEach { entries ->
                mutableState.update {
                    DiaryListReducer.withEntries(it, repository.today(), repository.time(), entries)
                        .copy(zone = repository.zone())
                }
            }
            .launchIn(viewModelScope)
        goalRepository.observe()
            .onEach { goals -> mutableState.update { DiaryListReducer.withGoals(it, goals) } }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: DiaryListIntent) {
        when (intent) {
            DiaryListIntent.OpenSelected -> mutableState.value.let { state ->
                // 쓸 수 있는 날(시작일~오늘)이거나 글이 있는 날만 열린다
                val today = state.today
                state.selected
                    ?.takeIf { (today != null && DiaryEntry.canEdit(it, today)) || state.entryOn(it) != null }
                    ?.let { effects.trySend(DiaryListSideEffect.NavigateToEntry(it)) }
            }
            DiaryListIntent.OpenFeed -> effects.trySend(DiaryListSideEffect.NavigateToFeed(shelvedBook))
            DiaryListIntent.Return ->
                mutableState.update { DiaryListReducer.returned(it, repository.today(), repository.time()) }
            DiaryListIntent.SaveGoal -> {
                saveGoal()
                mutableState.update { DiaryListReducer.reduce(it, intent) }
            }
            else -> mutableState.update { DiaryListReducer.reduce(it, intent) }
        }
    }

    /** 다이어리에서 나갔다 (글 화면과 모아보기는 이 화면 위에 열려 여기로 오지 않는다). 다음에 열 때 다시 묻는다. */
    override fun onCleared() = lock.lock()

    private fun saveGoal() {
        val edit = mutableState.value.goalEdit ?: return
        goalRepository.setMonthly(edit.month, edit.text)
    }
}
