package com.habittracker.bitra.feature.diary

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habittracker.bitra.core.data.repository.DiaryRepository
import com.habittracker.bitra.core.model.DiaryEntry
import com.habittracker.bitra.feature.diary.navigation.DATE_ARG
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * 글 한 편 화면. 쓰는 동안은 잠깐 멈추면 저장하고(자동 저장), 화면을 떠날 때는 [DiaryEditorIntent.Flush] 로 바로 저장한다.
 * 저장된 글은 처음에 한 번만 읽는다: 쓰는 도중에 저장소의 값이 화면의 글을 덮어쓰지 않게 하려는 것이다.
 */
@HiltViewModel
class DiaryEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: DiaryRepository,
) : ViewModel() {

    private val date = DiaryEntry.dateOf(savedStateHandle.get<String>(DATE_ARG).orEmpty()) ?: repository.today()

    private val mutableState = MutableStateFlow(DiaryEditorState(date = date))
    val state: StateFlow<DiaryEditorState> = mutableState.asStateFlow()

    private val effects = Channel<DiaryEditorSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<DiaryEditorSideEffect> = effects.receiveAsFlow()

    private var pendingSave: Job? = null

    init {
        viewModelScope.launch {
            val entry = repository.observe(date).first()
            mutableState.update { DiaryEditorReducer.loaded(it, entry, repository.today()) }
        }
    }

    fun onIntent(intent: DiaryEditorIntent) {
        val before = mutableState.value
        mutableState.update { DiaryEditorReducer.reduce(it, intent) }
        when (intent) {
            is DiaryEditorIntent.ChangeText -> if (mutableState.value != before) scheduleSave()
            DiaryEditorIntent.Leave -> if (!before.hasChanges) effects.trySend(DiaryEditorSideEffect.Close)
            DiaryEditorIntent.ConfirmFinish -> {
                flush()
                if (before.finish == FinishRequest.Close) effects.trySend(DiaryEditorSideEffect.Close)
            }
            DiaryEditorIntent.Flush -> flush()
            DiaryEditorIntent.StartEditing, DiaryEditorIntent.Finish, DiaryEditorIntent.KeepWriting -> Unit
        }
    }

    private fun scheduleSave() {
        pendingSave?.cancel()
        pendingSave = viewModelScope.launch {
            delay(AUTOSAVE_DELAY_MILLIS)
            save()
        }
    }

    private fun flush() {
        pendingSave?.cancel()
        // 화면을 닫는 중이라 viewModelScope 가 곧 끝난다: 저장은 끝까지 한다
        viewModelScope.launch(NonCancellable) { save() }
    }

    private suspend fun save() {
        val current = mutableState.value
        if (!current.canEdit || current.saved) return
        withContext(NonCancellable) { repository.save(date, current.text) }
        mutableState.update { DiaryEditorReducer.withSaved(it, current.text) }
    }

    private companion object {
        const val AUTOSAVE_DELAY_MILLIS = 700L
    }
}
