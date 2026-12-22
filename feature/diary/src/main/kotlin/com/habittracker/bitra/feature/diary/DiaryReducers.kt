package com.habittracker.bitra.feature.diary

import com.habittracker.bitra.core.model.DiaryEntry
import com.habittracker.bitra.core.model.DiaryGoals
import java.time.LocalDate
import java.time.YearMonth

internal object DiaryListReducer {
    fun withEntries(state: DiaryListState, today: LocalDate, entries: List<DiaryEntry>): DiaryListState =
        state.copy(
            isLoading = false,
            today = today,
            entries = entries,
            month = state.month ?: YearMonth.from(today),
            selected = state.selected ?: today,
        )

    fun withGoals(state: DiaryListState, goals: DiaryGoals): DiaryListState = state.copy(goals = goals)

    fun reduce(state: DiaryListState, intent: DiaryListIntent): DiaryListState = when (intent) {
        DiaryListIntent.PreviousMonth -> if (state.canGoPrevious) state.shiftMonth(-1) else state
        DiaryListIntent.NextMonth -> if (state.canGoNext) state.shiftMonth(1) else state
        // 오지 않은 날은 고르지 않는다
        is DiaryListIntent.SelectDate ->
            if (state.today != null && intent.date > state.today) state else state.copy(selected = intent.date)
        DiaryListIntent.EditGoal -> startGoalEdit(state)
        is DiaryListIntent.ChangeGoalText ->
            state.copy(goalEdit = state.goalEdit?.copy(text = intent.text.take(DiaryGoals.MAX_LENGTH)))
        // 저장은 ViewModel 이 저장소에 쓴 뒤 부른다. 상태로는 창만 닫는다
        DiaryListIntent.SaveGoal, DiaryListIntent.DismissGoalEdit -> state.copy(goalEdit = null)
        DiaryListIntent.OpenSelected, DiaryListIntent.OpenFeed -> state
    }

    private fun startGoalEdit(state: DiaryListState): DiaryListState {
        val month = state.month ?: return state
        return state.copy(goalEdit = GoalEdit(month, state.goals.monthGoal(month)))
    }

    /** 넘긴 달에 고른 날이 없으면 그 달의 첫 글(없으면 1일)로 고른 날을 옮겨, 아래 글이 보이는 달과 어긋나지 않게 한다. */
    private fun DiaryListState.shiftMonth(delta: Long): DiaryListState {
        val next = (month ?: return this).plusMonths(delta)
        val inMonth = entries.filter { YearMonth.from(it.date) == next }
        val target = when {
            next == today?.let(YearMonth::from) -> today
            else -> inMonth.maxOfOrNull { it.date } ?: next.atDay(1)
        }
        return copy(month = next, selected = target)
    }
}

internal object DiaryEditorReducer {
    /** 저장된 글을 불러왔다. 쓸 수 있는 날의 빈 글은 바로 편집 모드, 이미 쓴 글은 읽기 모드로 연다. */
    fun loaded(state: DiaryEditorState, entry: DiaryEntry?, today: LocalDate): DiaryEditorState =
        state.copy(
            isLoading = false,
            text = entry?.body.orEmpty(),
            canEdit = DiaryEntry.canEdit(state.date, today),
            isEditing = DiaryEntry.canEdit(state.date, today) && entry?.body.isNullOrBlank(),
            startedFrom = entry?.body.orEmpty(),
            saved = true,
        )

    fun reduce(state: DiaryEditorState, intent: DiaryEditorIntent): DiaryEditorState = when (intent) {
        is DiaryEditorIntent.ChangeText ->
            // 읽기 전용이거나 아직 불러오는 중이면 입력을 받지 않는다
            if (!state.canEdit || state.isLoading) {
                state
            } else {
                state.copy(text = DiaryEntry.clip(intent.text), saved = false)
            }
        DiaryEditorIntent.StartEditing ->
            if (state.canEdit) state.copy(isEditing = true, startedFrom = state.text) else state
        DiaryEditorIntent.Finish ->
            if (state.hasChanges) state.copy(finish = FinishRequest.Read) else state.copy(isEditing = false)
        DiaryEditorIntent.Leave -> if (state.hasChanges) state.copy(finish = FinishRequest.Close) else state
        DiaryEditorIntent.ConfirmFinish -> state.copy(finish = null, isEditing = false)
        DiaryEditorIntent.KeepWriting -> state.copy(finish = null)
        DiaryEditorIntent.Flush -> state
    }

    /** [savedText] 를 저장했다. 그 사이 더 쓴 글이 있으면 아직 저장 전이다. */
    fun withSaved(state: DiaryEditorState, savedText: String): DiaryEditorState =
        state.copy(saved = DiaryEntry.normalize(state.text) == DiaryEntry.normalize(savedText))
}
