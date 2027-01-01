package com.habittracker.bitra.feature.diary

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habittracker.bitra.core.data.analytics.AnalyticsTracker
import com.habittracker.bitra.core.data.repository.DiaryRepository
import com.habittracker.bitra.core.domain.AnalyticsEvent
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
import java.time.LocalDate
import javax.inject.Inject

/**
 * 글 한 편 화면. 쓰는 동안은 잠깐 멈추면 저장하고(자동 저장), 화면을 떠날 때는 [DiaryEditorIntent.Flush] 로 바로 저장한다.
 * 저장된 글은 펼 때 한 번만 읽는다: 쓰는 도중에 저장소의 값이 화면의 글을 덮어쓰지 않게 하려는 것이다.
 * 이미 쓴 글을 모두 지운 것은 자동 저장하지 않는다. 실수로 지운 하루가 앱을 끄는 순간 사라지지 않게, 묻는 창에서 확인해야 지운다.
 */
@HiltViewModel
class DiaryEditorViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val repository: DiaryRepository,
    private val analytics: AnalyticsTracker,
) : ViewModel() {

    private val mutableState = MutableStateFlow(
        DiaryEditorState(
            date = DiaryEntry.dateOf(savedStateHandle.get<String>(DATE_ARG).orEmpty()) ?: repository.today(),
        ),
    )
    val state: StateFlow<DiaryEditorState> = mutableState.asStateFlow()

    private val effects = Channel<DiaryEditorSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<DiaryEditorSideEffect> = effects.receiveAsFlow()

    private var pendingSave: Job? = null
    private var lastSave: Job? = null
    private var opening: Job? = null
    private var countedSave = false

    init {
        openEntry(mutableState.value.date)
    }

    fun onIntent(intent: DiaryEditorIntent) {
        val before = mutableState.value
        mutableState.update { DiaryEditorReducer.reduce(it, intent) }
        when (intent) {
            is DiaryEditorIntent.ChangeText -> if (mutableState.value != before) scheduleSave()
            DiaryEditorIntent.Leave -> if (!before.asksBeforeFinishing) {
                flush(erase = false)
                effects.trySend(DiaryEditorSideEffect.Close)
            }
            DiaryEditorIntent.Confirm -> {
                flush(erase = true)
                if (before.question == DiaryQuestion.EraseAndClose) effects.trySend(DiaryEditorSideEffect.Close)
            }
            DiaryEditorIntent.Finish, DiaryEditorIntent.Flush -> flush(erase = false)
            DiaryEditorIntent.TurnToOlder -> if (!before.isEditing) before.older?.let(::openEntry)
            DiaryEditorIntent.TurnToNewer -> if (!before.isEditing) before.newer?.let(::openEntry)
            DiaryEditorIntent.StartEditing, DiaryEditorIntent.AskRevert, DiaryEditorIntent.KeepWriting -> Unit
        }
    }

    /** [date] 의 글을 편다. 다 읽을 때까지 앞의 글을 그대로 보인다. */
    private fun openEntry(date: LocalDate) {
        opening?.cancel()
        opening = viewModelScope.launch {
            // 방금 고친 글이 저장된 뒤에 읽는다
            lastSave?.join()
            val entries = repository.observeEntries().first()
            // 앱이 꺼졌다 살아나도 보던 글로 돌아온다
            savedStateHandle[DATE_ARG] = date.toString()
            mutableState.value = DiaryEditorReducer.opened(date, entries, repository.today())
        }
    }

    private fun scheduleSave() {
        pendingSave?.cancel()
        pendingSave = viewModelScope.launch {
            delay(AUTOSAVE_DELAY_MILLIS)
            save(erase = false)
        }
    }

    private fun flush(erase: Boolean) {
        pendingSave?.cancel()
        // 화면을 닫는 중이라 viewModelScope 가 곧 끝난다: 저장은 끝까지 한다
        lastSave = viewModelScope.launch(NonCancellable) { save(erase) }
    }

    /** [erase] 가 아니면 쓴 글을 모두 지운 상태는 저장하지 않는다. */
    private suspend fun save(erase: Boolean) {
        val current = mutableState.value
        if (!current.canEdit || current.saved) return
        if (current.isErased && !erase) return
        withContext(NonCancellable) { repository.save(current.date, current.text) }
        mutableState.update { DiaryEditorReducer.withSaved(it, current.date, current.text) }
        // 자동 저장이 글을 쓰는 동안 여러 번 돌아 한 번만 센다
        if (!countedSave && current.text.isNotBlank()) {
            countedSave = true
            analytics.log(AnalyticsEvent.DiarySaved)
        }
    }

    private companion object {
        const val AUTOSAVE_DELAY_MILLIS = 700L
    }
}
