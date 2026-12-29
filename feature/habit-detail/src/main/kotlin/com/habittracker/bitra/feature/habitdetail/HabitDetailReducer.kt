package com.habittracker.bitra.feature.habitdetail

import com.habittracker.bitra.core.domain.BeadDropRule
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.BeadPosition
import com.habittracker.bitra.core.model.EventBeads
import com.habittracker.bitra.core.model.FeedbackSettings
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.ReminderSettings
import com.habittracker.bitra.core.model.beadCountsByDay
import java.time.LocalDate
import java.time.ZoneId

internal object HabitDetailReducer {
    fun reduce(state: HabitDetailState, intent: HabitDetailIntent): HabitDetailState = when (intent) {
        is HabitDetailBoardIntent -> reduceBoard(state, intent)
        is HabitDetailNoteIntent -> BeadNoteReducer.reduce(state, intent)
        is HabitDetailShelfIntent -> reduceShelf(state, intent)
        is HabitDetailSharedIntent -> SharedJarReducer.reduce(state, intent)
        is HabitDetailDialogIntent -> reduceDialog(state, intent)
        else -> reduceJar(state, intent)
    }

    /** 담기·되돌리기·봉인: 병 자체에 대한 Intent. */
    private fun reduceJar(state: HabitDetailState, intent: HabitDetailIntent): HabitDetailState = when (intent) {
        HabitDetailIntent.DropBead ->
            if (state.canDropBead) state.copy(showUndo = true, gained = state.nextGain ?: state.gained) else state
        HabitDetailIntent.UndoLastBead -> state.copy(showUndo = false, gained = null)
        HabitDetailIntent.DismissGained, HabitDetailIntent.OpenBeadCabinet -> state.copy(gained = null)
        HabitDetailIntent.SealJar ->
            if (state.isJarFullPending && !state.isSealing) state.copy(isSealing = true) else state
        HabitDetailIntent.SealingFinished ->
            if (state.isSealing) state.copy(isSealing = false, acknowledgedFullAt = state.totalBeads) else state
        HabitDetailIntent.DismissUndo -> state.copy(showUndo = false)
        else -> state
    }

    private fun reduceShelf(state: HabitDetailState, intent: HabitDetailShelfIntent): HabitDetailState =
        when (intent) {
            is HabitDetailShelfIntent.OpenShelfJar ->
                if (intent.index in 0 until state.shelfJars) state.copy(openShelfJar = intent.index) else state
            HabitDetailShelfIntent.CloseShelfJar -> state.copy(openShelfJar = null)
        }

    private fun reduceBoard(state: HabitDetailState, intent: HabitDetailBoardIntent): HabitDetailState =
        when (intent) {
            HabitDetailIntent.OpenYearBoard -> state.copy(boardYear = state.today?.year, selectedBoardDay = null)
            HabitDetailIntent.CloseYearBoard -> state.copy(boardYear = null, selectedBoardDay = null)
            HabitDetailIntent.ShowPreviousYear -> state.moveBoardYear(-1)
            HabitDetailIntent.ShowNextYear -> state.moveBoardYear(+1)
            is HabitDetailIntent.SelectBoardDay -> {
                // 구슬을 담은 날만 열 수 있다
                val selectable = intent.date.year == state.boardYear && intent.date in state.beadsByDay
                if (selectable) state.copy(selectedBoardDay = intent.date) else state
            }
            HabitDetailIntent.CloseBoardDay -> state.copy(selectedBoardDay = null)
            HabitDetailIntent.ShowEarlierBoardDay ->
                state.copy(selectedBoardDay = state.earlierBoardDay ?: state.selectedBoardDay)
            HabitDetailIntent.ShowLaterBoardDay ->
                state.copy(selectedBoardDay = state.laterBoardDay ?: state.selectedBoardDay)
        }

    private fun reduceDialog(state: HabitDetailState, intent: HabitDetailDialogIntent): HabitDetailState =
        when (intent) {
            HabitDetailIntent.AskDeleteHabit -> state.copy(confirmingDelete = true)
            HabitDetailIntent.ConfirmDeleteHabit, HabitDetailIntent.CancelDeleteHabit ->
                state.copy(confirmingDelete = false, isDeleting = intent == HabitDetailIntent.ConfirmDeleteHabit)
            HabitDetailIntent.StartEditHabit ->
                state.copy(
                    edit = HabitEditForm(state.title, state.jarSize, state.dailyLimit, state.jarSize, state.reminder),
                )
            is HabitDetailIntent.EditHabitTitle ->
                state.editing { copy(title = intent.text.take(HabitEditForm.TITLE_MAX_LENGTH)) }
            is HabitDetailIntent.ChooseEditDailyLimit -> state.editing { copy(dailyLimit = intent.limit) }
            is HabitDetailIntent.TurnEditReminder ->
                state.editing { copy(reminder = reminder.copy(enabled = intent.on)) }
            is HabitDetailIntent.ChooseEditReminderTime ->
                state.editing { copy(reminder = reminder.copy(time = intent.time)) }
            is HabitDetailIntent.ToggleEditReminderDay ->
                state.editing { copy(reminder = reminder.withDayToggled(intent.day)) }
            is HabitDetailIntent.ChooseEditJarSize ->
                state.editing { if (intent.size.beads >= originalJarSize.beads) copy(jarSize = intent.size) else this }
            HabitDetailIntent.SaveEditHabit -> if (state.edit?.canSave == false) state else state.copy(edit = null)
            HabitDetailIntent.CancelEditHabit -> state.copy(edit = null)
        }

    private fun HabitDetailState.editing(change: HabitEditForm.() -> HabitEditForm): HabitDetailState =
        edit?.let { copy(edit = it.change()) } ?: this

    /** 시작한 해 이전, 올해 이후로는 넘기지 않는다. */
    private fun HabitDetailState.moveBoardYear(delta: Int): HabitDetailState {
        val year = boardYear ?: return this
        val first = firstBoardYear ?: year
        val last = today?.year ?: year
        val moved = (year + delta).coerceIn(minOf(first, last), last)
        return copy(boardYear = moved, selectedBoardDay = null)
    }

    /** 무더기가 멈췄을 때 저장할 위치: 장면과 병의 구슬 수가 같고, 아직 위치가 없는 구슬만. */
    fun positionsToSave(state: HabitDetailState, positions: List<BeadPosition>): Map<String, BeadPosition> {
        val jar = state.jarDrops
        if (positions.size != jar.size) return emptyMap()
        return jar.zip(positions)
            .filter { (drop, _) -> drop.restingPosition == null }
            .associate { (drop, position) -> drop.id to position }
    }

    fun reduce(
        state: HabitDetailState,
        habit: Habit?,
        drops: List<BeadDrop>,
        today: LocalDate,
        zone: ZoneId,
    ): HabitDetailState {
        if (habit == null) {
            // 내가 방금 지우거나 떠난 병이면 화면이 곧 닫힌다. 다른 데서 사라진 병일 때만 안내한다
            val leaving = state.isDeleting || state.leave == LeaveDialog.Leaving
            return state.copy(isLoading = false, isMissing = !leaving)
        }
        // 병 안의 순서는 도착 순서 (함께 채우는 병에서 늦게 온 상대 구슬이 무더기 중간에 끼지 않게)
        val active = drops.filter { it.isActive }.sortedWith(BeadDrop.JAR_ORDER)
        return state.copy(
            isLoading = false,
            isMissing = false,
            habitId = habit.id,
            title = habit.title,
            subtitle = habit.subtitle,
            beadStyle = habit.beadStyle,
            jarSize = habit.jarSize,
            dailyLimit = habit.dailyLimit,
            startDate = habit.startDate,
            today = today,
            zone = zone,
            drops = active,
            eventBeads = EventBeads.among(active, zone),
            // 저장된 봉인과 이 화면에서 방금 한 봉인(저장이 아직 안 돌아왔을 수 있음) 중 늦은 쪽
            acknowledgedFullAt = listOfNotNull(habit.sealedAtBeads, state.acknowledgedFullAt).maxOrNull(),
            totalBeads = active.size,
            // 함께 채우는 병은 하루 한도를 사람마다 센다: 내 구슬만
            todayBeads = BeadDropRule.countOn(active, today, zone, ownerUid = state.shared?.myUid),
            arrival = SharedJarReducer.arrivalAfter(state, active),
            beadsByDay = beadCountsByDay(active, zone),
        )
    }
}

/** 이 기기의 설정(소리·진동, 알림)이 바뀌었을 때의 상태 전이. 병 기록과 따로 들어온다. */
internal object DeviceSettingsReducer {
    /** 기기 설정(소리·진동)이 바뀌었다. */
    fun withFeedback(state: HabitDetailState, feedback: FeedbackSettings): HabitDetailState =
        state.copy(feedback = feedback)

    /** 기념일 구슬을 받은 날들이 바뀌었다. */
    fun withEarnedDays(state: HabitDetailState, days: Set<LocalDate>): HabitDetailState =
        state.copy(earnedEventDays = days)

    /** 구독이 끝나 잠겼거나, 다시 구독해 풀렸다. */
    fun withLock(state: HabitDetailState, locked: Boolean): HabitDetailState = state.copy(isLocked = locked)

    fun withReminder(state: HabitDetailState, reminder: ReminderSettings): HabitDetailState =
        state.copy(reminder = reminder)
}
