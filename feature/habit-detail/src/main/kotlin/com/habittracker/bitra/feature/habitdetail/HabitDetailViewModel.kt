package com.habittracker.bitra.feature.habitdetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habittracker.bitra.core.data.repository.BeadRepository
import com.habittracker.bitra.core.data.repository.HabitEdit
import com.habittracker.bitra.core.data.repository.HabitRepository
import com.habittracker.bitra.core.data.repository.ReminderRepository
import com.habittracker.bitra.core.data.repository.SettingsRepository
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.model.ReminderSettings
import com.habittracker.bitra.feature.habitdetail.navigation.HABIT_ID_ARG
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HabitDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val habitRepository: HabitRepository,
    private val beadRepository: BeadRepository,
    private val timeSource: TimeSource,
    settingsRepository: SettingsRepository,
    private val reminderRepository: ReminderRepository,
) : ViewModel() {

    private val habitId: String = checkNotNull(savedStateHandle[HABIT_ID_ARG])

    private val mutableState = MutableStateFlow(HabitDetailState())
    val state: StateFlow<HabitDetailState> = mutableState.asStateFlow()

    private val sideEffects = Channel<HabitDetailSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<HabitDetailSideEffect> = sideEffects.receiveAsFlow()

    init {
        combine(habitRepository.observeHabit(habitId), beadRepository.observeDrops(habitId)) { habit, drops ->
            mutableState.update {
                HabitDetailReducer.reduce(it, habit, drops, timeSource.today(), timeSource.zone())
            }
        }.launchIn(viewModelScope)
        settingsRepository.feedback
            .onEach { feedback -> mutableState.update { HabitDetailReducer.withFeedback(it, feedback) } }
            .launchIn(viewModelScope)
        reminderRepository.observeAll()
            .map { all -> all[habitId] ?: ReminderSettings() }
            .distinctUntilChanged()
            .onEach { reminder -> mutableState.update { HabitDetailReducer.withReminder(it, reminder) } }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: HabitDetailIntent) {
        val before = mutableState.value
        mutableState.update { HabitDetailReducer.reduce(it, intent) }
        when (intent) {
            // 담은 사실만 저장한다. 낙하 연출은 렌더러(UI)의 몫이다 (MVI-05)
            HabitDetailIntent.DropBead -> if (before.canDropBead) {
                viewModelScope.launch { beadRepository.drop(habitId) }
            }
            HabitDetailIntent.UndoLastBead -> viewModelScope.launch { beadRepository.undoLast(habitId) }
            is HabitDetailIntent.PileSettled -> {
                val toSave = HabitDetailReducer.positionsToSave(before, intent.positions)
                if (toSave.isNotEmpty()) viewModelScope.launch { beadRepository.saveRestingPositions(toSave) }
            }
            HabitDetailIntent.SaveEditHabit -> before.edit?.takeIf { it.canSave }?.let { save(it) }
            HabitDetailIntent.ConfirmDeleteHabit -> viewModelScope.launch {
                habitRepository.deleteHabit(habitId)
                sideEffects.send(HabitDetailSideEffect.HabitDeleted)
            }
            // 봉인을 저장해야 다시 열어도, 위젯·다른 기기에서도 새 병이 이어진다
            HabitDetailIntent.SealingFinished -> if (before.isSealing) {
                viewModelScope.launch { habitRepository.sealJar(habitId, before.totalBeads) }
            }
            HabitDetailNoteIntent.SaveBeadNote -> before.noteEditor?.let { form ->
                viewModelScope.launch { beadRepository.saveNote(form.beadId, form.text) }
            }
            HabitDetailIntent.SealJar,
            HabitDetailIntent.DismissUndo,
            HabitDetailNoteIntent.AddNoteToLastBead,
            is HabitDetailNoteIntent.EditBeadNote,
            is HabitDetailNoteIntent.TypeBeadNote,
            HabitDetailNoteIntent.CancelBeadNote,
            HabitDetailIntent.OpenYearBoard,
            HabitDetailIntent.CloseYearBoard,
            HabitDetailIntent.ShowPreviousYear,
            HabitDetailIntent.ShowNextYear,
            is HabitDetailIntent.SelectBoardDay,
            HabitDetailIntent.AskDeleteHabit,
            HabitDetailIntent.CancelDeleteHabit,
            HabitDetailIntent.StartEditHabit,
            is HabitDetailIntent.EditHabitTitle,
            is HabitDetailIntent.ChooseEditJarSize,
            is HabitDetailIntent.ChooseEditDailyLimit,
            is HabitDetailIntent.TurnEditReminder,
            is HabitDetailIntent.ChooseEditReminderTime,
            is HabitDetailIntent.ToggleEditReminderDay,
            HabitDetailIntent.CancelEditHabit,
            -> Unit
        }
    }

    private fun save(form: HabitEditForm) = viewModelScope.launch {
        habitRepository.updateHabit(habitId, HabitEdit(form.title, form.jarSize, form.dailyLimit))
        reminderRepository.set(habitId, form.reminder)
        // 병이 커지면 옛 병 기준 좌표가 맞지 않으므로 위치를 비워 새 병에서 다시 쌓게 한다
        if (form.jarSize.beads > form.originalJarSize.beads) beadRepository.clearRestingPositions(habitId)
    }
}
