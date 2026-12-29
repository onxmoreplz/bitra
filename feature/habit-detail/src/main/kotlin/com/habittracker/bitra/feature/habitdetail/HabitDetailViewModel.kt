package com.habittracker.bitra.feature.habitdetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habittracker.bitra.core.data.notice.AppNotice
import com.habittracker.bitra.core.data.repository.BeadRepository
import com.habittracker.bitra.core.data.repository.HabitEdit
import com.habittracker.bitra.core.data.repository.HabitRepository
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.model.ReminderSettings
import com.habittracker.bitra.feature.habitdetail.navigation.HABIT_ID_ARG
import com.habittracker.bitra.feature.habitdetail.navigation.OPEN_INVITE_ARG
import com.habittracker.bitra.core.data.repository.CreateInviteResult
import com.habittracker.bitra.core.data.repository.LeaveResult
import com.habittracker.bitra.core.domain.Account
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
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
    private val services: HabitDetailServices,
) : ViewModel() {

    private val reminderRepository = services.reminders

    private val habitId: String = checkNotNull(savedStateHandle[HABIT_ID_ARG])

    private val mutableState = MutableStateFlow(HabitDetailState())
    val state: StateFlow<HabitDetailState> = mutableState.asStateFlow()

    private val sideEffects = Channel<HabitDetailSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<HabitDetailSideEffect> = sideEffects.receiveAsFlow()

    /** 화면이 다시 보일 때마다 올라간다. 기록이 그대로여도 "오늘" 기준으로 상태를 다시 계산하게 한다. */
    private val resumeCount = MutableStateFlow(0)

    /** 담은 구슬이 저장되어 상태에 돌아오기 전이다. 버튼과 돌 위의 구슬을 함께 누르면 하루 한도를 한 알 넘기던 것을 막는다 (2026-12-24). */
    private var dropPending = false

    init {
        combine(
            habitRepository.observeHabit(habitId),
            beadRepository.observeDrops(habitId),
            resumeCount,
        ) { habit, drops, _ ->
            dropPending = false
            mutableState.update {
                HabitDetailReducer.reduce(it, habit, drops, timeSource.today(), timeSource.zone())
            }
        }.launchIn(viewModelScope)
        services.settings.feedback
            .onEach { feedback -> mutableState.update { DeviceSettingsReducer.withFeedback(it, feedback) } }
            .launchIn(viewModelScope)
        reminderRepository.observeAll()
            .map { all -> all[habitId] ?: ReminderSettings() }
            .distinctUntilChanged()
            .onEach { reminder -> mutableState.update { DeviceSettingsReducer.withReminder(it, reminder) } }
            .launchIn(viewModelScope)
        services.locks.lockedIds
            .onEach { locked -> mutableState.update { DeviceSettingsReducer.withLock(it, habitId in locked) } }
            .launchIn(viewModelScope)
        beadRepository.observeEarnedEventDays()
            .onEach { days -> mutableState.update { DeviceSettingsReducer.withEarnedDays(it, days) } }
            .launchIn(viewModelScope)
        observeSharedJar()
        // 함께 채우는 병을 막 만들었으면 초대 시트를 바로 연다
        if (savedStateHandle.get<Boolean>(OPEN_INVITE_ARG) == true) {
            savedStateHandle[OPEN_INVITE_ARG] = false
            onIntent(HabitDetailSharedIntent.OpenInvite)
        }
    }

    /** 함께 채우는 병이면 멤버와 로그인 계정을 지켜본다. 개인 병이면 shared 는 null 로 남는다. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeSharedJar() {
        habitRepository.observeHabit(habitId)
            .map { it?.sharedJarId }
            .distinctUntilChanged()
            .flatMapLatest { jarId ->
                if (jarId == null) {
                    flowOf(null)
                } else {
                    combine(services.sharedJars.observeMembers(jarId), services.account.account) { members, account ->
                        SharedJarInfo(members, (account as? Account.SignedIn)?.uid)
                    }
                }
            }
            .onEach { shared -> mutableState.update { SharedJarReducer.withShared(it, shared) } }
            .launchIn(viewModelScope)
    }

    private fun createInvite() = viewModelScope.launch {
        val result = services.sharedJars.createInvite(habitId)
        mutableState.update { state ->
            when (result) {
                is CreateInviteResult.Created -> SharedJarReducer.withInviteCode(state, result.code)
                CreateInviteResult.JarFull -> SharedJarReducer.withInviteProblem(state, InviteSheet.JarFull)
                CreateInviteResult.Failed -> SharedJarReducer.withInviteProblem(state, InviteSheet.Failed)
            }
        }
    }

    private fun leaveJar() = viewModelScope.launch {
        when (val result = services.sharedJars.leave(habitId)) {
            is LeaveResult.Left -> {
                services.notices.post(AppNotice.LeftJar(ownJar = result.personalHabitId != null))
                sideEffects.send(HabitDetailSideEffect.LeftJar(result.personalHabitId))
            }
            LeaveResult.Failed -> mutableState.update(SharedJarReducer::withLeaveFailed)
        }
    }

    private fun onSharedIntent(before: HabitDetailState, intent: HabitDetailSharedIntent) {
        when (intent) {
            // 열 때마다 서버에서 코드를 새로 받는다 (이미 받는 중이면 다시 묻지 않는다)
            HabitDetailSharedIntent.OpenInvite -> {
                val started = before.invite !is InviteSheet.Loading && mutableState.value.invite is InviteSheet.Loading
                if (started) createInvite()
            }
            HabitDetailSharedIntent.ShareInvite -> (before.invite as? InviteSheet.Ready)?.let { ready ->
                viewModelScope.launch { sideEffects.send(HabitDetailSideEffect.ShareInvite(before.title, ready)) }
            }
            HabitDetailSharedIntent.ConfirmLeave ->
                if (before.leave != LeaveDialog.Leaving && mutableState.value.leave == LeaveDialog.Leaving) leaveJar()
            HabitDetailSharedIntent.CloseInvite,
            HabitDetailSharedIntent.DismissArrival,
            HabitDetailSharedIntent.AskLeave,
            HabitDetailSharedIntent.CancelLeave,
            -> Unit
        }
    }

    fun onIntent(intent: HabitDetailIntent) {
        // 상태가 아니라 "오늘" 날짜를 다시 읽게 하는 신호라 reduce 를 거치지 않는다
        if (intent == HabitDetailIntent.AppResumed) {
            resumeCount.update { it + 1 }
            return
        }
        val before = mutableState.value
        mutableState.update { HabitDetailReducer.reduce(it, intent) }
        if (intent is HabitDetailSharedIntent) onSharedIntent(before, intent) else runEffects(before, intent)
    }

    /** 상태 전이 뒤에 저장소에 남길 일. */
    private fun runEffects(before: HabitDetailState, intent: HabitDetailIntent) {
        when (intent) {
            // 담은 사실만 저장한다. 낙하 연출은 렌더러(UI)의 몫이다 (MVI-05)
            HabitDetailIntent.DropBead -> dropBead(before)
            HabitDetailIntent.UndoLastBead -> viewModelScope.launch { beadRepository.undoLast(habitId) }
            is HabitDetailIntent.PileSettled -> {
                val toSave = HabitDetailReducer.positionsToSave(before, intent.positions)
                if (toSave.isNotEmpty()) viewModelScope.launch { beadRepository.saveRestingPositions(toSave) }
            }
            HabitDetailIntent.SaveEditHabit -> before.edit?.takeIf { it.canSave }?.let { save(it) }
            HabitDetailIntent.ConfirmDeleteHabit -> viewModelScope.launch {
                habitRepository.deleteHabit(habitId)
                services.notices.post(AppNotice.JarDeleted(before.title))
                sideEffects.send(HabitDetailSideEffect.HabitDeleted)
            }
            // 봉인을 저장해야 다시 열어도, 위젯·다른 기기에서도 새 병이 이어진다
            HabitDetailIntent.SealingFinished -> if (before.isSealing) {
                viewModelScope.launch {
                    habitRepository.sealJar(habitId, before.totalBeads)
                    // 병이 화면에서 사라지므로 어디로 갔는지 알린다
                    services.notices.post(AppNotice.JarSealed)
                }
            }
            HabitDetailNoteIntent.SaveBeadNote -> before.noteEditor?.let { form ->
                viewModelScope.launch { beadRepository.saveNote(form.beadId, form.text) }
            }
            HabitDetailIntent.OpenBeadCabinet -> sideEffects.trySend(HabitDetailSideEffect.NavigateToBeadCabinet)
            HabitDetailIntent.DismissGained,
            HabitDetailIntent.SealJar,
            HabitDetailIntent.AppResumed,
            HabitDetailIntent.DismissUndo,
            HabitDetailNoteIntent.AddNoteToLastBead,
            is HabitDetailNoteIntent.EditBeadNote,
            is HabitDetailNoteIntent.TypeBeadNote,
            HabitDetailNoteIntent.CancelBeadNote,
            is HabitDetailBoardIntent,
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
            is HabitDetailSharedIntent,
            is HabitDetailShelfIntent,
            -> Unit
        }
    }

    private fun dropBead(before: HabitDetailState) = viewModelScope.launch {
        if (before.canDropBead && !dropPending) {
            dropPending = true
            beadRepository.drop(habitId)
        } else if (before.isLocked) {
            sideEffects.send(HabitDetailSideEffect.RequireUpgrade)
        }
    }

    private fun save(form: HabitEditForm) = viewModelScope.launch {
        habitRepository.updateHabit(habitId, HabitEdit(form.title, form.jarSize, form.dailyLimit))
        reminderRepository.set(habitId, form.reminder)
        // 병이 커지면 옛 병 기준 좌표가 맞지 않으므로 위치를 비워 새 병에서 다시 쌓게 한다
        if (form.jarSize.beads > form.originalJarSize.beads) beadRepository.clearRestingPositions(habitId)
    }
}
